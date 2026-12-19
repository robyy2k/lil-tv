package com.lilgoat.hy320remote;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Envio de arquivo em alta velocidade pro aparelho, igual ao
 * "Files Transfer to TV": os bytes vão direto pela rede local em
 * socket TCP (vários fluxos em paralelo, buffer grande), sem passar
 * pelo ADB — que é lento e era o gargalo ao instalar APK no projetor.
 * O receptor (Recv.java) é subido no aparelho pelo ADB só pra abrir
 * a porta; o caminho dos dados é celular -> projetor, direto.
 *
 * Java puro (sem Android) pra poder testar de verdade fora do celular.
 */
public class FileSender {
    public static final int PORT = 18765;
    private static final int STREAMS = 4;
    private static final int BUFFER = 256 * 1024;

    /** Abre o arquivo já posicionado no offset (SAF no celular, File no teste). */
    public interface ChunkSource {
        InputStream openAt(long offset) throws IOException;
    }

    public interface Progress {
        void onProgress(long sentBytes, long totalBytes);
    }

    /** Uma conexão com o receptor (socket na produção, pipe no teste). */
    public interface Conn {
        InputStream in() throws IOException;
        java.io.OutputStream out() throws IOException;
        void close();
    }

    public interface Transport {
        Conn open() throws IOException;
    }

    private final Transport transport;
    private final String token;
    private final AtomicBoolean cancelled = new AtomicBoolean(false);
    private final List<Conn> conns = new ArrayList<>();

    public FileSender(final String host, String token) {
        this.token = token;
        this.transport = () -> {
            final Socket s = new Socket();
            s.connect(new InetSocketAddress(host, PORT), 10000);
            s.setTcpNoDelay(false);
            try { s.setSendBufferSize(1024 * 1024); } catch (Exception ignored) {}
            return new Conn() {
                public InputStream in() throws IOException { return s.getInputStream(); }
                public java.io.OutputStream out() throws IOException { return s.getOutputStream(); }
                public void close() { try { s.close(); } catch (Exception ignored) {} }
            };
        };
    }

    /** Transporte alternativo (teste em processo, sem rede). */
    public FileSender(Transport transport, String token) {
        this.transport = transport;
        this.token = token;
    }

    public void cancel() {
        cancelled.set(true);
        synchronized (conns) {
            for (Conn c : conns) c.close();
        }
    }

    /**
     * Manda o arquivo inteiro e devolve o caminho onde ele caiu no aparelho.
     * Lança IOException com mensagem legível se algo der errado.
     */
    public String send(String name, long total, String md5Hex, ChunkSource source,
                       Progress progress) throws IOException {
        String fileId = Long.toHexString(System.nanoTime()) + Integer.toHexString(name.hashCode());
        int streams = total < 4L * 1024 * 1024 ? 1 : STREAMS;
        long chunk = (total + streams - 1) / streams;
        final AtomicLong sent = new AtomicLong(0);
        final AtomicReference<String> finalPath = new AtomicReference<>(null);
        final AtomicReference<IOException> failure = new AtomicReference<>(null);
        List<Thread> threads = new ArrayList<>();

        for (int i = 0; i < streams; i++) {
            final long offset = i * chunk;
            final long length = Math.min(chunk, total - offset);
            if (length <= 0 && total > 0) break; // total 0: uma conexao vazia cria o arquivo
            Thread t = new Thread(() -> {
                Conn conn = null;
                try {
                    conn = transport.open();
                    synchronized (conns) { conns.add(conn); }
                    DataOutputStream out = new DataOutputStream(
                            new BufferedOutputStream(conn.out(), BUFFER));
                    out.write("LIL1".getBytes("UTF-8"));
                    out.writeUTF(token);
                    out.writeUTF(fileId);
                    out.writeUTF(name);
                    out.writeLong(total);
                    out.writeLong(offset);
                    out.writeLong(length);
                    out.writeUTF(md5Hex == null ? "" : md5Hex);
                    out.flush();
                    String go = readLine(conn.in());
                    if (!go.equals("GO")) {
                        throw new IOException(go.startsWith("ERR\t") ? go.substring(4).trim()
                                : "o aparelho recusou o envio: " + go);
                    }

                    InputStream in = new BufferedInputStream(source.openAt(offset), BUFFER);
                    byte[] buf = new byte[BUFFER];
                    long remaining = length;
                    while (remaining > 0) {
                        if (cancelled.get()) throw new IOException("cancelado");
                        int n = in.read(buf, 0, (int) Math.min(buf.length, remaining));
                        if (n < 0) throw new IOException("arquivo acabou antes do tamanho informado");
                        out.write(buf, 0, n);
                        remaining -= n;
                        long done = sent.addAndGet(n);
                        if (progress != null) progress.onProgress(done, total);
                    }
                    in.close();
                    out.flush();

                    String reply = readLine(conn.in());
                    if (reply.startsWith("OK\t")) {
                        finalPath.set(reply.substring(3).trim());
                    } else if (reply.startsWith("ERR\t")) {
                        throw new IOException(reply.substring(4).trim());
                    } else if (!reply.equals("PART")) {
                        throw new IOException("resposta estranha do aparelho: " + reply);
                    }
                } catch (IOException e) {
                    if (!cancelled.get()) failure.compareAndSet(null, e);
                } finally {
                    if (conn != null) conn.close();
                }
            });
            t.setDaemon(true);
            threads.add(t);
            t.start();
        }
        for (Thread t : threads) {
            try { t.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        if (cancelled.get()) throw new IOException("cancelado");
        if (failure.get() != null) throw failure.get();
        if (finalPath.get() == null) throw new IOException("o aparelho não confirmou o recebimento");
        return finalPath.get();
    }

    private static String readLine(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        int c;
        while ((c = in.read()) >= 0) {
            if (c == '\n') break;
            sb.append((char) c);
            if (sb.length() > 4096) break;
        }
        return sb.toString().trim();
    }

    /** MD5 do arquivo inteiro (pra o receptor conferir antes de entregar). */
    public static String md5Hex(ChunkSource source) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            InputStream in = new BufferedInputStream(source.openAt(0), BUFFER);
            byte[] buf = new byte[BUFFER];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            in.close();
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b & 0xff));
            return sb.toString();
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException(e.getMessage());
        }
    }
}
