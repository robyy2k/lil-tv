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
    public static final int ARCADE = 3;
    public static final int LOFI = 4;

    public static final String[] NAMES = {"Liquid Glass", "Letreiro Neon",
            "Cinema", "Arcade", "Lo-fi"};
    public static final String[] DESCRIPTIONS = {
            "Vidro fumê estilo Apple TV",
            "Cinema de rua retrô com neon",
            "Pôsteres preto/vermelho dos streamings",
            "Retrô 80/90, apps como cartuchos",
            "Tons quentes, relógio grande e chuva",
    };

    // Paleta do Arcade: preto + magenta/ciano/amarelo neon.
    public static final int ARCADE_BG = 0xFF050208;
    public static final int ARCADE_MAGENTA = 0xFFFF2E9E;
    public static final int ARCADE_CYAN = 0xFF00E5FF;
    public static final int ARCADE_YELLOW = 0xFFFFE74C;
    public static final int ARCADE_TEXT = 0xFFF4F1FF;
    public static final int ARCADE_MUTED = 0xB3CFC6FF;

    // Paleta do Lo-fi: creme/terracota/marrom escuro quente.
    public static final int LOFI_BG = 0xFF241610;
    public static final int LOFI_CREAM = 0xFFF3E2C7;
    public static final int LOFI_TERRA = 0xFFE07856;
    public static final int LOFI_BROWN = 0xFF3A241A;
    public static final int LOFI_TEXT = 0xFFF7E8D0;
    public static final int LOFI_MUTED = 0xB3E3C9A8;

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
        current = (skin >= GLASS && skin <= LOFI) ? skin : GLASS;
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

    public static boolean isArcade() {
        return current == ARCADE;
    }

    public static boolean isLofi() {
        return current == LOFI;
    }

    /**
     * Skins com tipografia enfática (caixa alta/tracking/marcadores):
     * letreiro, cinema e arcade. O Lo-fi fica calmo, como o vidro.
     */
    public static boolean isStyled() {
        return current == NEON || current == CINEMA || current == ARCADE;
    }

    public static String name() {
        return NAMES[current];
    }

    // ---------------------------------------------------------- cores/tipos

    public static int accent() {
        if (isCinema()) return CINEMA_RED_BRIGHT;
        if (isArcade()) return ARCADE_MAGENTA;
        if (isLofi()) return LOFI_TERRA;
        return isNeon() ? NEON_AMBER : 0xFF7DD3FC;
    }

    public static int accent2() {
        if (isCinema()) return CINEMA_RED_DARK;
        if (isArcade()) return ARCADE_CYAN;
        if (isLofi()) return LOFI_CREAM;
        return isNeon() ? NEON_MAGENTA : 0xFFA78BFA;
    }

    public static int textPrimary() {
        if (isCinema()) return CINEMA_TEXT;
        if (isArcade()) return ARCADE_TEXT;
        if (isLofi()) return LOFI_TEXT;
        return isNeon() ? NEON_TEXT : Color.WHITE;
    }

    public static int textSecondary() {
        if (isCinema()) return CINEMA_MUTED;
        if (isArcade()) return ARCADE_MUTED;
        if (isLofi()) return LOFI_MUTED;
        return isNeon() ? NEON_MUTED : 0xB3FFFFFF;
    }

    public static int overlayScrim() {
        if (isCinema()) return 0xE6050000;
        if (isArcade()) return 0xE6050208;
        if (isLofi()) return 0xE6241610;
        return isNeon() ? 0xE6070510 : 0xE6050710;
    }

    public static int screenScrim() {
        if (isCinema()) return 0xE6050000;
        if (isArcade()) return 0xE6050208;
        if (isLofi()) return 0xE6241610;
        return isNeon() ? 0xD9070510 : 0x73050710;
    }

    /** Raio dos cards: vidro/Cinema bem redondos, letreiro quase reto. */
    public static float cardRadiusDp() {
        if (isArcade()) return 6f;
        if (isLofi()) return 24f;
        return isNeon() ? 8f : isCinema() ? 18f : 20f;
    }

    public static Typeface titleTypeface() {
        if (isArcade()) {
            return Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
        }
        if (isLofi()) {
            return Typeface.create("serif", Typeface.BOLD);
        }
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
        if (isArcade()) {
            return Typeface.create(Typeface.MONOSPACE,
                    bold ? Typeface.BOLD : Typeface.NORMAL);
        }
        if (isLofi()) {
            return Typeface.create("sans-serif-light",
                    bold ? Typeface.BOLD : Typeface.NORMAL);
        }
        if (isNeon()) {
            return Typeface.create("sans-serif-condensed",
                    bold ? Typeface.BOLD : Typeface.NORMAL);
        }
        return Typeface.create(Typeface.SANS_SERIF,
                bold ? Typeface.BOLD : Typeface.NORMAL);
    }

    public static Typeface monoTypeface(boolean bold) {
        if (isArcade() || isNeon()) {
            return Typeface.create(Typeface.MONOSPACE,
                    bold ? Typeface.BOLD : Typeface.NORMAL);
        }
        return bodyTypeface(bold);
    }

    /** Caixa alta no letreiro e no arcade; Cinema/Lo-fi, caixa normal. */
    public static String display(String s) {
        return (isNeon() || isArcade()) && s != null
                ? s.toUpperCase(java.util.Locale.ROOT) : s;
    }

    // ------------------------------------------------------------- paineis

    /** Painel generico (menu, overlay, item): vidro, neon ou cinema. */
    public static Drawable panel(Context ctx, float radiusDp, boolean focused) {
        if (isArcade()) {
            return new ArcadePanelDrawable(ctx, radiusDp, ARCADE_CYAN,
                    focused, false);
        }
        if (isLofi()) {
            return new LofiPanelDrawable(ctx, Math.max(radiusDp, 16f), focused);
        }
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
        if (isArcade()) {
            return new ArcadePanelDrawable(ctx, radiusDp, ARCADE_MAGENTA,
                    false, false);
        }
        if (isLofi()) return new LofiPanelDrawable(ctx, 24f, false);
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
        if (isArcade()) {
            // Cartucho: label colorido da marca no topo, borda neon.
            return new ArcadePanelDrawable(ctx, cardRadiusDp(),
                    brighten(brandRgb), focused, true);
        }
        if (isLofi()) {
            return new LofiPanelDrawable(ctx, cardRadiusDp(), focused);
        }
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
        if (isArcade()) {
            return new ArcadePanelDrawable(ctx, 6, ARCADE_YELLOW, false, false);
        }
        if (isLofi()) return new LofiPanelDrawable(ctx, 18f, false);
        if (isCinema()) return new CinemaPanelDrawable(ctx, 6, false, false);
        if (!isNeon()) return Glass.liquidGlass(ctx, 18, Glass.NEUTRO);
        return new NeonPanelDrawable(ctx, 6, NEON_AMBER, false, false);
    }

    /** Fundo de emergencia sem foto, na paleta da skin. */
    public static GradientDrawable fallbackBackground() {
        if (isArcade()) {
            return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xFF12042A, 0xFF050208, 0xFF000000});
        }
        if (isLofi()) {
            return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0xFF3A241A, 0xFF241610, 0xFF170D08});
        }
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

    /** Scanlines sutis (letreiro/arcade); null nas outras skins. */
    public static Drawable scanlines() {
        return (isNeon() || isArcade()) ? new ScanlinesDrawable() : null;
    }

    /** Fundo do Arcade: grade neon em perspectiva + estrelas. */
    public static Drawable arcadeBackdrop(Context ctx) {
        return new ArcadeBackdropDrawable(ctx);
    }

    /** Fundo do Lo-fi: gradiente quente + chuva estatica + grao. */
    public static Drawable lofiBackdrop(Context ctx) {
        return new LofiBackdropDrawable(ctx);
    }

    /** Fundo do protetor de tela: preto + grao de filme sutil. */
    public static Drawable screensaverBackdrop(Context ctx) {
        return new CinemaBackdropDrawable(ctx);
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


    // ------------------------------------------- drawables Arcade/Lo-fi

    /**
     * Painel/cartucho do Arcade: preto, borda neon (magenta/ciano ou cor
     * da marca), brilho em camadas no foco e, nos cards, "label" colorido
     * no topo + sulcos de cartucho na base.
     */
    static final class ArcadePanelDrawable extends Drawable {
        private final float radiusPx;
        private final int neon;
        private final boolean focused;
        private final boolean cartridge;
        private final float dp1;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        ArcadePanelDrawable(Context ctx, float radiusDp, int neonColor,
                            boolean focused, boolean cartridge) {
            this.radiusPx = Glass.dp(ctx, radiusDp);
            this.neon = neonColor;
            this.focused = focused;
            this.cartridge = cartridge;
            this.dp1 = Glass.dp(ctx, 1);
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
                    paint.setColor(withAlpha(neon, 30 + (3 - i) * 26));
                    canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
                }
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                    focused ? 0xF21A0B33 : 0xE60D061E,
                    focused ? 0xF2080316 : 0xE6050208,
                    Shader.TileMode.CLAMP));
            paint.setColor(Color.WHITE);
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
            paint.setShader(null);
            if (cartridge) {
                // Label do cartucho: faixa da marca no topo.
                float labelH = Math.max(dp1 * 10, rect.height() * 0.16f);
                canvas.save();
                Path clip = new Path();
                clip.addRoundRect(rect, radiusPx, radiusPx, Path.Direction.CW);
                canvas.clipPath(clip);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(withAlpha(neon, focused ? 235 : 180));
                canvas.drawRect(rect.left, rect.top, rect.right,
                        rect.top + labelH, paint);
                paint.setColor(0x55000000);
                canvas.drawRect(rect.left, rect.top + labelH - dp1 * 2,
                        rect.right, rect.top + labelH, paint);
                // Sulcos na base do cartucho.
                paint.setColor(withAlpha(ARCADE_CYAN, focused ? 130 : 70));
                for (int i = 0; i < 3; i++) {
                    float y = rect.bottom - dp1 * (5 + i * 4);
                    canvas.drawRect(rect.left + dp1 * 10, y,
                            rect.right - dp1 * 10, y + dp1 * 1.6f, paint);
                }
                canvas.restore();
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp1 * (focused ? 3f : 1.8f));
            paint.setColor(withAlpha(neon, focused ? 255 : 205));
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
            RectF inner = new RectF(rect.left + dp1 * 4, rect.top + dp1 * 4,
                    rect.right - dp1 * 4, rect.bottom - dp1 * 4);
            paint.setStrokeWidth(dp1);
            paint.setColor(withAlpha(focused ? ARCADE_YELLOW : ARCADE_CYAN,
                    focused ? 170 : 80));
            canvas.drawRoundRect(inner, Math.max(0, radiusPx - dp1 * 4),
                    Math.max(0, radiusPx - dp1 * 4), paint);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) {
            paint.setColorFilter(cf);
        }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Fundo Arcade: ceu preto estrelado + grade neon em perspectiva. */
    static final class ArcadeBackdropDrawable extends Drawable {
        private final float dp1;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] stars = new float[220 * 2];

        ArcadeBackdropDrawable(Context ctx) {
            this.dp1 = Glass.dp(ctx, 1);
            java.util.Random r = new java.util.Random(1986);
            for (int i = 0; i < stars.length; i++) stars[i] = r.nextFloat();
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, b.top, 0, b.bottom,
                    new int[]{0xFF160736, 0xFF070214, 0xFF050208},
                    new float[]{0f, 0.58f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(b, paint);
            paint.setShader(null);
            // Estrelas fixas (seed), custo zero por frame.
            for (int i = 0; i < stars.length; i += 2) {
                float y = b.top + stars[i + 1] * b.height() * 0.58f;
                paint.setColor(withAlpha(i % 6 == 0 ? ARCADE_CYAN
                        : i % 10 == 0 ? ARCADE_MAGENTA : 0xFFFFFFFF,
                        90 + (i % 5) * 28));
                float r = dp1 * (0.8f + (i % 3) * 0.5f);
                canvas.drawCircle(b.left + stars[i] * b.width(), y, r, paint);
            }
            float horizon = b.top + b.height() * 0.60f;
            // Sol retro listrado atras do horizonte.
            float sunR = b.height() * 0.20f;
            float sunCx = b.centerX();
            float sunCy = horizon - sunR * 0.18f;
            canvas.save();
            Path sunClip = new Path();
            sunClip.addCircle(sunCx, sunCy, sunR, Path.Direction.CW);
            canvas.clipPath(sunClip);
            paint.setShader(new LinearGradient(0, sunCy - sunR, 0,
                    sunCy + sunR, new int[]{ARCADE_YELLOW, 0xFFFF7A3D,
                    ARCADE_MAGENTA}, null, Shader.TileMode.CLAMP));
            paint.setColor(Color.WHITE);
            canvas.drawCircle(sunCx, sunCy, sunR, paint);
            paint.setShader(null);
            paint.setColor(0xFF070214);
            for (int i = 0; i < 5; i++) {
                float y = sunCy + sunR * (0.05f + i * 0.19f);
                canvas.drawRect(sunCx - sunR, y, sunCx + sunR,
                        y + dp1 * (2 + i * 2), paint);
            }
            canvas.restore();
            // Grade em perspectiva: verticais convergindo + horizontais
            // espacadas geometricamente ate a base.
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, dp1 * 1.2f));
            paint.setColor(withAlpha(ARCADE_MAGENTA, 150));
            canvas.drawLine(b.left, horizon, b.right, horizon, paint);
            paint.setColor(withAlpha(ARCADE_CYAN, 105));
            int cols = 17;
            for (int i = 0; i < cols; i++) {
                float fx = i / (float) (cols - 1);
                float topX = b.left + b.width() * (0.5f + (fx - 0.5f) * 0.22f);
                float botX = b.left + b.width() * (0.5f + (fx - 0.5f) * 2.1f);
                canvas.drawLine(topX, horizon, botX, b.bottom, paint);
            }
            paint.setColor(withAlpha(ARCADE_MAGENTA, 115));
            for (int i = 1; i <= 9; i++) {
                float f = i / 9f;
                float y = horizon + (b.bottom - horizon) * f * f;
                canvas.drawLine(b.left, y, b.right, y, paint);
            }
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) {
            paint.setColorFilter(cf);
        }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    /**
     * Painel do Lo-fi: marrom quente em gradiente, borda creme fina e, no
     * foco, borda terracota com brilho suave. Cantos bem arredondados.
     */
    static final class LofiPanelDrawable extends Drawable {
        private final float radiusPx;
        private final boolean focused;
        private final float dp1;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        LofiPanelDrawable(Context ctx, float radiusDp, boolean focused) {
            this.radiusPx = Glass.dp(ctx, radiusDp);
            this.focused = focused;
            this.dp1 = Glass.dp(ctx, 1);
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
                    paint.setColor(withAlpha(LOFI_TERRA, 20 + (3 - i) * 18));
                    canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
                }
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                    focused ? 0xF24A2C1E : 0xE63A241A,
                    focused ? 0xF22B1810 : 0xE6241610,
                    Shader.TileMode.CLAMP));
            paint.setColor(Color.WHITE);
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
            paint.setShader(null);
            // Luz quente de janela no topo do card.
            paint.setShader(new LinearGradient(0, rect.top, 0,
                    rect.top + rect.height() * 0.4f,
                    0x26F3E2C7, 0x00F3E2C7, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp1 * (focused ? 2.6f : 1.2f));
            paint.setColor(focused ? LOFI_TERRA
                    : withAlpha(LOFI_CREAM, 105));
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) {
            paint.setColorFilter(cf);
        }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /**
     * Fundo Lo-fi: quarto quente ao entardecer — gradiente marrom, janela
     * de luz suave a esquerda, chuva estatica em riscos finos e grao.
     * Estatico de proposito (performance no H713).
     */
    static final class LofiBackdropDrawable extends Drawable {
        private final float dp1;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] rain = new float[260 * 3];
        private final float[] grain = new float[900 * 2];

        LofiBackdropDrawable(Context ctx) {
            this.dp1 = Glass.dp(ctx, 1);
            java.util.Random r = new java.util.Random(7);
            for (int i = 0; i < rain.length; i++) rain[i] = r.nextFloat();
            for (int i = 0; i < grain.length; i++) grain[i] = r.nextFloat();
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(new LinearGradient(b.left, b.top, b.right,
                    b.bottom, new int[]{0xFF402A1C, 0xFF2B1A11, 0xFF170D08},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(b, paint);
            paint.setShader(null);
            // Brilho quente de luminaria/janela a esquerda.
            paint.setShader(new android.graphics.RadialGradient(
                    b.left + b.width() * 0.20f, b.top + b.height() * 0.34f,
                    b.width() * 0.42f,
                    new int[]{0x40E07856, 0x1AF3E2C7, 0x00000000},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(b, paint);
            paint.setShader(null);
            // Chuva: riscos diagonais finos e translucidos (fixos).
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f, dp1 * 0.9f));
            for (int i = 0; i < rain.length; i += 3) {
                float x = b.left + rain[i] * b.width();
                float y = b.top + rain[i + 1] * b.height();
                float len = dp1 * (10 + rain[i + 2] * 22);
                paint.setColor(withAlpha(LOFI_CREAM,
                        16 + (int) (rain[i + 2] * 30)));
                canvas.drawLine(x, y, x - len * 0.22f, y + len, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x10F3E2C7);
            for (int i = 0; i < grain.length; i += 2) {
                canvas.drawRect(b.left + grain[i] * b.width(),
                        b.top + grain[i + 1] * b.height(),
                        b.left + grain[i] * b.width() + 1.5f,
                        b.top + grain[i + 1] * b.height() + 1.5f, paint);
            }
            // Vinheta quente nas bordas.
            paint.setShader(new android.graphics.RadialGradient(
                    b.centerX(), b.centerY(), b.width() * 0.72f,
                    new int[]{0x00000000, 0x00000000, 0x66000000},
                    new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(b, paint);
            paint.setShader(null);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) {
            paint.setColorFilter(cf);
        }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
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
