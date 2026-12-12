package com.lilgoat.tvlauncher;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;

import java.util.HashMap;
import java.util.Map;

/**
 * Cor dominante do icone do app, extraida do proprio drawable do icone
 * (nunca do banner leanback, que e de baixa resolucao).
 *
 * Amostra o icone em 32x32, descarta pixels transparentes, pouco saturados
 * ou muito escuros, agrupa por matiz (12 baldes) e devolve a cor media do
 * balde vencedor, com saturacao e brilho limitados para o vidro ficar
 * legivel sobre a foto de fundo. Resultado em cache por pacote: a extracao
 * acontece uma vez por app, nunca no onFocus.
 */
public final class AppColors {

    private static final Map<String, Integer> CACHE = new HashMap<>();

    /** Reserva quando o icone nao tem cor aproveitavel. */
    private static final int[] FALLBACK = {
            0xFF1F2A44, 0xFF3A1F44, 0xFF14332A, 0xFF4A2410,
            0xFF10243A, 0xFF2E1030, 0xFF1A1A1A, 0xFF243A12,
    };

    private AppColors() {
    }

    public static int colorFor(String pkg, Drawable icon) {
        Integer cached = CACHE.get(pkg);
        if (cached != null) return cached;
        int color = extract(icon);
        if (color == 0) color = FALLBACK[Math.abs(pkg.hashCode()) % FALLBACK.length];
        CACHE.put(pkg, color);
        return color;
    }

    private static int extract(Drawable icon) {
        if (icon == null) return 0;
        try {
            Bitmap b = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            icon.setBounds(0, 0, 32, 32);
            icon.draw(c);
            int[] count = new int[12];
            float[][] sum = new float[12][3];
            float[] hsv = new float[3];
            for (int y = 0; y < 32; y++) {
                for (int x = 0; x < 32; x++) {
                    int p = b.getPixel(x, y);
                    if (Color.alpha(p) < 200) continue;
                    Color.colorToHSV(p, hsv);
                    if (hsv[1] < 0.35f || hsv[2] < 0.30f) continue;
                    int k = (int) (hsv[0] / 30f) % 12;
                    count[k]++;
                    sum[k][0] += hsv[0];
                    sum[k][1] += hsv[1];
                    sum[k][2] += hsv[2];
                }
            }
            b.recycle();
            int best = -1;
            for (int k = 0; k < 12; k++) {
                if (count[k] > 0 && (best < 0 || count[k] > count[best])) best = k;
            }
            if (best < 0 || count[best] < 8) return 0;
            float n = count[best];
            float h = sum[best][0] / n;
            float s = Math.min(0.9f, Math.max(0.55f, sum[best][1] / n));
            float v = Math.min(0.8f, Math.max(0.45f, sum[best][2] / n));
            return Color.HSVToColor(new float[]{h, s, v});
        } catch (RuntimeException | OutOfMemoryError e) {
            return 0;
        }
    }

    /** Escurece a cor (fator 0..1) para o wash do vidro e do hero. */
    public static int darken(int color, float factor) {
        float f = Math.max(0.1f, Math.min(1f, factor));
        return Color.rgb(
                Math.round(Color.red(color) * f),
                Math.round(Color.green(color) * f),
                Math.round(Color.blue(color) * f));
    }

    /**
     * Dessatura e escurece a cor da marca: o tinte vira um sussurro da cor,
     * nao tinta. Usado pelo vidro dos cards e do hero (v1.0.7, estilo
     * premium): mantem ~22% da saturacao e no maximo 42% do brilho, para o
     * painel continuar escuro e a cor aparecer so como temperatura.
     */
    public static int mutedTint(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[1] = hsv[1] * 0.22f;
        hsv[2] = Math.min(0.42f, hsv[2] * 0.5f);
        return Color.HSVToColor(hsv);
    }
}
