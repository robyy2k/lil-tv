package com.lilgoat.tvlauncher;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.util.TypedValue;

import java.util.HashMap;
import java.util.Map;

/**
 * Material Liquid Glass estilo Apple TV, portado da receita do SkinManager
 * Killua do launcher antigo (4.6.16): GradientDrawables empilhados num
 * LayerDrawable, zero blur (API 30 nao tem RenderEffect).
 *
 * v1.0.7 — vidro FUME, premium e contido (antes era "gelatina colorida"):
 * a base branca leitosa virou um cinza-azulado quase preto, o tinte da
 * marca e dessaturado e entra so como um sussurro de cor, o brilho
 * especular nao cobre mais o painel inteiro (some nos primeiros 33% da
 * faixa do topo) e o anel de luz e uma camada separada, com stroke fino,
 * para seguir o contorno do card sem cortar o painel no meio.
 *
 * Camadas, de baixo para cima:
 *  1. Base fumê escura, gradiente TL -&gt; BR (quase preto);
 *  2. Tinte da marca dessaturado e escuro (AppColors.mutedTint), alfa baixo;
 *  3. Luz de topo: gradiente branco -&gt; transparente que some rapido,
 *     confinado a faixa do topo pelo inset inferior (sem stroke);
 *  4. Anel de luz: so stroke fino (1dp repouso / 2dp foco), contorno inteiro.
 *
 * (A camada de sheen da v1.0.6 foi removida na otimizacao de 60fps: ela
 * era mais um gradiente branco por card e a luz de topo ja cumpre esse
 * papel — menos draw commands por frame, mesmo visual.)
 * O prototipo de cada (raio, variante/cor, foco) e construido uma vez e
 * guardado em CACHE; cada uso devolve uma copia barata via
 * ConstantState.newDrawable(), porque um mesmo Drawable nao pode ser
 * background de varias Views ao mesmo tempo (os bounds sao por instancia).
 * Nunca recriar gradientes no onFocus: so trocar o background ja cacheado.
 */
public final class Glass {

    public static final int FRIO = 0;
    public static final int LAVANDA = 1;
    public static final int NEUTRO = 2;
    public static final int VIOLETA = 3;

    private static final Map<String, LayerDrawable> CACHE = new HashMap<>();

    /** RGB do tinte por variante: tons escuros e dessaturados (temperatura de cor, nao tinta). */
    private static final int[][] TINT_RGB = {
            {0x16222E, 0x1E2C3A}, // FRIO: azul-petroleo escuro
            {0x241F33, 0x2E2638}, // LAVANDA: ameixa escuro
            {0x1C1C22, 0x232329}, // NEUTRO: grafite
            {0x221C33, 0x2A2140}, // VIOLETA: violeta escuro
    };

    private Glass() {
    }

    public static int dp(Context ctx, float dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics()));
    }

    /** Vidro em repouso, raio em dp. Devolve uma copia nova do prototipo cacheado. */
    public static LayerDrawable liquidGlass(Context ctx, float radiusDp, int variant) {
        return copy(prototype(ctx, radiusDp, variant, false));
    }

    /** Vidro focado: um pouco mais opaco, anel branco fino de 2dp. */
    public static LayerDrawable liquidGlassFocused(Context ctx, float radiusDp, int variant) {
        return copy(prototype(ctx, radiusDp, variant, true));
    }

    /**
     * Vidro tingido com a cor da marca do app (cards): o tinte e a cor
     * dominante do icone, escurecida, para o vidro continuar escuro e
     * legivel. Cache por (raio, cor, foco).
     */
    public static LayerDrawable liquidGlassTinted(Context ctx, float radiusDp, int tintRgb) {
        return copy(prototypeTinted(ctx, radiusDp, tintRgb, false));
    }

    /**
     * Vidro tingido focado: um pouco mais opaco, com anel branco fino de 2dp.
     * A cor NAO aumenta no foco: so a opacidade e o anel mudam.
     */
    public static LayerDrawable liquidGlassTintedFocused(Context ctx, float radiusDp, int tintRgb) {
        return copy(prototypeTinted(ctx, radiusDp, tintRgb, true));
    }

    /**
     * Wash do hero: vidro escuro quase neutro, com so um toque da cor da
     * marca. O icone grande ja carrega a cor; o painel nao vira bloco de cor.
     */
    public static LayerDrawable liquidGlassHero(Context ctx, float radiusDp, int tintRgb) {
        return copy(prototypeHero(ctx, radiusDp, tintRgb));
    }

    private static LayerDrawable copy(LayerDrawable proto) {
        Drawable.ConstantState cs = proto.getConstantState();
        if (cs == null) return proto;
        Drawable d = cs.newDrawable();
        return d instanceof LayerDrawable ? (LayerDrawable) d : proto;
    }

    private static LayerDrawable prototype(Context ctx, float radiusDp, int variant, boolean focused) {
        int v = ((variant % TINT_RGB.length) + TINT_RGB.length) % TINT_RGB.length;
        String key = radiusDp + "|" + v + "|" + (focused ? "F" : "N");
        LayerDrawable cached = CACHE.get(key);
        if (cached != null) return cached;
        int[] rgb = TINT_RGB[v];
        // Vidro generico (dock, top bar, tile "+"): tinte quase neutro,
        // alfa baixo; no foco so um pouco mais opaco + anel fino.
        LayerDrawable built = buildWithTint(ctx, radiusDp, rgb[0], rgb[1],
                focused ? 0x48 : 0x30, focused ? 0x54 : 0x3A, focused, 32);
        CACHE.put(key, built);
        return built;
    }

    private static LayerDrawable prototypeTinted(Context ctx, float radiusDp, int tintRgb, boolean focused) {
        String key = "T" + radiusDp + "|" + tintRgb + "|" + (focused ? "F" : "N");
        LayerDrawable cached = CACHE.get(key);
        if (cached != null) return cached;
        // Sussurro da cor da marca: dessaturada e escura, alfa baixo.
        // No foco a cor NAO aumenta: so a opacidade e o anel mudam.
        int dark = AppColors.mutedTint(tintRgb);
        int dark2 = AppColors.darken(dark, 0.8f);
        LayerDrawable built = buildWithTint(ctx, radiusDp, dark, dark2,
                focused ? 0x40 : 0x2C, focused ? 0x48 : 0x34, focused, 48);
        CACHE.put(key, built);
        return built;
    }

    private static LayerDrawable prototypeHero(Context ctx, float radiusDp, int tintRgb) {
        String key = "H" + radiusDp + "|" + tintRgb;
        LayerDrawable cached = CACHE.get(key);
        if (cached != null) return cached;
        // Hero: vidro escuro quase neutro, com so um toque da cor da marca.
        // O icone grande ja carrega a cor; o painel nao pode virar bloco de cor.
        int dark = AppColors.mutedTint(tintRgb);
        int dark2 = AppColors.darken(dark, 0.85f);
        LayerDrawable built = buildWithTint(ctx, radiusDp, dark, dark2,
                0x2A, 0x32, false, 120);
        CACHE.put(key, built);
        return built;
    }

    /**
     * As camadas do Liquid Glass fumê. O tinte (camada 2) e o unico que muda
     * entre as variantes: temperatura fria/lavanda/neutro/violeta, ou o
     * sussurro dessaturado da cor da marca (cards e hero).
     *
     * @param specularBottomDp inset inferior da luz de topo: confina o
     *                         brilho a faixa do topo (o resto do painel
     *                         fica limpo, sem faixa cortando o meio).
     */
    private static LayerDrawable buildWithTint(Context ctx, float radiusDp,
                                               int tint1, int tint2,
                                               int tintA1, int tintA2,
                                               boolean focused,
                                               int specularBottomDp) {
        float radius = dp(ctx, radiusDp);

        // 1. Base fumê escura, gradiente sutil TL->BR (quase preto, nao branco).
        int baseA1 = focused ? 0x40 : 0x30;
        int baseA2 = focused ? 0x36 : 0x26;
        GradientDrawable base = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{
                        (baseA1 << 24) | 0x1B1E26,
                        (baseA2 << 24) | 0x0C0E13});
        base.setCornerRadius(radius);

        // 2. Tinte translucido TL->BR (o "corpo" do vidro): cor dessaturada, alfa baixo.
        GradientDrawable tint = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{
                        (tintA1 << 24) | tint1,
                        (tintA2 << 24) | tint2});
        tint.setCornerRadius(radius);

        // 3. Luz de topo: filete fino, some rapido (4 paradas: transparente
        //    a partir de 1/3 da faixa) e confinado ao topo pelo inset
        //    inferior. Sem stroke aqui: o anel e a camada 4, de contorno inteiro.
        int specAlpha = focused ? 0x3C : 0x22;
        GradientDrawable specular = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{(specAlpha << 24) | 0xFFFFFF,
                        0x00FFFFFF, 0x00FFFFFF, 0x00FFFFFF});
        specular.setCornerRadius(radius);

        // 4. Anel de luz: so stroke fino, contorno inteiro do painel.
        //    Em repouso quase some (0x40); no foco, filete branco de 2dp.
        GradientDrawable ring = new GradientDrawable();
        ring.setColor(0x00000000);
        ring.setCornerRadius(radius);
        ring.setStroke(dp(ctx, focused ? 2 : 1),
                focused ? 0xD9FFFFFF : 0x40FFFFFF);

        LayerDrawable layers = new LayerDrawable(
                new Drawable[]{base, tint, specular, ring});
        layers.setLayerInset(2, 0, 0, 0, dp(ctx, specularBottomDp));
        return layers;
    }

    /** Degrade escuro transparente -> preto 60%, para a base do hero (legibilidade). */
    public static GradientDrawable heroScrim() {
        return new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x00000000, 0x99000000});
    }

    /** Sombra suave atras do rotulo do card (bem mais leve que o scrim do hero). */
    public static GradientDrawable labelScrim() {
        return new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x00000000, 0x66000000});
    }

    /** Fundo de emergencia quando nao ha foto: azul-noite -> roxo. */
    public static GradientDrawable darkBackground() {
        return new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF101736, 0xFF2A1745, 0xFF0B1030});
    }
}
