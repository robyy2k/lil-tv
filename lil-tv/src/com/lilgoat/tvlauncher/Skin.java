package com.lilgoat.tvlauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

/**
 * Sistema de skins da Lil TV (v1.2.0).
 *
 * Skin 0 — "Liquid Glass": o visual original estilo Apple TV (vidro fumê,
 * cantos bem arredondados, anel branco fino no foco). Implementado pelo
 * Glass.java, sem mudanca.
 *
 * Skin 1 — "Letreiro Neon": cinema de rua retro. O projetor vira a fachada
 * de um cinema antigo a noite: fundo quase preto azulado, letreiro com
 * lampadinhas ambar, neon magenta/ciano, tipografia condensada em caixa
 * alta + monoespacada nos detalhes, scanlines sutis sobre o showcase e
 * cards pretos com borda dupla de neon na cor da marca do app. O foco
 * acende o neon (borda grossa + brilho em camadas + lampadas do topo do
 * card mais fortes). Tudo desenhado com Paint/GradientDrawable — nada de
 * blur em tempo real, para o H713 aguentar.
 *
 * A skin ativa fica em SharedPreferences ("skin") e trocar recria a
 * Activity (recreate()), entao todas as telas/overlays nascem ja na skin
 * certa, sem reiniciar o aparelho.
 */
public final class Skin {

    public static final int GLASS = 0;
    public static final int NEON = 1;

    public static final String[] NAMES = {"Liquid Glass", "Letreiro Neon"};
    public static final String[] DESCRIPTIONS = {
            "Vidro fumê estilo Apple TV, calmo e cinematográfico",
            "Cinema de rua retrô: letreiro, neon e scanlines",
    };

    // Paleta do Letreiro Neon.
    public static final int NEON_BG = 0xFF070510;
    public static final int NEON_PANEL = 0xE60B0918;
    public static final int NEON_AMBER = 0xFFFFB340;
    public static final int NEON_MAGENTA = 0xFFFF2E88;
    public static final int NEON_CYAN = 0xFF22D3EE;
    public static final int NEON_TEXT = 0xFFFFF3E0;
    public static final int NEON_MUTED = 0xB3FFE8C7;

    private static int current = GLASS;

    private Skin() {
    }

    public static void setCurrent(int skin) {
        current = skin == NEON ? NEON : GLASS;
    }

    public static int current() {
        return current;
    }

    public static boolean isNeon() {
        return current == NEON;
    }

    public static String name() {
        return NAMES[current];
    }

    // ---------------------------------------------------------- cores/tipos

    public static int accent() {
        return isNeon() ? NEON_AMBER : 0xFF7DD3FC;
    }

    public static int accent2() {
        return isNeon() ? NEON_MAGENTA : 0xFFA78BFA;
    }

    public static int textPrimary() {
        return isNeon() ? NEON_TEXT : Color.WHITE;
    }

    public static int textSecondary() {
        return isNeon() ? NEON_MUTED : 0xB3FFFFFF;
    }

    public static int overlayScrim() {
        return isNeon() ? 0xE6070510 : 0xE6050710;
    }

    public static int screenScrim() {
        return isNeon() ? 0xD9070510 : 0x73050710;
    }

    /** Raio dos cards: vidro bem redondo x letreiro quase reto. */
    public static float cardRadiusDp() {
        return isNeon() ? 8f : 20f;
    }

    public static Typeface titleTypeface() {
        if (isNeon()) {
            return Typeface.create("sans-serif-condensed", Typeface.BOLD);
        }
        return Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
    }

    public static Typeface bodyTypeface(boolean bold) {
        if (isNeon()) {
            return Typeface.create("sans-serif-condensed",
                    bold ? Typeface.BOLD : Typeface.NORMAL);
        }
        return Typeface.create(Typeface.SANS_SERIF,
                bold ? Typeface.BOLD : Typeface.NORMAL);
    }

    public static Typeface monoTypeface(boolean bold) {
        if (isNeon()) {
            return Typeface.create(Typeface.MONOSPACE,
                    bold ? Typeface.BOLD : Typeface.NORMAL);
        }
        return bodyTypeface(bold);
    }

    /** Caixa alta so no letreiro (a condensada pede caixa alta). */
    public static String display(String s) {
        return isNeon() && s != null ? s.toUpperCase(java.util.Locale.ROOT) : s;
    }

    // ------------------------------------------------------------- paineis

    /** Painel generico (menu, overlay, item): vidro ou neon. */
    public static Drawable panel(Context ctx, float radiusDp, boolean focused) {
        if (!isNeon()) {
            return focused
                    ? Glass.liquidGlassFocused(ctx, radiusDp, Glass.FRIO)
                    : Glass.liquidGlass(ctx, radiusDp, Glass.FRIO);
        }
        return new NeonPanelDrawable(ctx, radiusDp, NEON_MAGENTA, focused, false);
    }

    /** Painel grande com lampadinhas no topo (menu lateral, overlays). */
    public static Drawable marqueePanel(Context ctx, float radiusDp) {
        if (!isNeon()) return Glass.liquidGlass(ctx, radiusDp, Glass.FRIO);
        return new NeonPanelDrawable(ctx, radiusDp, NEON_AMBER, false, true);
    }

    /**
     * Card de app: no vidro, sussurro da cor da marca; no letreiro, preto
     * com borda dupla de neon na cor da marca + lampadas no topo.
     */
    public static Drawable cardPanel(Context ctx, int brandRgb, boolean focused) {
        if (!isNeon()) {
            return focused
                    ? Glass.liquidGlassTintedFocused(ctx, cardRadiusDp(), brandRgb)
                    : Glass.liquidGlassTinted(ctx, cardRadiusDp(), brandRgb);
        }
        return new NeonPanelDrawable(ctx, cardRadiusDp(),
                brighten(brandRgb), focused, true);
    }

    /** Pill de data/hora/clima: vidro ou "ingresso" preto com borda ambar. */
    public static Drawable chipPanel(Context ctx) {
        if (!isNeon()) return Glass.liquidGlass(ctx, 18, Glass.NEUTRO);
        return new NeonPanelDrawable(ctx, 6, NEON_AMBER, false, false);
    }

    /** Fundo de emergencia sem foto, na paleta da skin. */
    public static GradientDrawable fallbackBackground() {
        if (!isNeon()) return Glass.darkBackground();
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF0D0620, 0xFF1A0533, 0xFF070510});
    }

    /** Scanlines sutis do letreiro (so neon); null no vidro. */
    public static Drawable scanlines() {
        return isNeon() ? new ScanlinesDrawable() : null;
    }

    /** Clareia a cor da marca ate virar neon legivel sobre preto. */
    public static int brighten(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[1] = Math.max(0.55f, Math.min(0.95f, hsv[1]));
        hsv[2] = Math.max(0.85f, hsv[2]);
        return Color.HSVToColor(hsv);
    }

    public static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    // ------------------------------------------------- drawable do letreiro

    /**
     * Painel do Letreiro Neon: preto azulado em gradiente, borda dupla de
     * neon (externa na cor, interna fina translucida), lampadinhas ambar
     * ao longo do topo e, no foco, brilho em camadas ao redor da borda
     * (substituto barato de glow/blur: 3 tracos translucidos).
     */
    static final class NeonPanelDrawable extends Drawable {
        private final float radiusPx;
        private final int neon;
        private final boolean focused;
        private final boolean bulbs;
        private final float dp1;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private Shader fillShader;

        NeonPanelDrawable(Context ctx, float radiusDp, int neonColor,
                          boolean focused, boolean bulbs) {
            this.radiusPx = Glass.dp(ctx, radiusDp);
            this.neon = neonColor;
            this.focused = focused;
            this.bulbs = bulbs;
            this.dp1 = Glass.dp(ctx, 1);
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            super.onBoundsChange(bounds);
            fillShader = new LinearGradient(0, bounds.top, 0, bounds.bottom,
                    focused ? 0xF2161030 : 0xE60B0918,
                    focused ? 0xF20A0618 : 0xE6070512,
                    Shader.TileMode.CLAMP);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float inset = focused ? dp1 * 3 : dp1;
            rect.set(b.left + inset, b.top + inset,
                    b.right - inset, b.bottom - inset);

            // Brilho do foco: tracos largos e translucidos atras da borda.
            if (focused) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setShader(null);
                for (int i = 3; i >= 1; i--) {
                    paint.setStrokeWidth(dp1 * (2 + i * 3));
                    paint.setColor(withAlpha(neon, 26 + (3 - i) * 22));
                    canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
                }
            }

            // Corpo preto azulado.
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(fillShader);
            paint.setColor(Color.WHITE);
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
            paint.setShader(null);

            // Borda externa de neon + filete interno (borda dupla).
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp1 * (focused ? 3 : 1.6f));
            paint.setColor(withAlpha(neon, focused ? 255 : 190));
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
            float inner = dp1 * 4;
            RectF innerRect = new RectF(rect.left + inner, rect.top + inner,
                    rect.right - inner, rect.bottom - inner);
            paint.setStrokeWidth(dp1);
            paint.setColor(withAlpha(neon, focused ? 140 : 70));
            canvas.drawRoundRect(innerRect,
                    Math.max(0, radiusPx - inner),
                    Math.max(0, radiusPx - inner), paint);

            // Lampadinhas do letreiro ao longo do topo.
            if (bulbs && rect.width() > dp1 * 60) {
                paint.setStyle(Paint.Style.FILL);
                float step = dp1 * 18;
                float r = dp1 * (focused ? 2.6f : 2.1f);
                float y = rect.top + dp1 * 7;
                int n = 0;
                for (float x = rect.left + dp1 * 14;
                     x < rect.right - dp1 * 10; x += step, n++) {
                    boolean lit = focused || n % 2 == 0;
                    paint.setColor(withAlpha(NEON_AMBER, lit ? 235 : 90));
                    canvas.drawCircle(x, y, r, paint);
                    if (lit) {
                        paint.setColor(withAlpha(0xFFFFFFFF, 200));
                        canvas.drawCircle(x, y, r * 0.45f, paint);
                    }
                }
            }
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Linhas horizontais finas e translucidas (CRT de cinema antigo). */
    static final class ScanlinesDrawable extends Drawable {
        private final Paint paint = new Paint();

        ScanlinesDrawable() {
            paint.setColor(0x12000000);
            paint.setStrokeWidth(2f);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            for (int y = b.top; y < b.bottom; y += 6) {
                canvas.drawLine(b.left, y, b.right, y, paint);
            }
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Caminho de estrela (detalhe do letreiro), reutilizavel. */
    public static Path starPath(float cx, float cy, float r) {
        Path p = new Path();
        for (int i = 0; i < 10; i++) {
            double angle = -Math.PI / 2 + i * Math.PI / 5;
            float rad = (i % 2 == 0) ? r : r * 0.45f;
            float x = cx + (float) (Math.cos(angle) * rad);
            float y = cy + (float) (Math.sin(angle) * rad);
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.close();
        return p;
    }
}
