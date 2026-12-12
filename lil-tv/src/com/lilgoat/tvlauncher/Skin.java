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
 * Skin 2 — "Cinema" (v1.3.0, variante "Posteres" aprovada pelo
 * Roberth): reformulacao de layout, nao so de cores. Editorial preto/
 * vermelho escuro, SEM showcase/filmes girando: eyebrow "SESSAO
 * PRIVADA", titulo "Cinema." extra-light e somente os tres streamings
 * (Nuvio, Crunchyroll, YouCine) como posteres verticais altos
 * numerados, com wash escuro da marca e icone original arredondado.
 * O foco cresce/eleva com animacao suave (MainActivity). O resto das
 * funcoes continua no menu lateral, na mesma paleta.
 *
 * A skin ativa fica em SharedPreferences ("skin") e trocar recria a
 * Activity (recreate()), entao todas as telas/overlays nascem ja na skin
 * certa, sem reiniciar o aparelho.
 */
public final class Skin {

    public static final int GLASS = 0;
    public static final int NEON = 1;
    public static final int CINEMA = 2;

    public static final String[] NAMES = {"Liquid Glass", "Letreiro Neon", "Cinema"};
    public static final String[] DESCRIPTIONS = {
            "Vidro fumê estilo Apple TV, calmo e cinematográfico",
            "Cinema de rua retrô: letreiro, neon e scanlines",
            "Pôsteres editoriais preto/vermelho: só Nuvio, Crunchyroll e YouCine",
    };

    // Paleta do Letreiro Neon.
    public static final int NEON_BG = 0xFF070510;
    public static final int NEON_PANEL = 0xE60B0918;
    public static final int NEON_AMBER = 0xFFFFB340;
    public static final int NEON_MAGENTA = 0xFFFF2E88;
    public static final int NEON_CYAN = 0xFF22D3EE;
    public static final int NEON_TEXT = 0xFFFFF3E0;
    public static final int NEON_MUTED = 0xB3FFE8C7;

    // Paleta do Cinema: preto profundo + vermelho escuro/carmesim.
    public static final int CINEMA_BG = 0xFF050000;
    public static final int CINEMA_PANEL = 0xF20D0205;
    public static final int CINEMA_RED = 0xFFC8102E;
    public static final int CINEMA_RED_BRIGHT = 0xFFE01A2B;
    public static final int CINEMA_RED_DARK = 0xFF7A0C1D;
    public static final int CINEMA_RED_DEEP = 0xFF3D040E;
    public static final int CINEMA_TEXT = 0xFFF5E9E2;
    public static final int CINEMA_MUTED = 0xB3E8CFC4;

    private static int current = GLASS;

    private Skin() {
    }

    public static void setCurrent(int skin) {
        current = (skin == NEON || skin == CINEMA) ? skin : GLASS;
    }

    public static int current() {
        return current;
    }

    public static boolean isNeon() {
        return current == NEON;
    }

    public static boolean isCinema() {
        return current == CINEMA;
    }

    public static String name() {
        return NAMES[current];
    }

    // ---------------------------------------------------------- cores/tipos

    public static int accent() {
        if (isCinema()) return CINEMA_RED_BRIGHT;
        return isNeon() ? NEON_AMBER : 0xFF7DD3FC;
    }

    public static int accent2() {
        if (isCinema()) return CINEMA_RED_DARK;
        return isNeon() ? NEON_MAGENTA : 0xFFA78BFA;
    }

    public static int textPrimary() {
        if (isCinema()) return CINEMA_TEXT;
        return isNeon() ? NEON_TEXT : Color.WHITE;
    }

    public static int textSecondary() {
        if (isCinema()) return CINEMA_MUTED;
        return isNeon() ? NEON_MUTED : 0xB3FFFFFF;
    }

    public static int overlayScrim() {
        if (isCinema()) return 0xE6050000;
        return isNeon() ? 0xE6070510 : 0xE6050710;
    }

    public static int screenScrim() {
        if (isCinema()) return 0xE6050000;
        return isNeon() ? 0xD9070510 : 0x73050710;
    }

    /** Raio dos cards: vidro/Cinema bem redondos, letreiro quase reto. */
    public static float cardRadiusDp() {
        return isNeon() ? 8f : isCinema() ? 18f : 20f;
    }

    public static Typeface titleTypeface() {
        if (isCinema()) {
            return Typeface.create("sans-serif", Typeface.BOLD);
        }
        if (isNeon()) {
            return Typeface.create("sans-serif-condensed", Typeface.BOLD);
        }
        return Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
    }

    /** Titulo editorial da Cinema: extra-light, como na previa aprovada. */
    public static Typeface cinemaLightTypeface() {
        return Typeface.create("sans-serif-light", Typeface.NORMAL);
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

    /** Caixa alta so no letreiro; a Cinema e editorial, caixa normal. */
    public static String display(String s) {
        return isNeon() && s != null
                ? s.toUpperCase(java.util.Locale.ROOT) : s;
    }

    // ------------------------------------------------------------- paineis

    /** Painel generico (menu, overlay, item): vidro, neon ou cinema. */
    public static Drawable panel(Context ctx, float radiusDp, boolean focused) {
        if (isCinema()) {
            return new CinemaPanelDrawable(ctx, radiusDp, focused, false);
        }
        if (!isNeon()) {
            return focused
                    ? Glass.liquidGlassFocused(ctx, radiusDp, Glass.FRIO)
                    : Glass.liquidGlass(ctx, radiusDp, Glass.FRIO);
        }
        return new NeonPanelDrawable(ctx, radiusDp, NEON_MAGENTA, focused, false);
    }

    /** Painel grande (menu lateral, overlays): lampadinhas ou cortina. */
    public static Drawable marqueePanel(Context ctx, float radiusDp) {
        if (isCinema()) return new CinemaPanelDrawable(ctx, radiusDp, false, false);
        if (!isNeon()) return Glass.liquidGlass(ctx, radiusDp, Glass.FRIO);
        return new NeonPanelDrawable(ctx, radiusDp, NEON_AMBER, false, true);
    }

    /**
     * Card de app: no vidro, sussurro da cor da marca; no letreiro, preto
     * com borda dupla de neon na cor da marca + lampadas no topo; no
     * cinema, preto com filete vermelho escuro (a marca nao quebra a
     * paleta vermelho/preto).
     */
    public static Drawable cardPanel(Context ctx, int brandRgb, boolean focused) {
        if (isCinema()) {
            return new CinemaPanelDrawable(ctx, cardRadiusDp(), focused, false);
        }
        if (!isNeon()) {
            return focused
                    ? Glass.liquidGlassTintedFocused(ctx, cardRadiusDp(), brandRgb)
                    : Glass.liquidGlassTinted(ctx, cardRadiusDp(), brandRgb);
        }
        return new NeonPanelDrawable(ctx, cardRadiusDp(),
                brighten(brandRgb), focused, true);
    }

    /** Pill de data/hora/clima: vidro, "ingresso" ou plaquinha da sala. */
    public static Drawable chipPanel(Context ctx) {
        if (isCinema()) return new CinemaPanelDrawable(ctx, 6, false, false);
        if (!isNeon()) return Glass.liquidGlass(ctx, 18, Glass.NEUTRO);
        return new NeonPanelDrawable(ctx, 6, NEON_AMBER, false, false);
    }

    /** Fundo de emergencia sem foto, na paleta da skin. */
    public static GradientDrawable fallbackBackground() {
        if (isCinema()) {
            return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xFF140205, 0xFF050000, 0xFF000000});
        }
        if (!isNeon()) return Glass.darkBackground();
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF0D0620, 0xFF1A0533, 0xFF070510});
    }

    // ------------------------------------------------------- cenario Cinema

    /** Fundo da sala: preto com um respiro vermelho bem sutil. */
    public static Drawable cinemaBackdrop(Context ctx) {
        return new CinemaBackdropDrawable(ctx);
    }

    /** Moldura da tela 16:9: so um filete vermelho escuro. */
    public static Drawable cinemaScreenFrame(Context ctx) {
        return new CinemaScreenFrameDrawable(ctx);
    }

    /**
     * Cartaz de streaming sob a tela: preto com borda vermelha escura;
     * no foco, borda vermelha viva + brilho suave. Nao instalado:
     * esmaecido.
     */
    public static Drawable cinemaPoster(Context ctx, boolean focused,
                                        boolean installed) {
        return new CinemaPosterDrawable(ctx, focused, installed, CINEMA_RED);
    }

    /** Poster com wash bem escurecido da cor da marca no fundo. */
    public static Drawable cinemaPoster(Context ctx, boolean focused,
                                        boolean installed, int brandRgb) {
        return new CinemaPosterDrawable(ctx, focused, installed, brandRgb);
    }

    /** Escurece uma cor mantendo o matiz (wash de marca sobre preto). */
    public static int darkenTo(int color, float value) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[1] = Math.min(0.85f, Math.max(0.45f, hsv[1]));
        hsv[2] = value;
        return Color.HSVToColor(hsv);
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

    // ------------------------------------------------- drawables do Cinema

    /**
     * Painel do Cinema: preto em gradiente sutil, filete vermelho escuro
     * e, no foco, borda carmesim viva com brilho suave (glow barato).
     */
    static final class CinemaPanelDrawable extends Drawable {
        private final float radiusPx;
        private final boolean focused;
        private final boolean curtain;
        private final float dp1;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private Shader fillShader;

        CinemaPanelDrawable(Context ctx, float radiusDp, boolean focused,
                            boolean curtain) {
            this.radiusPx = Glass.dp(ctx, radiusDp);
            this.focused = focused;
            this.curtain = curtain;
            this.dp1 = Glass.dp(ctx, 1);
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            super.onBoundsChange(bounds);
            fillShader = new LinearGradient(0, bounds.top, 0, bounds.bottom,
                    focused ? 0xF71C050B : 0xF20D0205,
                    focused ? 0xF7080103 : 0xF2050000,
                    Shader.TileMode.CLAMP);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float inset = focused ? dp1 * 3 : dp1;
            rect.set(b.left + inset, b.top + inset,
                    b.right - inset, b.bottom - inset);

            if (focused) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setShader(null);
                for (int i = 3; i >= 1; i--) {
                    paint.setStrokeWidth(dp1 * (2 + i * 3));
                    paint.setColor(withAlpha(CINEMA_RED_BRIGHT, 22 + (3 - i) * 20));
                    canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
                }
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setShader(fillShader);
            paint.setColor(Color.WHITE);
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
            paint.setShader(null);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp1 * (focused ? 2.6f : 1.4f));
            paint.setColor(focused ? CINEMA_RED_BRIGHT
                    : withAlpha(CINEMA_RED_DARK, 220));
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
            float inner = dp1 * 4;
            RectF innerRect = new RectF(rect.left + inner, rect.top + inner,
                    rect.right - inner, rect.bottom - inner);
            paint.setStrokeWidth(dp1);
            paint.setColor(withAlpha(CINEMA_RED, focused ? 110 : 55));
            canvas.drawRoundRect(innerRect,
                    Math.max(0, radiusPx - inner),
                    Math.max(0, radiusPx - inner), paint);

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

    /**
     * Fundo do Cinema minimalista: preto profundo com um respiro
     * vermelho escuro bem sutil atras da tela e vinheta leve. Nada mais.
     */
    static final class CinemaBackdropDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        // Grao de filme levissimo: pontos fixos (seed), custo zero/frame.
        private final float[] grain = new float[1400 * 2];

        CinemaBackdropDrawable(Context ctx) {
            java.util.Random r = new java.util.Random(42);
            for (int i = 0; i < grain.length; i++) grain[i] = r.nextFloat();
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            paint.setStyle(Paint.Style.FILL);
            // Glow radial vermelho-quase-preto atras dos posteres.
            paint.setShader(new android.graphics.RadialGradient(
                    b.centerX(), b.height() * 0.62f, b.width() * 0.58f,
                    new int[]{0xFF1D0308, 0xFF070001, 0xFF000000},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(b, paint);
            paint.setShader(null);
            // Vinheta leve nas bordas.
            paint.setShader(new android.graphics.RadialGradient(
                    b.centerX(), b.centerY(), b.width() * 0.72f,
                    new int[]{0x00000000, 0x00000000, 0x59000000},
                    new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(b, paint);
            paint.setShader(null);
            paint.setColor(0x14FFFFFF);
            for (int i = 0; i < grain.length; i += 2) {
                canvas.drawRect(b.left + grain[i] * b.width(),
                        b.top + grain[i + 1] * b.height(),
                        b.left + grain[i] * b.width() + 1.6f,
                        b.top + grain[i + 1] * b.height() + 1.6f, paint);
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
            return PixelFormat.OPAQUE;
        }
    }

    /**
     * Moldura da tela do Cinema: um filete vermelho escuro e uma sombra
     * interna bem leve. Sem sanefa, sem batente grosso.
     */
    static final class CinemaScreenFrameDrawable extends Drawable {
        private final float dp1;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        CinemaScreenFrameDrawable(Context ctx) {
            this.dp1 = Glass.dp(ctx, 1);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            paint.setStyle(Paint.Style.FILL);
            float sh = dp1 * 28;
            paint.setShader(new LinearGradient(0, b.bottom, 0, b.bottom - sh,
                    0x66000000, 0x00000000, Shader.TileMode.CLAMP));
            canvas.drawRect(b.left, b.bottom - sh, b.right, b.bottom, paint);
            paint.setShader(null);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp1 * 1.6f);
            paint.setColor(CINEMA_RED_DARK);
            canvas.drawRect(b.left + dp1, b.top + dp1,
                    b.right - dp1, b.bottom - dp1, paint);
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

    /**
     * Cartaz de streaming minimalista: preto, borda vermelha escura fina;
     * no foco, borda vermelha viva com brilho suave em camadas. Nao
     * instalado: veu preto por cima.
     */
    static final class CinemaPosterDrawable extends Drawable {
        private final boolean focused;
        private final boolean installed;
        private final int brand;
        private final float dp1;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private Shader fillShader;

        CinemaPosterDrawable(Context ctx, boolean focused, boolean installed,
                             int brandRgb) {
            this.focused = focused;
            this.installed = installed;
            this.brand = brandRgb;
            this.dp1 = Glass.dp(ctx, 1);
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            super.onBoundsChange(bounds);
            // Wash da marca bem escurecido no topo, caindo para o preto.
            int wash = darkenTo(brand, focused ? 0.20f : 0.13f);
            fillShader = new LinearGradient(bounds.left, bounds.top,
                    bounds.right, bounds.bottom,
                    wash, 0xFF050202, Shader.TileMode.CLAMP);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float radius = dp1 * 24;
            float inset = focused ? dp1 * 4 : dp1 * 2;
            rect.set(b.left + inset, b.top + inset,
                    b.right - inset, b.bottom - inset);

            if (focused && installed) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setShader(null);
                for (int i = 3; i >= 1; i--) {
                    paint.setStrokeWidth(dp1 * (2 + i * 4));
                    paint.setColor(withAlpha(CINEMA_RED_BRIGHT, 14 + (3 - i) * 16));
                    canvas.drawRoundRect(rect, radius, radius, paint);
                }
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setShader(fillShader);
            paint.setColor(Color.WHITE);
            canvas.drawRoundRect(rect, radius, radius, paint);
            paint.setShader(null);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp1 * (focused ? 2.2f : 1.2f));
            paint.setColor(!installed ? withAlpha(CINEMA_RED_DEEP, 200)
                    : focused ? CINEMA_RED_BRIGHT
                    : withAlpha(0xFF8A7A72, 110));
            canvas.drawRoundRect(rect, radius, radius, paint);
            // Filete interno fino (borda dupla discreta da previa).
            RectF innerRect = new RectF(rect.left + dp1 * 5, rect.top + dp1 * 5,
                    rect.right - dp1 * 5, rect.bottom - dp1 * 5);
            paint.setStrokeWidth(dp1 * 0.8f);
            paint.setColor(withAlpha(focused ? CINEMA_RED : 0xFF8A7A72,
                    focused ? 70 : 36));
            canvas.drawRoundRect(innerRect, radius - dp1 * 5,
                    radius - dp1 * 5, paint);

            if (!installed) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0x8C000000);
                canvas.drawRoundRect(rect, radius, radius, paint);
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
