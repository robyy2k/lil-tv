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
 * Icones proprios da Lil TV (v1.2.0): os icones originais dos apps nao
 * casam entre si (tamanhos, fundos e estilos diferentes), entao o launcher
 * redesenha cada um como um tile uniforme na linguagem da skin ativa.
 *
 * - Apps conhecidos ganham um glifo proprio, limpo, desenhado em vetor
 *   (Canvas/Path) — play, espiral, N, ondas, claquete, engrenagem etc. —
 *   na cor da marca.
 * - Apps desconhecidos usam o icone original, centralizado com respiro
 *   consistente sobre um tile em gradiente da cor dominante do proprio
 *   icone (AppColors).
 * - Liquid Glass: tile arredondado em gradiente da marca escurecida,
 *   brilho no topo, filete claro, glifo branco.
 * - Letreiro Neon: tile preto, borda dupla de neon na cor da marca,
 *   cantos marcados, scanlines e glifo neon com brilho.
 *
 * Cada tile e renderizado uma vez num Bitmap (cache por pacote+skin+
 * tamanho) e reutilizado: custo zero por frame no H713.
 */
public final class AppIcons {

    // Tipos de glifo.
    private static final int G_FALLBACK = 0;
    private static final int G_PLAY_TUBE = 1;   // YouTube / SmartTube
    private static final int G_SWIRL = 2;       // Crunchyroll
    private static final int G_RIBBON_N = 3;    // Netflix
    private static final int G_WAVES = 4;       // Spotify
    private static final int G_HEX_PLAY = 5;    // Nuvio / Stremio
    private static final int G_CLAPPER = 6;     // YouCine / cinema
    private static final int G_GLOBE = 7;       // Globo / navegador
    private static final int G_STORE = 8;       // Play Store
    private static final int G_GEAR = 9;        // Ajustes
    private static final int G_FOLDER = 10;     // Arquivos
    private static final int G_DOTS = 11;       // Tailscale
    private static final int G_GAMEPAD = 12;    // PSP / jogos
    private static final int G_PROJECTOR = 13;  // MS Projetor
    private static final int G_TV = 14;         // ATV Launcher / TV
    private static final int G_CONE = 15;       // VLC
    private static final int G_CHEVRON = 16;    // Plex
    private static final int G_MUSIC = 17;      // Musica
    private static final int G_CHAT = 18;       // Mensagens / Twitch
    private static final int G_FILM = 19;       // Filmes / Jellyfin / Kodi
    private static final int G_CAMERA = 20;     // Camera / fotos
    private static final int G_STAR = 21;       // Favoritos generico

    /** {trecho do pacote ou do nome, glifo, cor da marca}. */
    private static final Object[][] KNOWN = {
            {"smarttube", G_PLAY_TUBE, 0xFFE62117},
            {"youtube", G_PLAY_TUBE, 0xFFFF0000},
            {"crunchyroll", G_SWIRL, 0xFFF47521},
            {"netflix", G_RIBBON_N, 0xFFE50914},
            {"spotify", G_WAVES, 0xFF1DB954},
            {"nuvio", G_HEX_PLAY, 0xFF7C3AED},
            {"stremio", G_HEX_PLAY, 0xFF7B5BF5},
            {"youcine", G_CLAPPER, 0xFFFFB340},
            {"globo", G_GLOBE, 0xFF0669DE},
            {"vending", G_STORE, 0xFF00D2FF},
            {"play store", G_STORE, 0xFF00D2FF},
            {"settings", G_GEAR, 0xFF94A3B8},
            {"ajustes", G_GEAR, 0xFF94A3B8},
            {"configura", G_GEAR, 0xFF94A3B8},
            {"documentsui", G_FOLDER, 0xFFF59E0B},
            {"filemanager", G_FOLDER, 0xFFF59E0B},
            {"arquivos", G_FOLDER, 0xFFF59E0B},
            {"files", G_FOLDER, 0xFFF59E0B},
            {"tailscale", G_DOTS, 0xFF38BDF8},
            {"ppsspp", G_GAMEPAD, 0xFF2563EB},
            {"igames", G_GAMEPAD, 0xFF8B5CF6},
            {"psp", G_GAMEPAD, 0xFF2563EB},
            {"emulator", G_GAMEPAD, 0xFF8B5CF6},
            {"projetor", G_PROJECTOR, 0xFF22D3EE},
            {"mlab", G_PROJECTOR, 0xFF22D3EE},
            {"atvlauncher", G_TV, 0xFF34D399},
            {"atv launcher", G_TV, 0xFF34D399},
            {"videolan", G_CONE, 0xFFFF7900},
            {"vlc", G_CONE, 0xFFFF7900},
            {"plex", G_CHEVRON, 0xFFE5A00D},
            {"jellyfin", G_FILM, 0xFFAA5CC3},
            {"kodi", G_FILM, 0xFF17B2E7},
            {"primevideo", G_PLAY_TUBE, 0xFF00A8E1},
            {"amazon", G_PLAY_TUBE, 0xFF00A8E1},
            {"disney", G_STAR, 0xFF113CCF},
            {"hbo", G_FILM, 0xFF5822B4},
            {"wbd.stream", G_FILM, 0xFF002BE7},
            {"twitch", G_CHAT, 0xFF9146FF},
            {"telegram", G_CHAT, 0xFF229ED9},
            {"whatsapp", G_CHAT, 0xFF25D366},
            {"instagram", G_CAMERA, 0xFFE1306C},
            {"chrome", G_GLOBE, 0xFF4285F4},
            {"firefox", G_GLOBE, 0xFFFF7139},
            {"browser", G_GLOBE, 0xFF38BDF8},
            {"navegador", G_GLOBE, 0xFF38BDF8},
            {"music", G_MUSIC, 0xFFEC4899},
            {"musica", G_MUSIC, 0xFFEC4899},
            {"música", G_MUSIC, 0xFFEC4899},
            {"camera", G_CAMERA, 0xFF64748B},
            {"câmera", G_CAMERA, 0xFF64748B},
            {"gallery", G_CAMERA, 0xFFF472B6},
            {"galeria", G_CAMERA, 0xFFF472B6},
            {"pluto", G_TV, 0xFFFACC15},
            {"viki", G_PLAY_TUBE, 0xFF0C9BFF},
    };

    private static final Map<String, Bitmap> CACHE = new HashMap<>();

    private AppIcons() {
    }

    /** Cor da marca: conhecida, ou dominante do icone. */
    public static int brandColor(String pkg, String label, Drawable icon) {
        Object[] k = known(pkg, label);
        if (k != null) return (Integer) k[2];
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
        int glyph = k != null ? (Integer) k[1] : G_FALLBACK;
        int brand = k != null ? (Integer) k[2] : AppColors.colorFor(pkg, icon);
        boolean neon = Skin.isNeon();
        float s = size;
        float radius = s * (neon ? 0.10f : 0.24f);
        RectF tile = new RectF(1, 1, s - 1, s - 1);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        if (neon) {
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

        float cx = s / 2f;
        float cy = s / 2f;
        float r = s * 0.30f; // respiro consistente do glifo
        if (glyph == G_FALLBACK) {
            drawOriginalIcon(c, icon, s, neon);
        } else {
            int glyphColor = neon ? Skin.brighten(brand) : Color.WHITE;
            drawGlyph(c, glyph, cx, cy, r, glyphColor, brand, neon);
        }
        return bmp;
    }

    /** Icone original com respiro, recortado no formato do tile. */
    private static void drawOriginalIcon(Canvas c, Drawable icon, float s, boolean neon) {
        if (icon == null) {
            drawGlyph(c, G_STAR, s / 2f, s / 2f, s * 0.28f,
                    neon ? Skin.NEON_AMBER : Color.WHITE, Skin.NEON_AMBER, neon);
            return;
        }
        float pad = s * (neon ? 0.20f : 0.17f);
        int left = Math.round(pad);
        int top = Math.round(pad);
        int right = Math.round(s - pad);
        int bottom = Math.round(s - pad);
        // Sombra suave para o icone nao flutuar solto sobre o tile.
        Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
        shadow.setColor(0x33000000);
        c.drawRoundRect(new RectF(left, top + s * 0.02f, right, bottom + s * 0.02f),
                s * 0.16f, s * 0.16f, shadow);
        icon.setBounds(left, top, right, bottom);
        icon.draw(c);
    }

    // ------------------------------------------------------------ glifos
    // Desenhos proprios e limpos, so com primitivas (circulo, arco, path).
    // (cx, cy) e o centro, r o raio util; a cor ja vem resolvida p/ a skin.

    private static Paint fill(int color, boolean neon, float glow) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        if (neon) p.setShadowLayer(glow, 0, 0, Skin.withAlpha(color, 220));
        return p;
    }

    private static Paint stroke(int color, float width, boolean neon, float glow) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
        if (neon) p.setShadowLayer(glow, 0, 0, Skin.withAlpha(color, 220));
        return p;
    }

    private static void drawGlyph(Canvas c, int glyph, float cx, float cy,
                                  float r, int color, int brand, boolean neon) {
        float glow = r * 0.35f;
        Paint f = fill(color, neon, glow);
        Paint st = stroke(color, r * 0.16f, neon, glow);
        // No vidro, o "furo" do glifo usa a cor escurecida do tile.
        int hole = neon ? 0xFF0B0918 : AppColors.darken(brand, 0.5f);
        Paint holePaint = fill(hole, false, 0);

        switch (glyph) {
            case G_PLAY_TUBE: {
                RectF box = new RectF(cx - r * 1.15f, cy - r * 0.82f,
                        cx + r * 1.15f, cy + r * 0.82f);
                c.drawRoundRect(box, r * 0.42f, r * 0.42f, f);
                Path tri = new Path();
                tri.moveTo(cx - r * 0.28f, cy - r * 0.42f);
                tri.lineTo(cx + r * 0.48f, cy);
                tri.lineTo(cx - r * 0.28f, cy + r * 0.42f);
                tri.close();
                c.drawPath(tri, holePaint);
                break;
            }
            case G_SWIRL: {
                // Espiral/olho: arcos concentricos abertos + pupila.
                Paint arc = stroke(color, r * 0.24f, neon, glow);
                RectF outer = new RectF(cx - r, cy - r, cx + r, cy + r);
                c.drawArc(outer, -40, 290, false, arc);
                RectF mid = new RectF(cx - r * 0.58f, cy - r * 0.58f,
                        cx + r * 0.58f, cy + r * 0.58f);
                c.drawArc(mid, 120, 280, false, arc);
                c.drawCircle(cx, cy, r * 0.20f, f);
                break;
            }
            case G_RIBBON_N: {
                // N em fita: duas hastes + diagonal mais clara.
                float w = r * 0.34f;
                c.drawRect(cx - r * 0.72f, cy - r, cx - r * 0.72f + w, cy + r, f);
                c.drawRect(cx + r * 0.72f - w, cy - r, cx + r * 0.72f, cy + r, f);
                Path diag = new Path();
                diag.moveTo(cx - r * 0.72f, cy - r);
                diag.lineTo(cx - r * 0.72f + w, cy - r);
                diag.lineTo(cx + r * 0.72f, cy + r);
                diag.lineTo(cx + r * 0.72f - w, cy + r);
                diag.close();
                Paint diagPaint = fill(neon ? Skin.NEON_MAGENTA
                        : Skin.withAlpha(Color.WHITE, 200), neon, glow);
                c.drawPath(diag, diagPaint);
                break;
            }
            case G_WAVES: {
                c.drawCircle(cx, cy, r * 1.05f, f);
                Paint wave = stroke(hole, r * 0.15f, false, 0);
                for (int i = 0; i < 3; i++) {
                    float rr = r * (0.78f - i * 0.26f);
                    float yy = cy + r * (0.34f - i * 0.30f);
                    RectF arcBox = new RectF(cx - rr, yy - rr * 0.72f,
                            cx + rr, yy + rr * 0.72f);
                    c.drawArc(arcBox, 205, 130, false, wave);
                }
                break;
            }
            case G_HEX_PLAY: {
                Path hex = new Path();
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI / 6 + i * Math.PI / 3;
                    float x = cx + (float) Math.cos(a) * r * 1.08f;
                    float y = cy + (float) Math.sin(a) * r * 1.08f;
                    if (i == 0) hex.moveTo(x, y); else hex.lineTo(x, y);
                }
                hex.close();
                c.drawPath(hex, stroke(color, r * 0.17f, neon, glow));
                Path tri = new Path();
                tri.moveTo(cx - r * 0.30f, cy - r * 0.46f);
                tri.lineTo(cx + r * 0.52f, cy);
                tri.lineTo(cx - r * 0.30f, cy + r * 0.46f);
                tri.close();
                c.drawPath(tri, f);
                break;
            }
            case G_CLAPPER: {
                // Claquete: corpo + tampa listrada inclinada.
                RectF body = new RectF(cx - r, cy - r * 0.35f, cx + r, cy + r * 0.85f);
                c.drawRoundRect(body, r * 0.14f, r * 0.14f, f);
                c.save();
                c.rotate(-14, cx - r, cy - r * 0.45f);
                RectF lid = new RectF(cx - r, cy - r * 0.85f, cx + r, cy - r * 0.42f);
                c.drawRoundRect(lid, r * 0.12f, r * 0.12f, f);
                Paint stripe = fill(hole, false, 0);
                for (int i = 0; i < 4; i++) {
                    float x = cx - r * 0.72f + i * r * 0.52f;
                    Path s = new Path();
                    s.moveTo(x, cy - r * 0.42f);
                    s.lineTo(x + r * 0.24f, cy - r * 0.85f);
                    s.lineTo(x + r * 0.46f, cy - r * 0.85f);
                    s.lineTo(x + r * 0.22f, cy - r * 0.42f);
                    s.close();
                    c.drawPath(s, stripe);
                }
                c.restore();
                Path tri = new Path();
                tri.moveTo(cx - r * 0.24f, cy + r * 0.02f);
                tri.lineTo(cx + r * 0.40f, cy + r * 0.26f);
                tri.lineTo(cx - r * 0.24f, cy + r * 0.50f);
                tri.close();
                c.drawPath(tri, holePaint);
                break;
            }
            case G_GLOBE: {
                c.drawCircle(cx, cy, r, stroke(color, r * 0.15f, neon, glow));
                RectF meridian = new RectF(cx - r * 0.45f, cy - r, cx + r * 0.45f, cy + r);
                c.drawOval(meridian, stroke(color, r * 0.11f, neon, glow));
                c.drawLine(cx - r, cy, cx + r, cy, stroke(color, r * 0.11f, neon, glow));
                break;
            }
            case G_STORE: {
                // Triangulo de play da loja, em 3 faixas de cor no vidro.
                Path tri = new Path();
                tri.moveTo(cx - r * 0.62f, cy - r);
                tri.lineTo(cx + r * 0.95f, cy);
                tri.lineTo(cx - r * 0.62f, cy + r);
                tri.close();
                if (neon) {
                    c.drawPath(tri, stroke(color, r * 0.17f, true, glow));
                    Path inner = new Path();
                    inner.moveTo(cx - r * 0.62f, cy - r);
                    inner.lineTo(cx + r * 0.20f, cy - r * 0.18f);
                    inner.lineTo(cx - r * 0.62f, cy + r);
                    c.drawPath(inner, stroke(Skin.NEON_MAGENTA, r * 0.13f, true, glow));
                } else {
                    c.drawPath(tri, fill(0xFF00D2FF, false, 0));
                    Path fold = new Path();
                    fold.moveTo(cx - r * 0.62f, cy - r);
                    fold.lineTo(cx + r * 0.28f, cy - r * 0.22f);
                    fold.lineTo(cx - r * 0.62f, cy + r * 0.1f);
                    fold.close();
                    c.drawPath(fold, fill(0xFFFFCE00, false, 0));
                    Path fold2 = new Path();
                    fold2.moveTo(cx - r * 0.62f, cy + r);
                    fold2.lineTo(cx + r * 0.28f, cy + r * 0.22f);
                    fold2.lineTo(cx - r * 0.62f, cy + r * 0.1f);
                    fold2.close();
                    c.drawPath(fold2, fill(0xFFFF3A44, false, 0));
                }
                break;
            }
            case G_GEAR: {
                Paint teeth = stroke(color, r * 0.30f, neon, glow);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    float x1 = cx + (float) Math.cos(a) * r * 0.62f;
                    float y1 = cy + (float) Math.sin(a) * r * 0.62f;
                    float x2 = cx + (float) Math.cos(a) * r * 0.98f;
                    float y2 = cy + (float) Math.sin(a) * r * 0.98f;
                    c.drawLine(x1, y1, x2, y2, teeth);
                }
                c.drawCircle(cx, cy, r * 0.66f, f);
                c.drawCircle(cx, cy, r * 0.30f, holePaint);
                break;
            }
            case G_FOLDER: {
                Path folder = new Path();
                folder.moveTo(cx - r, cy - r * 0.55f);
                folder.lineTo(cx - r * 0.25f, cy - r * 0.55f);
                folder.lineTo(cx + r * 0.05f, cy - r * 0.25f);
                folder.lineTo(cx + r, cy - r * 0.25f);
                folder.lineTo(cx + r, cy + r * 0.75f);
                folder.lineTo(cx - r, cy + r * 0.75f);
                folder.close();
                c.drawPath(folder, f);
                Paint flap = fill(Skin.withAlpha(neon ? color : Color.WHITE, 90),
                        false, 0);
                RectF flapBox = new RectF(cx - r, cy + r * 0.05f, cx + r, cy + r * 0.75f);
                c.drawRoundRect(flapBox, r * 0.12f, r * 0.12f, flap);
                break;
            }
            case G_DOTS: {
                // Grade 3x3 de pontos ligados (malha).
                float step = r * 0.78f;
                Paint link = stroke(Skin.withAlpha(color, 150), r * 0.09f, neon, glow);
                for (int i = -1; i <= 1; i++) {
                    c.drawLine(cx - step, cy + i * step, cx + step, cy + i * step, link);
                    c.drawLine(cx + i * step, cy - step, cx + i * step, cy + step, link);
                }
                for (int ix = -1; ix <= 1; ix++) {
                    for (int iy = -1; iy <= 1; iy++) {
                        boolean center = ix == 0 && iy == 0;
                        c.drawCircle(cx + ix * step, cy + iy * step,
                                center ? r * 0.24f : r * 0.17f, f);
                    }
                }
                break;
            }
            case G_GAMEPAD: {
                RectF body = new RectF(cx - r * 1.12f, cy - r * 0.62f,
                        cx + r * 1.12f, cy + r * 0.72f);
                c.drawRoundRect(body, r * 0.62f, r * 0.62f, f);
                Paint cross = stroke(hole, r * 0.16f, false, 0);
                float dx = cx - r * 0.55f;
                c.drawLine(dx - r * 0.30f, cy, dx + r * 0.30f, cy, cross);
                c.drawLine(dx, cy - r * 0.30f, dx, cy + r * 0.30f, cross);
                c.drawCircle(cx + r * 0.42f, cy - r * 0.22f, r * 0.14f, holePaint);
                c.drawCircle(cx + r * 0.72f, cy + r * 0.10f, r * 0.14f, holePaint);
                break;
            }
            case G_PROJECTOR: {
                // Projetor + feixe de luz.
                Path beam = new Path();
                beam.moveTo(cx - r * 0.15f, cy - r * 0.12f);
                beam.lineTo(cx + r * 1.1f, cy - r * 0.85f);
                beam.lineTo(cx + r * 1.1f, cy + r * 0.85f);
                beam.lineTo(cx - r * 0.15f, cy + r * 0.12f);
                beam.close();
                c.drawPath(beam, fill(Skin.withAlpha(color, neon ? 110 : 130),
                        neon, glow));
                RectF body = new RectF(cx - r * 1.05f, cy - r * 0.52f,
                        cx - r * 0.05f, cy + r * 0.52f);
                c.drawRoundRect(body, r * 0.22f, r * 0.22f, f);
                c.drawCircle(cx - r * 0.55f, cy, r * 0.26f, holePaint);
                c.drawCircle(cx - r * 0.55f, cy, r * 0.12f, f);
                break;
            }
            case G_TV: {
                c.drawLine(cx - r * 0.55f, cy - r * 1.05f, cx, cy - r * 0.55f, st);
                c.drawLine(cx + r * 0.55f, cy - r * 1.05f, cx, cy - r * 0.55f, st);
                RectF screen = new RectF(cx - r * 1.05f, cy - r * 0.55f,
                        cx + r * 1.05f, cy + r * 0.85f);
                c.drawRoundRect(screen, r * 0.20f, r * 0.20f,
                        stroke(color, r * 0.17f, neon, glow));
                Path tri = new Path();
                tri.moveTo(cx - r * 0.26f, cy - r * 0.12f);
                tri.lineTo(cx + r * 0.42f, cy + r * 0.15f);
                tri.lineTo(cx - r * 0.26f, cy + r * 0.42f);
                tri.close();
                c.drawPath(tri, f);
                break;
            }
            case G_CONE: {
                Path cone = new Path();
                cone.moveTo(cx, cy - r * 1.05f);
                cone.lineTo(cx + r * 0.78f, cy + r * 0.72f);
                cone.lineTo(cx - r * 0.78f, cy + r * 0.72f);
                cone.close();
                c.drawPath(cone, f);
                Paint band = fill(hole, false, 0);
                Path b1 = new Path();
                b1.moveTo(cx - r * 0.34f, cy - r * 0.28f);
                b1.lineTo(cx + r * 0.34f, cy - r * 0.28f);
                b1.lineTo(cx + r * 0.47f, cy + r * 0.02f);
                b1.lineTo(cx - r * 0.47f, cy + r * 0.02f);
                b1.close();
                c.drawPath(b1, band);
                RectF base = new RectF(cx - r * 0.95f, cy + r * 0.72f,
                        cx + r * 0.95f, cy + r * 0.95f);
                c.drawRoundRect(base, r * 0.1f, r * 0.1f, f);
                break;
            }
            case G_CHEVRON: {
                Path chev = new Path();
                chev.moveTo(cx - r * 0.55f, cy - r);
                chev.lineTo(cx + r * 0.75f, cy);
                chev.lineTo(cx - r * 0.55f, cy + r);
                chev.lineTo(cx - r * 0.55f, cy + r * 0.45f);
                chev.lineTo(cx + r * 0.05f, cy);
                chev.lineTo(cx - r * 0.55f, cy - r * 0.45f);
                chev.close();
                c.drawPath(chev, f);
                break;
            }
            case G_MUSIC: {
                c.drawCircle(cx - r * 0.42f, cy + r * 0.62f, r * 0.34f, f);
                c.drawCircle(cx + r * 0.58f, cy + r * 0.42f, r * 0.34f, f);
                Paint stem = stroke(color, r * 0.16f, neon, glow);
                c.drawLine(cx - r * 0.10f, cy + r * 0.62f, cx - r * 0.10f, cy - r * 0.85f, stem);
                c.drawLine(cx + r * 0.90f, cy + r * 0.42f, cx + r * 0.90f, cy - r * 1.05f, stem);
                Path flag = new Path();
                flag.moveTo(cx - r * 0.10f, cy - r * 0.85f);
                flag.lineTo(cx + r * 0.90f, cy - r * 1.05f);
                flag.lineTo(cx + r * 0.90f, cy - r * 0.55f);
                flag.lineTo(cx - r * 0.10f, cy - r * 0.35f);
                flag.close();
                c.drawPath(flag, f);
                break;
            }
            case G_CHAT: {
                RectF bubble = new RectF(cx - r, cy - r * 0.85f, cx + r, cy + r * 0.55f);
                c.drawRoundRect(bubble, r * 0.34f, r * 0.34f, f);
                Path tail = new Path();
                tail.moveTo(cx - r * 0.45f, cy + r * 0.50f);
                tail.lineTo(cx - r * 0.55f, cy + r * 1.0f);
                tail.lineTo(cx + r * 0.05f, cy + r * 0.52f);
                tail.close();
                c.drawPath(tail, f);
                for (int i = -1; i <= 1; i++) {
                    c.drawCircle(cx + i * r * 0.48f, cy - r * 0.15f, r * 0.14f, holePaint);
                }
                break;
            }
            case G_FILM: {
                RectF strip = new RectF(cx - r * 0.95f, cy - r * 0.95f,
                        cx + r * 0.95f, cy + r * 0.95f);
                c.drawRoundRect(strip, r * 0.18f, r * 0.18f,
                        stroke(color, r * 0.16f, neon, glow));
                Paint perf = fill(color, neon, glow);
                for (int i = 0; i < 3; i++) {
                    float y = cy - r * 0.62f + i * r * 0.62f;
                    c.drawRoundRect(new RectF(cx - r * 0.78f, y - r * 0.16f,
                            cx - r * 0.50f, y + r * 0.16f), r * 0.06f, r * 0.06f, perf);
                    c.drawRoundRect(new RectF(cx + r * 0.50f, y - r * 0.16f,
                            cx + r * 0.78f, y + r * 0.16f), r * 0.06f, r * 0.06f, perf);
                }
                Path tri = new Path();
                tri.moveTo(cx - r * 0.24f, cy - r * 0.36f);
                tri.lineTo(cx + r * 0.38f, cy);
                tri.lineTo(cx - r * 0.24f, cy + r * 0.36f);
                tri.close();
                c.drawPath(tri, f);
                break;
            }
            case G_CAMERA: {
                RectF body = new RectF(cx - r * 1.05f, cy - r * 0.70f,
                        cx + r * 1.05f, cy + r * 0.80f);
                c.drawRoundRect(body, r * 0.28f, r * 0.28f,
                        stroke(color, r * 0.17f, neon, glow));
                c.drawCircle(cx, cy + r * 0.05f, r * 0.42f,
                        stroke(color, r * 0.15f, neon, glow));
                c.drawCircle(cx, cy + r * 0.05f, r * 0.16f, f);
                c.drawCircle(cx + r * 0.72f, cy - r * 0.38f, r * 0.10f, f);
                break;
            }
            case G_STAR:
            default:
                c.drawPath(Skin.starPath(cx, cy, r * 1.05f), f);
                break;
        }
    }
}
