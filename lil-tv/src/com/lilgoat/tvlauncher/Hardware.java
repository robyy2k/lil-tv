package com.lilgoat.tvlauncher;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Environment;
import android.os.StatFs;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Leituras de hardware do HY320. Cada metodo e defensivo: qualquer falha
 * devolve -1 (indisponivel) e nunca lanca excecao para a tela inicial.
 *
 * Temperatura: maior valor entre as thermal_zones (millesimos de C / 1000).
 * CPU: delta de /proc/stat entre duas leituras (primeira leitura = -1).
 * RAM: ActivityManager.MemoryInfo. Espaco: StatFs do diretorio de dados.
 * Internet: download leve de 5 MB do Cloudflare, em thread de fundo.
 */
public final class Hardware {

    /** Valor devolvido quando a leitura nao existe ou falhou. */
    public static final int INDISPONIVEL = -1;

    private static final String SPEED_URL = "https://speed.cloudflare.com/__down?bytes=5000000";
    private static final int SPEED_BYTES = 5_000_000;
    private static final int SPEED_MIN_BYTES = 64 * 1024;

    private long prevTotal = -1;
    private long prevIdle;

    /** Temperatura em graus Celsius, ou INDISPONIVEL. */
    public int temperaturaC() {
        File root = new File("/sys/class/thermal");
        File[] zones;
        try {
            zones = root.listFiles();
        } catch (SecurityException e) {
            return INDISPONIVEL;
        }
        if (zones == null) return INDISPONIVEL;
        int max = INDISPONIVEL;
        for (File zone : zones) {
            if (!zone.getName().startsWith("thermal_zone")) continue;
            try (BufferedReader r = new BufferedReader(new FileReader(new File(zone, "temp")))) {
                String line = r.readLine();
                if (line == null) continue;
                int v = Integer.parseInt(line.trim());
                if (v >= 0 && v <= 200_000) max = Math.max(max, v / 1000);
            } catch (Exception ignored) {
                // Zona ilegivei: ignora e tenta a proxima.
            }
        }
        return max;
    }

    /** Uso de CPU em %, ou INDISPONIVEL (a primeira chamada sempre e -1). */
    public int cpuPercent() {
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/stat"))) {
            String line = r.readLine();
            if (line == null) return INDISPONIVEL;
            String[] f = line.trim().split("\\s+");
            if (f.length < 9 || !"cpu".equals(f[0])) return INDISPONIVEL;
            long total = 0, idle = 0;
            for (int i = 1; i <= 8; i++) {
                long v = Long.parseLong(f[i]);
                if (v < 0) return INDISPONIVEL;
                total += v;
                if (i == 4 || i == 5) idle += v;
            }
            long totalDelta = total - prevTotal;
            long idleDelta = idle - prevIdle;
            boolean valid = prevTotal >= 0 && totalDelta > 0 && idleDelta >= 0;
            prevTotal = total;
            prevIdle = idle;
            if (!valid) return INDISPONIVEL;
            return (int) Math.max(0, Math.min(100,
                    Math.round(100.0 * (1.0 - (double) idleDelta / totalDelta))));
        } catch (Exception e) {
            prevTotal = -1;
            prevIdle = 0;
            return INDISPONIVEL;
        }
    }

    /** RAM usada em %, ou INDISPONIVEL. */
    public int ramPercent(Context ctx) {
        try {
            ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return INDISPONIVEL;
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            if (mi.totalMem <= 0) return INDISPONIVEL;
            return (int) Math.max(0, Math.min(100,
                    Math.round(100.0 * (1.0 - (double) mi.availMem / mi.totalMem))));
        } catch (Exception e) {
            return INDISPONIVEL;
        }
    }

    /** Espaco usado no armazenamento interno em %, ou INDISPONIVEL. */
    public int espacoPercent() {
        try {
            StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
            long total = sf.getTotalBytes();
            long free = sf.getAvailableBytes();
            if (total <= 0) return INDISPONIVEL;
            return (int) Math.max(0, Math.min(100,
                    Math.round(100.0 * (1.0 - (double) free / total))));
        } catch (Exception e) {
            return INDISPONIVEL;
        }
    }

    /**
     * Mede a velocidade de download em Mbps. Bloqueia a thread chamadora:
     * chamar SEMPRE em thread de fundo. Lanca IOException em qualquer falha
     * (sem rede, timeout, resposta inesperada, amostra curta).
     */
    public static double medirInternetMbps() throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(
                SPEED_URL + "&cache=" + System.nanoTime()).openConnection();
        c.setConnectTimeout(5_000);
        c.setReadTimeout(10_000);
        c.setUseCaches(false);
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("Accept-Encoding", "identity");
        c.setRequestProperty("Cache-Control", "no-cache");
        try {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            String type = c.getContentType();
            if (type == null || !type.startsWith("application/octet-stream")) {
                throw new IOException("Conteudo inesperado: " + type);
            }
            byte[] buf = new byte[32 * 1024];
            long bytes = 0;
            long start = System.nanoTime();
            try (InputStream in = c.getInputStream()) {
                while (bytes < SPEED_BYTES) {
                    if (Thread.currentThread().isInterrupted()) {
                        throw new IOException("Interrompido");
                    }
                    int read = in.read(buf, 0, (int) Math.min(buf.length, SPEED_BYTES - bytes));
                    if (read < 0) break;
                    bytes += read;
                }
            }
            long nanos = System.nanoTime() - start;
            if (bytes < SPEED_MIN_BYTES || nanos <= 0) {
                throw new IOException("Amostra insuficiente");
            }
            return bytes * 8.0 / (nanos / 1_000_000_000.0) / 1_000_000.0;
        } finally {
            c.disconnect();
        }
    }
}
