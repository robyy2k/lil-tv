package com.lilgoat.tvlauncher;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.content.Context;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Icones da Lil TV: o icone ORIGINAL de cada app, apenas modificado para
 * combinar com o sistema (pedido do Roberth — nada de icone novo do
 * zero). O tratamento e o mesmo em todas as skins: recorte arredondado
 * (squircle), tamanho e respiro uniformes e uma moldura/fundo discreto
 * na paleta da skin ativa, mantendo a identidade de cada app
 * reconhecivel pelo icone original.
 *
 * - Liquid Glass: fundo em gradiente da cor da marca escurecida, filete
 *   claro, icone original recortado no centro.
 * - Letreiro Neon: fundo preto, borda dupla de neon na cor da marca,
 *   icone original recortado no centro.
 * - Cinema: fundo preto, moldura vermelha escura discreta, icone
 *   original recortado no centro.
 *
 * A cor da marca (apps conhecidos ou dominante do icone, AppColors) so
 * tinge o fundo/moldura. Cada tile e renderizado uma vez num Bitmap
 * (cache por pacote+skin+tamanho): custo zero por frame no H713.
 */
public final class AppIcons {

    /** {trecho do pacote ou do nome, cor da marca (so tinge fundo/moldura)}. */
    private static final Object[][] KNOWN = {
            {"smarttube", 0xFFE62117},
            {"youtube", 0xFFFF0000},
            {"crunchyroll", 0xFFF47521},
            {"netflix", 0xFFE50914},
            {"spotify", 0xFF1DB954},
            {"nuvio", 0xFF7C3AED},
            {"stremio", 0xFF7B5BF5},
            {"youcine", 0xFFFFB340},
            {"globo", 0xFF0669DE},
            {"vending", 0xFF00D2FF},
            {"play store", 0xFF00D2FF},
            {"settings", 0xFF94A3B8},
            {"ajustes", 0xFF94A3B8},
            {"configura", 0xFF94A3B8},
            {"documentsui", 0xFFF59E0B},
            {"filemanager", 0xFFF59E0B},
            {"arquivos", 0xFFF59E0B},
            {"files", 0xFFF59E0B},
            {"tailscale", 0xFF38BDF8},
            {"ppsspp", 0xFF2563EB},
            {"igames", 0xFF8B5CF6},
            {"psp", 0xFF2563EB},
            {"emulator", 0xFF8B5CF6},
            {"projetor", 0xFF22D3EE},
            {"mlab", 0xFF22D3EE},
            {"atvlauncher", 0xFF34D399},
            {"atv launcher", 0xFF34D399},
            {"videolan", 0xFFFF7900},
            {"vlc", 0xFFFF7900},
            {"plex", 0xFFE5A00D},
            {"jellyfin", 0xFFAA5CC3},
            {"kodi", 0xFF17B2E7},
            {"primevideo", 0xFF00A8E1},
            {"amazon", 0xFF00A8E1},
            {"disney", 0xFF113CCF},
            {"hbo", 0xFF5822B4},
            {"wbd.stream", 0xFF002BE7},
            {"twitch", 0xFF9146FF},
            {"telegram", 0xFF229ED9},
            {"whatsapp", 0xFF25D366},
            {"instagram", 0xFFE1306C},
            {"chrome", 0xFF4285F4},
            {"firefox", 0xFFFF7139},
            {"browser", 0xFF38BDF8},
            {"navegador", 0xFF38BDF8},
            {"music", 0xFFEC4899},
            {"musica", 0xFFEC4899},
            {"música", 0xFFEC4899},
            {"camera", 0xFF64748B},
            {"câmera", 0xFF64748B},
            {"gallery", 0xFFF472B6},
            {"galeria", 0xFFF472B6},
            {"pluto", 0xFFFACC15},
            {"viki", 0xFF0C9BFF},
    };

    private static final Map<String, Bitmap> CACHE = new HashMap<>();

    private AppIcons() {
    }

    /** Cor da marca: conhecida, ou dominante do icone. */
    public static int brandColor(String pkg, String label, Drawable icon) {
        Object[] k = known(pkg, label);
        if (k != null) return (Integer) k[1];
        return AppColors.colorFor(pkg, icon);
    }

    private static Object[] known(String pkg, String label) {
        String p = pkg == null ? "" : pkg.toLowerCase(Locale.ROOT);
        String l = label == null ? "" : label.toLowerCase(Locale.ROOT);
        for (Object[] k : KNOWN) {
            String needle = (String) k[0];
            if (p.contains(needle) || l.contains(needle)) return k;
        }
        return null;
    }

    /**
     * Tile do app como Drawable (Bitmap cacheado). sizePx e o lado do tile
     * na tela; renderiza em 2x para ficar nitido e reaproveita.
     */
    public static Drawable tile(Context ctx, String pkg, String label,
                                Drawable icon, int sizePx) {
        String key = pkg + "|" + Skin.current() + "|" + sizePx;
        Bitmap bmp = CACHE.get(key);
        if (bmp == null || bmp.isRecycled()) {
            bmp = render(pkg, label, icon, Math.max(96, sizePx * 2));
            CACHE.put(key, bmp);
        }
        BitmapDrawable d = new BitmapDrawable(ctx.getResources(), bmp);
        d.setFilterBitmap(true);
        return d;
    }

    private static Bitmap render(String pkg, String label, Drawable icon, int size) {
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Object[] k = known(pkg, label);
        int brand = k != null ? (Integer) k[1] : AppColors.colorFor(pkg, icon);
        boolean neon = Skin.isNeon();
        boolean cinema = Skin.isCinema();
        float s = size;
        float radius = s * (neon ? 0.16f : 0.24f);
        RectF tile = new RectF(1, 1, s - 1, s - 1);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        if (cinema) {
            // So um fundo preto discreto: o icone original arredondado e
            // o protagonista, sem moldura competindo (previa aprovada).
            p.setShader(new LinearGradient(0, 0, 0, s,
                    0xFF14060A, 0xFF050202, Shader.TileMode.CLAMP));
            p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(tile, radius, radius, p);
            p.setShader(null);
        } else if (neon) {
            // Corpo preto azulado + borda dupla de neon + cantos marcados.
            p.setShader(new LinearGradient(0, 0, 0, s,
                    0xFF14102A, 0xFF070510, Shader.TileMode.CLAMP));
            p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(tile, radius, radius, p);
            p.setShader(null);
            int neonColor = Skin.brighten(brand);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.028f);
            p.setColor(Skin.withAlpha(neonColor, 230));
            RectF border = new RectF(s * 0.03f, s * 0.03f, s * 0.97f, s * 0.97f);
            c.drawRoundRect(border, radius, radius, p);
            p.setStrokeWidth(s * 0.012f);
            p.setColor(Skin.withAlpha(neonColor, 90));
            RectF inner = new RectF(s * 0.085f, s * 0.085f, s * 0.915f, s * 0.915f);
            c.drawRoundRect(inner, radius * 0.8f, radius * 0.8f, p);
            // Scanlines dentro do tile.
            p.setColor(0x14000000);
            p.setStrokeWidth(Math.max(1f, s * 0.008f));
            for (float y = s * 0.12f; y < s * 0.9f; y += s * 0.045f) {
                c.drawLine(s * 0.1f, y, s * 0.9f, y, p);
            }
        } else {
            // Gradiente da marca escurecida + brilho de topo + filete claro.
            int top = AppColors.darken(brand, 0.72f);
            int bottom = AppColors.darken(brand, 0.38f);
            p.setShader(new LinearGradient(0, 0, s, s,
                    top, bottom, Shader.TileMode.CLAMP));
            p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(tile, radius, radius, p);
            p.setShader(new LinearGradient(0, 0, 0, s * 0.55f,
                    0x38FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawRoundRect(tile, radius, radius, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, s * 0.012f));
            p.setColor(0x4DFFFFFF);
            RectF border = new RectF(s * 0.012f, s * 0.012f, s * 0.988f, s * 0.988f);
            c.drawRoundRect(border, radius, radius, p);
        }

        // Icone original do app, recortado e com respiro uniforme.
        drawOriginalIcon(c, icon, label, s, neon, cinema);
        return bmp;
    }

    /**
     * Icone original do app: recorte arredondado (squircle), respiro
     * uniforme e filete discreto por cima do recorte. Sem icone (app nao
     * instalado), a inicial do nome na cor da skin.
     */
    private static void drawOriginalIcon(Canvas c, Drawable icon, String label,
                                         float s, boolean neon, boolean cinema) {
        float pad = s * (cinema ? 0.045f : neon ? 0.085f : 0.13f);
        RectF box = new RectF(pad, pad, s - pad, s - pad);
        float r = box.width() * 0.24f;
        if (icon == null) {
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
            tp.setColor(cinema ? Skin.CINEMA_RED_BRIGHT
                    : neon ? Skin.NEON_AMBER : Color.WHITE);
            tp.setTextSize(s * 0.34f);
            tp.setTypeface(android.graphics.Typeface.create(
                    "sans-serif-condensed", android.graphics.Typeface.BOLD));
            tp.setTextAlign(Paint.Align.CENTER);
            String initial = (label == null || label.isEmpty())
                    ? "?" : label.substring(0, 1).toUpperCase(Locale.ROOT);
            Paint.FontMetrics fm = tp.getFontMetrics();
            c.drawText(initial, s / 2f,
                    s / 2f - (fm.ascent + fm.descent) / 2f, tp);
            return;
        }
        // Sombra suave para o icone nao flutuar solto sobre o tile.
        Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        shadow.setColor(0x33000000);
        c.drawRoundRect(new RectF(box.left, box.top + s * 0.02f,
                box.right, box.bottom + s * 0.02f), r, r, shadow);
        // Recorte squircle do icone original.
        c.save();
        Path clip = new Path();
        clip.addRoundRect(box, r, r, Path.Direction.CW);
        c.clipPath(clip);
        icon.setBounds(Math.round(box.left), Math.round(box.top),
                Math.round(box.right), Math.round(box.bottom));
        icon.draw(c);
        c.restore();
        // Filete discreto sobre o recorte, na linguagem da skin.
        Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(Math.max(1f, s * 0.01f));
        edge.setColor(cinema ? Skin.withAlpha(Skin.CINEMA_RED, 130)
                : neon ? 0x40FFFFFF : 0x59FFFFFF);
        c.drawRoundRect(box, r, r, edge);
    }

}
