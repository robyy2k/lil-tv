import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.channels.FileChannel;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;

/**
 * Receptor de arquivos do Lil Controller — roda no aparelho (projetor/TV)
 * via app_process, subido pelo celular pelo ADB só pra abrir a porta.
 * Os bytes do arquivo vêm direto pela rede local (socket TCP), sem passar
 * pelo ADB, que é o gargalo. É o mesmo jeito do "Files Transfer to TV",
 * mas sem precisar instalar app nenhum no aparelho.
 *
 * Uso: app_process -cp /data/local/tmp/lilrecv.jar / Recv <token> <porta> <pasta>
 *
 * Protocolo (por conexão, um pedaço do arquivo):
 *   cliente -> "LIL1" token(UTF) fileId(UTF) nome(UTF) total(long)
 *              offset(long) tamanho(long) md5hex(UTF)
 *   cliente -> bytes do pedaço
 *   servidor -> "PART\n"                      (pedaço gravado, falta o resto)
 *             | "OK\t<caminho final>\n"       (arquivo completo e md5 conferido)
 *             | "ERR\t<motivo>\n"
 * Várias conexões em paralelo mandam pedaços diferentes do mesmo fileId;
 * a escrita é posicional (FileChannel), então não há contenção de seek.
 * Só aceita quem apresentar o token da sessão (gerado pelo celular e
 * passado pelo ADB). Encerra sozinho após 10 min sem conexão.
 */
public class Recv {
    private static String token;
    private static File dir;
    private static final Map<String, Transfer> transfers = new HashMap<>();
    private static volatile long lastActivity = System.currentTimeMillis();

    private static class Transfer {
        final String id;
        final String name;
        final long total;
        final String md5;
        final File partFile;
        final RandomAccessFile raf;
        final FileChannel channel;
        long received = 0;
        int activeConns = 0;
        boolean finished = false;

        Transfer(String id, String name, long total, String md5) throws IOException {
            this.id = id;
            this.name = name;
            this.total = total;
            this.md5 = md5;
            this.partFile = new File(dir, "." + id + ".part");
            this.raf = new RandomAccessFile(partFile, "rw");
            this.raf.setLength(total);
            this.channel = raf.getChannel();
        }
    }

    /** Configura token/pasta (main usa; teste em processo também). */
    public static void configure(String tok, File folder) {
        token = tok;
        dir = folder;
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 18765;
        configure(args.length > 0 ? args[0] : "",
                new File(args.length > 2 ? args[2] : "/sdcard/Download/LilController"));
        if (!dir.exists() && !dir.mkdirs()) {
            // Sem acesso ao /sdcard (algumas caixas): cai pra pasta do shell.
            dir = new File("/data/local/tmp/LilController");
            dir.mkdirs();
        }
        ServerSocket server = new ServerSocket(port);
        server.setSoTimeout(15000);
        System.out.println("READY " + port + " " + dir.getAbsolutePath());
        System.out.flush();
        while (System.currentTimeMillis() - lastActivity < 10 * 60 * 1000L) {
            try {
                final Socket s = server.accept();
                lastActivity = System.currentTimeMillis();
                Thread t = new Thread(() -> handle(s));
                t.setDaemon(true);
                t.start();
            } catch (java.net.SocketTimeoutException ignored) {
                // só pra reavaliar o tempo ocioso
            }
        }
        server.close();
    }

    private static void handle(Socket s) {
        try {
            s.setTcpNoDelay(false);
            try { s.setReceiveBufferSize(1024 * 1024); } catch (Exception ignored) {}
            handle(s.getInputStream(), s.getOutputStream());
        } catch (Exception ignored) {
        } finally {
            try { s.close(); } catch (Exception ignored) {}
        }
    }

    /** Um pedaço do arquivo: cabeçalho + bytes -> PART/OK/ERR. */
    public static void handle(java.io.InputStream rawIn, java.io.OutputStream rawOut) {
        Transfer tr = null;
        boolean counted = false;
        try {
            DataInputStream in = new DataInputStream(new BufferedInputStream(rawIn, 256 * 1024));
            DataOutputStream out = new DataOutputStream(new BufferedOutputStream(rawOut));
            byte[] magic = new byte[4];
            in.readFully(magic);
            if (!"LIL1".equals(new String(magic, "UTF-8"))) { reply(out, "ERR\tprotocolo"); return; }
            String tok = in.readUTF();
            if (token.isEmpty() || !token.equals(tok)) { reply(out, "ERR\ttoken"); return; }
            String fileId = in.readUTF();
            String name = sanitize(in.readUTF());
            long total = in.readLong();
            long offset = in.readLong();
            long length = in.readLong();
            String md5 = in.readUTF();
            if (total < 0 || offset < 0 || length < 0 || offset + length > total || name.isEmpty()) {
                reply(out, "ERR\tcabecalho invalido");
                return;
            }
            synchronized (transfers) {
                tr = transfers.get(fileId);
                if (tr == null) {
                    tr = new Transfer(fileId, name, total, md5);
                    transfers.put(fileId, tr);
                }
                tr.activeConns++;
                counted = true;
            }
            reply(out, "GO");
            // Grava o pedaço na posição certa, direto do socket pro arquivo.
            byte[] buf = new byte[256 * 1024];
            long remaining = length;
            long pos = offset;
            java.nio.ByteBuffer bb = java.nio.ByteBuffer.wrap(buf);
            while (remaining > 0) {
                int n = in.read(buf, 0, (int) Math.min(buf.length, remaining));
                if (n < 0) throw new IOException("conexao caiu no meio");
                bb.clear();
                bb.limit(n);
                while (bb.hasRemaining()) pos += tr.channel.write(bb, pos);
                remaining -= n;
                lastActivity = System.currentTimeMillis();
            }
            tr.channel.force(false);
            boolean last;
            synchronized (transfers) {
                tr.received += length;
                tr.activeConns--;
                counted = false;
                last = tr.received >= tr.total && !tr.finished;
                if (last) tr.finished = true;
            }
            if (!last) { reply(out, "PART"); return; }

            // Último pedaço: confere o md5 antes de entregar o arquivo.
            tr.channel.close();
            tr.raf.close();
            synchronized (transfers) { transfers.remove(tr.id); }
            if (tr.md5 != null && !tr.md5.isEmpty() && !tr.md5.equalsIgnoreCase(md5Of(tr.partFile))) {
                tr.partFile.delete();
                reply(out, "ERR\tmd5 nao confere, tenta de novo");
                return;
            }
            File dest = uniqueDest(tr.name);
            if (!tr.partFile.renameTo(dest)) {
                reply(out, "ERR\tnao consegui gravar em " + dir.getAbsolutePath());
                return;
            }
            reply(out, "OK\t" + dest.getAbsolutePath());
        } catch (Exception e) {
            System.err.println("handle: " + e);
            // Cancelamento/queda: se ninguém mais está mandando esse arquivo
            // e ele não completou, apaga o pedaço pra não deixar lixo.
            if (tr != null && counted) {
                synchronized (transfers) {
                    tr.activeConns--;
                    if (tr.activeConns <= 0 && !tr.finished) {
                        transfers.remove(tr.id);
                        try { tr.channel.close(); } catch (Exception ignored) {}
                        try { tr.raf.close(); } catch (Exception ignored) {}
                        tr.partFile.delete();
                    }
                }
            }
        }
    }

    private static void reply(DataOutputStream out, String msg) {
        try {
            out.write((msg + "\n").getBytes("UTF-8"));
            out.flush();
        } catch (Exception ignored) {}
    }

    private static File uniqueDest(String name) {
        File dest = new File(dir, name);
        if (!dest.exists()) return dest;
        int dot = name.lastIndexOf('.');
        String base = dot > 0 ? name.substring(0, dot) : name;
        String ext = dot > 0 ? name.substring(dot) : "";
        for (int i = 1; i < 1000; i++) {
            dest = new File(dir, base + " (" + i + ")" + ext);
            if (!dest.exists()) return dest;
        }
        return new File(dir, base + "-" + System.currentTimeMillis() + ext);
    }

    private static String sanitize(String name) {
        if (name == null) return "";
        name = name.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) name = name.substring(slash + 1);
        return name.trim();
    }

    private static String md5Of(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        FileInputStream in = new FileInputStream(f);
        byte[] buf = new byte[256 * 1024];
        int n;
        while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        in.close();
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }
}
