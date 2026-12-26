package com.lilgoat.hy320remote;

import android.content.Context;
import android.util.Base64;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.concurrent.atomic.AtomicInteger;

import javax.crypto.Cipher;

/** Minimal ADB-over-TCP client: handshake + RSA auth + shell streams. */
public class AdbClient {
    private static final int CNXN = 0x4e584e43;
    private static final int AUTH = 0x48545541;
    private static final int OPEN = 0x4e45504f;
    private static final int OKAY = 0x59414b4f;
    private static final int CLSE = 0x45534c43;
    private static final int WRTE = 0x45545257;
    private static final int VERSION = 0x01000001;
    private static final int MAXDATA = 1048576;

    private final Context ctx;
    private Socket socket;
    private DataInputStream in;
    private OutputStream out;
    private final AtomicInteger nextLocalId = new AtomicInteger(1);
    private final Object ioLock = new Object();
    public volatile boolean connected = false;

    public AdbClient(Context ctx) { this.ctx = ctx.getApplicationContext(); }

    private static class Packet {
        int cmd, arg0, arg1;
        byte[] data = new byte[0];
    }

    private synchronized void send(int cmd, int arg0, int arg1, byte[] data) throws IOException {
        if (data == null) data = new byte[0];
        long crc = 0;
        for (byte b : data) crc += (b & 0xff);
        ByteBuffer h = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN);
        h.putInt(cmd).putInt(arg0).putInt(arg1).putInt(data.length).putInt((int) crc).putInt(cmd ^ 0xffffffff);
        out.write(h.array());
        if (data.length > 0) out.write(data);
        out.flush();
    }

    private Packet recv() throws IOException {
        byte[] header = new byte[24];
        in.readFully(header);
        ByteBuffer h = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
        Packet p = new Packet();
        p.cmd = h.getInt(); p.arg0 = h.getInt(); p.arg1 = h.getInt();
        int len = h.getInt();
        if (len < 0 || len > MAXDATA * 4) throw new IOException("bad length " + len);
        if (len > 0) { p.data = new byte[len]; in.readFully(p.data); }
        return p;
    }

    public void connect(String host, int port) throws Exception {
        close();
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 8000);
        socket.setTcpNoDelay(true);
        socket.setSoTimeout(30000);
        in = new DataInputStream(socket.getInputStream());
        out = socket.getOutputStream();
        send(CNXN, VERSION, MAXDATA, "host::\0".getBytes("UTF-8"));
        KeyPair kp = loadOrCreateKey();
        int authStage = 0;
        long deadline = System.currentTimeMillis() + 60000;
        while (System.currentTimeMillis() < deadline) {
            Packet p = recv();
            if (p.cmd == CNXN) { connected = true; socket.setSoTimeout(0); return; }
            if (p.cmd == AUTH && p.arg0 == 1) {
                if (authStage == 0) {
                    send(AUTH, 2, 0, signToken((RSAPrivateKey) kp.getPrivate(), p.data));
                    authStage = 1;
                } else if (authStage == 1) {
                    byte[] pub = androidPublicKey((RSAPublicKey) kp.getPublic());
                    String b64 = Base64.encodeToString(pub, Base64.NO_WRAP) + " lilgoat@hy320remote\0";
                    send(AUTH, 3, 0, b64.getBytes("UTF-8"));
                    authStage = 2; // waiting for user to accept on projector
                } else {
                    throw new IOException("autorização recusada no projetor");
                }
            } else {
                throw new IOException("unexpected packet " + Integer.toHexString(p.cmd));
            }
        }
        throw new IOException("auth timeout");
    }

    /** Run a shell command, return its stdout. Serialized: one stream at a time. */
    public String shell(String command) throws Exception {
        return shell(command, 20000);
    }

    /** Same, with a longer timeout (e.g. pm install de APK grande). */
    public String shell(String command, long timeoutMs) throws Exception {
        synchronized (ioLock) {
            if (!connected) throw new IOException("not connected");
            int localId = nextLocalId.getAndIncrement();
            send(OPEN, localId, 0, ("shell:" + command + "\0").getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            int remoteId = 0;
            long deadline = System.currentTimeMillis() + timeoutMs;
            socket.setSoTimeout((int) Math.min(timeoutMs, Integer.MAX_VALUE));
            try {
                while (System.currentTimeMillis() < deadline) {
                    Packet p = recv();
                    if (p.cmd == OKAY && p.arg1 == localId) {
                        remoteId = p.arg0;
                    } else if (p.cmd == WRTE && p.arg1 == localId) {
                        sb.append(new String(p.data, "UTF-8"));
                        send(OKAY, localId, p.arg0, null);
                    } else if (p.cmd == CLSE && p.arg1 == localId) {
                        send(CLSE, localId, p.arg0, null);
                        return sb.toString();
                    }
                    // ignore packets for other streams
                }
                throw new IOException("shell timeout");
            } finally {
                try { socket.setSoTimeout(0); } catch (Exception ignored) {}
            }
        }
    }

    /** Persistent stream (e.g. shell:cat > /dev/input/event6). Writes are fire-and-forget. */
    public static class RawStream {
        public interface LineListener { void onLine(String line); }
        private final AdbClient client;
        private final int localId;
        private volatile int remoteId = 0;
        public volatile boolean closed = false;
        private final StringBuilder output = new StringBuilder();
        private LineListener listener;
        private int deliveredUpTo = 0;
        private RawStream(AdbClient c, int localId) { client = c; this.localId = localId; }
        public void write(byte[] data) throws IOException {
            if (closed) throw new IOException("stream fechado");
            client.send(WRTE, localId, remoteId, data);
        }
        /** Recebe as linhas que o processo do outro lado imprime (ex.: modo mouse). */
        public synchronized void setLineListener(LineListener l) {
            listener = l;
            deliverLines();
        }
        synchronized void appendOutput(byte[] data) {
            try {
                output.append(new String(data, "UTF-8"));
                deliverLines();
            } catch (Exception ignored) {}
        }
        private void deliverLines() {
            if (listener == null) return;
            int nl;
            while ((nl = output.indexOf("\n", deliveredUpTo)) >= 0) {
                String line = output.substring(deliveredUpTo, nl).trim();
                deliveredUpTo = nl + 1;
                if (!line.isEmpty()) listener.onLine(line);
            }
        }
    }

    public RawStream openRaw(String destination) throws Exception {
        int localId = nextLocalId.getAndIncrement();
        send(OPEN, localId, 0, (destination + "\0").getBytes("UTF-8"));
        RawStream stream = new RawStream(this, localId);
        Thread reader = new Thread(() -> {
            try {
                while (connected) {
                    Packet p = recv();
                    if (p.arg1 != localId) continue;
                    if (p.cmd == OKAY) stream.remoteId = p.arg0;
                    else if (p.cmd == WRTE) { stream.appendOutput(p.data); send(OKAY, localId, p.arg0, null); }
                    else if (p.cmd == CLSE) { stream.closed = true; send(CLSE, localId, p.arg0, null); break; }
                }
            } catch (Exception ignored) {
            } finally {
                stream.closed = true;
            }
        });
        reader.setDaemon(true);
        reader.start();
        long deadline = System.currentTimeMillis() + 10000;
        while (stream.remoteId == 0 && System.currentTimeMillis() < deadline) Thread.sleep(20);
        if (stream.remoteId == 0) throw new IOException("stream open timeout");
        return stream;
    }

    public void close() {
        connected = false;
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        socket = null;
    }

    // ---- RSA key handling ----
    private KeyPair loadOrCreateKey() throws Exception {
        File priv = new File(ctx.getFilesDir(), "adb_priv.der");
        File pub = new File(ctx.getFilesDir(), "adb_pub.der");
        KeyFactory kf = KeyFactory.getInstance("RSA");
        if (priv.exists() && pub.exists()) {
            byte[] pb = readAll(priv), ub = readAll(pub);
            return new KeyPair(kf.generatePublic(new X509EncodedKeySpec(ub)),
                    kf.generatePrivate(new PKCS8EncodedKeySpec(pb)));
        }
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        KeyPair kp = g.generateKeyPair();
        writeAll(priv, kp.getPrivate().getEncoded());
        writeAll(pub, kp.getPublic().getEncoded());
        return kp;
    }

    private static byte[] readAll(File f) throws IOException {
        byte[] b = new byte[(int) f.length()];
        FileInputStream fis = new FileInputStream(f);
        int off = 0;
        while (off < b.length) { int n = fis.read(b, off, b.length - off); if (n < 0) break; off += n; }
        fis.close();
        return b;
    }

    private static void writeAll(File f, byte[] b) throws IOException {
        FileOutputStream fos = new FileOutputStream(f);
        fos.write(b); fos.close();
    }

    /** ADB token is a SHA-1 digest; sign DigestInfo+token with raw RSA private op. */
    private static byte[] signToken(RSAPrivateKey key, byte[] token) throws Exception {
        byte[] prefix = {0x30,0x21,0x30,0x09,0x06,0x05,0x2b,0x0e,0x03,0x02,0x1a,0x05,0x00,0x04,0x14};
        byte[] digestInfo = new byte[prefix.length + token.length];
        System.arraycopy(prefix, 0, digestInfo, 0, prefix.length);
        System.arraycopy(token, 0, digestInfo, prefix.length, token.length);
        Cipher c = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        c.init(Cipher.ENCRYPT_MODE, key);
        return c.doFinal(digestInfo);
    }

    /** Android RSAPublicKey binary format (little-endian words). */
    private static byte[] androidPublicKey(RSAPublicKey key) {
        BigInteger n = key.getModulus();
        int words = 64; // 2048 bits
        BigInteger r = BigInteger.ONE.shiftLeft(32);
        BigInteger n0inv = r.subtract(n.mod(r).modInverse(r));
        BigInteger rr = BigInteger.ONE.shiftLeft(4096).mod(n);
        ByteBuffer b = ByteBuffer.allocate(4 + 4 + 256 + 256 + 4).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(words);
        b.putInt(n0inv.intValue());
        b.put(toLittleEndian(n, 256));
        b.put(toLittleEndian(rr, 256));
        b.putInt(key.getPublicExponent().intValue());
        return b.array();
    }

    private static byte[] toLittleEndian(BigInteger v, int len) {
        byte[] be = v.toByteArray();
        byte[] le = new byte[len];
        for (int i = 0; i < be.length && i < len; i++) {
            le[i] = be[be.length - 1 - i];
        }
        return le;
    }
}
