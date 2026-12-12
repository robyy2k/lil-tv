package com.lilgoat.tvlauncher;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Tela inicial estilo Apple TV com Liquid Glass.
 *
 * Layout v1.0.10 (tudo programatico, sem XML): fundo cinematografico em
 * tela cheia (Showcase rotativo de filmes, crossfade a cada 18 s), com o
 * minimo de cromo por cima — titulo do destaque + resumo discreto em cima
 * a esquerda, data/relogio/status em pill de vidro a direita, e as
 * fileiras (Favoritos e Apps) + dock de vidro na parte inferior. O hero
 * de vidro da v1.0.7 foi removido: a imagem e a estrela, como na tela do
 * Apple TV. Sem o Showcase (sem imagens), cai para a foto do Porsche.
 *
 * v1.0.10 — corte do card focado (em cima E embaixo): o card focado
 * cresce 1.12x e o anel de foco sumia nas bordas de cima/embaixo. A causa,
 * provada por analise de pixels nos screenshots da v1.0.9 e por logcat:
 * NESTE APARELHO (HY320, Android 11, Allwinner H713) a escala de View
 * NAO e aplicada na renderizacao vertical — o dump dizia 320x180 e o
 * logcat confirmava scale=1.12,1.12, mas nos pixels o vidro e o icone
 * ficavam em 320x160 (scaleX sim, scaleY nao). Nem a camada de hardware
 * nem o ViewPropertyAnimator eram a causa (testados e descartados). Por
 * isso a v1.0.10 NAO usa mais escala no foco: o foco e indicado pelo
 * anel branco + vidro mais opaco + elevacao, sem crescimento — assim o
 * card aparece inteiro, com o anel visivel nos 4 lados, sem nada cortado.
 * A fileira ganhou folga vertical (padding 14dp, scroll cardH + 28dp)
 * para o anel e a sombra terem margem, a top bar ganhou margem superior
 * maior (area segura) e o conteudo ganhou margem inferior, para o dock
 * nao encostar na borda da tela.
 *
 * Navegacao por D-pad com fiacao explicita (setNextFocusUpId/DownId por
 * indice de coluna); esquerda/direita dentro da fileira e nativa.
 * Sem controle pelo celular, sem updater, sem WebView.
 */
public class MainActivity extends Activity {

    private static final String PREFS = "lil_tv";
    private static final String KEY_FAVS = "favs";
    private static final String WALLPAPER = "/sdcard/Download/porsche-wallhaven.png";
    private static final int REQ_STORAGE = 1;
    private static final long TICK_MS = 3_000;
    private static final long NET_INTERVAL_MS = 60_000;

    // Showcase cinematografico (v1.0.8): backdrops 1920x1080 em
    // /sdcard/LilTV/showcase/, rotacao com crossfade a cada 18 s.
    private static final String SHOWCASE_DIR = "/sdcard/LilTV/showcase/";
    private static final long SHOWCASE_INTERVAL_MS = 18_000;
    private static final long SHOWCASE_FADE_MS = 900;

    /**
     * Curadoria do Showcase: {titulo em caixa alta, arquivo, resumo de 1 linha}.
     * Imagens: backdrops oficiais via CDN do TMDB (image.tmdb.org/t/p/original/),
     * baixados e reduzidos para 1920x1080 exatos. Resumos de 1 frase, sem spoiler.
     * Avatar e John Wick 4 ficaram de fora: o caminho do backdrop deles nao
     * foi confirmado em nenhuma fonte verificada.
     */
    private static final String[][] SHOWCASE = {
            {"FOUNDATION", "showcase_01-foundation.jpg",
                    "Exilados tentam salvar a humanidade enquanto o Império Galáctico cai."},
            {"DUNA", "showcase_02-duna.jpg",
                    "Paul Atreides precisa sobreviver no planeta mais perigoso do universo."},
            {"INTERESTELAR", "showcase_03-interestelar.jpg",
                    "Exploradores cruzam um buraco de minhoca em busca de um novo lar para a humanidade."},
            {"BLADE RUNNER 2049", "showcase_04-blade-runner-2049.jpg",
                    "O oficial K desenterra um segredo capaz de mergulhar a sociedade no caos."},
            {"OPPENHEIMER", "showcase_05-oppenheimer.jpg",
                    "A história do físico por trás da bomba atômica."},
            {"A ORIGEM", "showcase_06-a-origem.jpg",
                    "Um ladrão que rouba segredos dos sonhos recebe uma missão impossível."},
            {"TOP GUN: MAVERICK", "showcase_07-top-gun-maverick.jpg",
                    "Maverick treina uma nova geração de pilotos para uma missão quase impossível."},
            {"BATMAN", "showcase_08-batman.jpg",
                    "Em seu segundo ano, Batman enfrenta o Charada nas ruas de Gotham."},
    };

    /** Favoritos iniciais (so entram os que estiverem instalados). */
    private static final String[] DEFAULT_FAVS = {
            "org.smarttube.stable",
            "com.crunchyroll.crunchyroid",
            "com.globo.globotv",
            "com.world.youcinetv",
            "com.nuvio.app",
            "com.spotify.tv.android",
            "com.netflix.mediaclient",
            "com.google.android.youtube.tv",
    };

    // Cor da marca: extraida do icone do app (AppColors), nunca do banner.
    // (A paleta fixa de reserva vive em AppColors.FALLBACK.)

    // Medidas em px, derivadas da tela real (o projetor e 1920x1080).
    private int screenW;
    private int screenH;
    private int sideMargin;
    private int cardW;
    private int cardH;
    private int gap;

    private FrameLayout root;
    private ImageView bgView;
    private TextView dateView;
    private ImageView wifiIcon;
    private ImageView btIcon;
    // Showcase cinematografico (v1.0.8): dois ImageViews em tela cheia que
    // fazem crossfade; o titulo/resumo do destaque fica na top bar.
    private ImageView showcaseA;
    private ImageView showcaseB;
    private Bitmap showcaseBmpA;
    private Bitmap showcaseBmpB;
    private boolean showcaseFrontIsA = true;
    private TextView showcaseTitle;
    private TextView showcaseSummary;
    private final List<String> showcaseFiles = new ArrayList<>();
    private int showcaseIndex = -1;
    private boolean showcaseRunning = false;
    private TextView hwTemp;
    private TextView hwCpu;
    private TextView hwRam;
    private TextView hwEspaco;
    private TextView hwNet;

    private HorizontalScrollView favScroll;
    private HorizontalScrollView appsScroll;
    private LinearLayout favRow;
    private LinearLayout appsRow;
    private final List<View> favViews = new ArrayList<>();
    private final List<View> appsViews = new ArrayList<>();
    private final List<View> dockItems = new ArrayList<>();
    // Tutorial do Lil Controller (v1.0.11): overlay com QR de instalacao.
    // v1.0.12: virou menu de verdade — passos focaveis com rolagem e o
    // link escrito abaixo do QR (feedback do Roberth: cortava embaixo).
    private FrameLayout tutorialOverlay;
    private View tutorialCloseBtn;
    private View tutorialFirstStep;
    private ScrollView tutorialScroll;

    private List<AppEntry> allApps = new ArrayList<>();
    private final Hardware hw = new Hardware();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String netText = "—";
    private long lastNetTest = 0;
    private boolean netRunning = false;

    // Ultimo foco (p/ restaurar no onResume, depois do buildRows).
    // row: 0 = Favoritos, 1 = Apps, 2 = dock.
    private int lastFocusRow = 0;
    private int lastFocusIndex = 0;
    private String lastFocusPkg = null;
    // So registra o foco depois do primeiro restore: o auto-foco da janela
    // (primeiro focavel da arvore = dock) nao pode virar "ultimo foco".
    private boolean focusRestored = false;
    // buildRows recria as views e o auto-foco do sistema cai no dock: nao
    // registra nada enquanto estiver reconstruindo (ate o restore terminar).
    private boolean rebuilding = false;

    /** Um app instalavel da tela inicial. */
    private static final class AppEntry {
        final String pkg;
        final String label;
        final Drawable icon;
        final Drawable banner;

        AppEntry(String pkg, String label, Drawable icon, Drawable banner) {
            this.pkg = pkg;
            this.label = label;
            this.icon = icon;
            this.banner = banner;
        }
    }

    // ------------------------------------------------------------------ ciclo

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DisplayMetrics dm = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(dm);
        screenW = dm.widthPixels;
        screenH = dm.heightPixels;
        sideMargin = Math.round(screenW * 0.033f);
        gap = Math.round(screenW * 0.008f);
        cardW = (screenW - 2 * sideMargin - 5 * gap) / 6;
        cardH = cardW * 9 / 16;

        buildUi();
        loadWallpaper();
        buildRows();
        requestStoragePermission();
        handler.post(tickRunnable);
        initShowcase();
        // Foco inicial no primeiro card de Favoritos (ou no "+" se vazia).
        restoreFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildRows();
        handler.removeCallbacks(tickRunnable);
        handler.post(tickRunnable);
        startShowcase();
        // buildRows recria as views e o foco se perde: volta para onde estava.
        restoreFocus();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        // A janela ganha foco depois do onResume; se o restore postado la
        // falhou (view ainda sem janela), tenta de novo aqui.
        if (hasFocus) restoreFocus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tickRunnable);
        stopShowcase();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }

    @Override
    public void onBackPressed() {
        if (tutorialOverlay != null && tutorialOverlay.getVisibility() == View.VISIBLE) {
            hideControllerTutorial();
            return;
        }
        super.onBackPressed();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == REQ_STORAGE && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            loadWallpaper();
        }
    }

    // ------------------------------------------------------------- construcao

    private void buildUi() {
        root = new FrameLayout(this);
        root.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        bgView = new ImageView(this);
        bgView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bgView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(bgView);

        // Showcase em tela cheia (v1.0.8): dois ImageViews que fazem
        // crossfade; por baixo fica o bgView (foto do Porsche ou gradiente).
        showcaseA = new ImageView(this);
        showcaseA.setScaleType(ImageView.ScaleType.CENTER_CROP);
        showcaseA.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        showcaseA.setAlpha(0f);
        root.addView(showcaseA);
        showcaseB = new ImageView(this);
        showcaseB.setScaleType(ImageView.ScaleType.CENTER_CROP);
        showcaseB.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        showcaseB.setAlpha(0f);
        root.addView(showcaseB);

        // Scrims suaves para legibilidade, sem apagar a imagem: escurece
        // so o topo (titulo + relogio) e a base (fileiras + dock).
        View topScrim = new View(this);
        topScrim.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x8C000000, 0x00000000}));
        FrameLayout.LayoutParams topLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(screenH * 0.22f));
        topLp.gravity = Gravity.TOP;
        topScrim.setLayoutParams(topLp);
        root.addView(topScrim);
        View bottomScrim = new View(this);
        bottomScrim.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x00000000, 0xA6000000}));
        FrameLayout.LayoutParams botLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(screenH * 0.52f));
        botLp.gravity = Gravity.BOTTOM;
        bottomScrim.setLayoutParams(botLp);
        root.addView(bottomScrim);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        content.setPadding(sideMargin, Math.round(screenH * 0.028f),
                sideMargin, Glass.dp(this, 10));
        // v1.0.10: o anel de foco e a sombra nao podem ser cortados por
        // nenhum ancestral (clip) e precisam de folga ao redor do card.
        // (Antes da v1.0.10 o card crescia 1.12x no foco; o crescimento
        // foi removido porque neste aparelho a escala nao e aplicada na
        // vertical — a folga agora serve ao anel e a sombra.)
        // v1.0.10: margem superior maior (area segura p/ o titulo do
        // Showcase, o projetor pode ter um pequeno overscan) e margem
        // inferior para o dock nao encostar na borda da tela no foco.
        content.setClipChildren(false);
        content.setClipToPadding(false);
        root.setClipChildren(false);
        root.addView(content);

        content.addView(buildTopBar());
        // Espaco flexivel: a imagem domina o meio da tela; as fileiras e
        // o dock ficam na parte inferior, como na tela do Apple TV.
        View spacer = new View(this);
        LinearLayout.LayoutParams spacerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        spacer.setLayoutParams(spacerLp);
        spacer.setFocusable(false);
        content.addView(spacer);
        content.addView(buildHardwareStrip());
        content.addView(buildRowSection(getString(R.string.row_favorites), true));
        content.addView(buildRowSection(getString(R.string.row_apps), false));
        content.addView(buildDock());

        setContentView(root);
    }

    /**
     * Top bar sem foco: titulo do destaque + resumo discreto a esquerda;
     * data, relogio e status em pill de vidro a direita. Igual a tela do
     * Apple TV: o titulo do conteudo em destaque fica em cima, a esquerda.
     */
    private View buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bar.setLayoutParams(lp);
        bar.setFocusable(false);

        // Titulo do destaque em caixa alta com tracking, e o resumo de
        // 1 linha em texto pequeno e discreto logo abaixo.
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams titlesLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titles.setLayoutParams(titlesLp);
        titles.setFocusable(false);
        bar.addView(titles);

        showcaseTitle = new TextView(this);
        showcaseTitle.setTextSize(40);
        showcaseTitle.setTextColor(Color.WHITE);
        showcaseTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        showcaseTitle.setLetterSpacing(0.14f);
        showcaseTitle.setSingleLine(true);
        showcaseTitle.setEllipsize(TextUtils.TruncateAt.END);
        showcaseTitle.setFocusable(false);
        showcaseTitle.setShadowLayer(Glass.dp(this, 4), 0, Glass.dp(this, 2), 0x99000000);
        titles.addView(showcaseTitle);

        showcaseSummary = new TextView(this);
        showcaseSummary.setTextSize(15);
        showcaseSummary.setTextColor(0xB3FFFFFF);
        showcaseSummary.setSingleLine(true);
        showcaseSummary.setEllipsize(TextUtils.TruncateAt.END);
        showcaseSummary.setFocusable(false);
        showcaseSummary.setShadowLayer(Glass.dp(this, 3), 0, Glass.dp(this, 1), 0x99000000);
        titles.addView(showcaseSummary);

        // Pill de vidro com data, relogio e status (Liquid Glass na top bar).
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackground(Glass.liquidGlass(this, 18, Glass.NEUTRO));
        chip.setFocusable(false);
        chip.setPadding(Glass.dp(this, 16), Glass.dp(this, 4),
                Glass.dp(this, 16), Glass.dp(this, 4));
        bar.addView(chip);

        dateView = new TextView(this);
        dateView.setTextSize(16);
        dateView.setTextColor(0xCCFFFFFF);
        dateView.setFocusable(false);
        dateView.setPadding(0, 0, Glass.dp(this, 16), 0);
        chip.addView(dateView);

        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("HH:mm");
        clock.setFormat24Hour("HH:mm");
        clock.setTextSize(20);
        clock.setTextColor(Color.WHITE);
        clock.setTypeface(null, android.graphics.Typeface.BOLD);
        clock.setFocusable(false);
        clock.setPadding(0, 0, Glass.dp(this, 16), 0);
        chip.addView(clock);

        wifiIcon = new ImageView(this);
        wifiIcon.setImageResource(R.drawable.ic_wifi);
        wifiIcon.setColorFilter(Color.WHITE);
        wifiIcon.setFocusable(false);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
                Glass.dp(this, 26), Glass.dp(this, 26));
        iconLp.rightMargin = Glass.dp(this, 12);
        wifiIcon.setLayoutParams(iconLp);
        chip.addView(wifiIcon);

        btIcon = new ImageView(this);
        btIcon.setImageResource(R.drawable.ic_bluetooth);
        btIcon.setColorFilter(Color.WHITE);
        btIcon.setFocusable(false);
        btIcon.setLayoutParams(new LinearLayout.LayoutParams(
                Glass.dp(this, 26), Glass.dp(this, 26)));
        chip.addView(btIcon);

        return bar;
    }

    /** Faixa fina de indicadores de hardware acima das fileiras. */
    private View buildHardwareStrip() {
        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(screenH * 0.03f));
        strip.setLayoutParams(lp);
        strip.setFocusable(false);

        hwTemp = addHwLabel(strip, "Temp —");
        hwCpu = addHwLabel(strip, "CPU —");
        hwRam = addHwLabel(strip, "RAM —");
        hwEspaco = addHwLabel(strip, "Espaço —");
        hwNet = addHwLabel(strip, "Internet —");
        return strip;
    }

    private TextView addHwLabel(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(14);
        tv.setTextColor(0xCCFFFFFF);
        tv.setFocusable(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Glass.dp(this, 28);
        tv.setLayoutParams(lp);
        parent.addView(tv);
        return tv;
    }

    /** Uma fileira: titulo + HorizontalScrollView com os cards. */
    private View buildRowSection(String title, boolean isFavRow) {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Math.round(screenH * 0.006f);
        section.setLayoutParams(lp);
        section.setFocusable(false);

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(18);
        titleView.setTextColor(0xE6FFFFFF);
        titleView.setTypeface(null, android.graphics.Typeface.BOLD);
        titleView.setIncludeFontPadding(false);
        titleView.setFocusable(false);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Math.round(screenH * 0.04f));
        titleLp.leftMargin = Glass.dp(this, 4);
        titleView.setLayoutParams(titleLp);
        section.addView(titleView);
        section.setClipChildren(false);

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setFocusable(false);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, cardH + Glass.dp(this, 28)));
        // v1.0.7: nada corta o anel de foco do card: o scroll e a
        // fileira nao clipam, e a fileira tem 20dp de folga nas laterais
        // para o anel e a sombra do card da borda nao sairem da tela.
        // v1.0.10: folga vertical nos DOIS lados (14dp em cima e embaixo):
        // o anel + a sombra do card focado precisam de folga; com so 6dp
        // a borda de cima/baixo do card ficava a 2px do limite do scroll
        // e o anel era cortado. A altura do scroll cresceu junto
        // (cardH + 28dp) para a folga caber dentro dele, sem invadir o
        // titulo da fileira nem a fileira vizinha.
        scroll.setClipToPadding(false);
        scroll.setClipChildren(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setFocusable(false);
        row.setClipChildren(false);
        // Folga em cima/embaixo: o anel e a sombra do card focado
        // precisam de folga para nao invadir o titulo da fileira (a
        // folga fica dentro do scroll, entao a altura total da tela
        // nao muda).
        row.setPadding(Glass.dp(this, 20), Glass.dp(this, 14),
                Glass.dp(this, 20), Glass.dp(this, 14));
        scroll.addView(row);
        section.addView(scroll);

        if (isFavRow) {
            favScroll = scroll;
            favRow = row;
        } else {
            appsScroll = scroll;
            appsRow = row;
        }
        return section;
    }

    /** Dock de vidro flutuante embaixo, com itens que funcionam de verdade. */
    private View buildDock() {
        FrameLayout wrapper = new FrameLayout(this);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(screenH * 0.105f));
        wlp.topMargin = Math.round(screenH * 0.01f);
        wrapper.setLayoutParams(wlp);
        wrapper.setFocusable(false);
        // v1.0.10: o anel de foco e a sombra do item nao podem ser
        // cortados pelo dock.
        wrapper.setClipChildren(false);

        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER);
        dock.setBackground(Glass.liquidGlass(this, 28, Glass.FRIO));
        dock.setClipChildren(false);
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
        dlp.gravity = Gravity.CENTER;
        dock.setLayoutParams(dlp);
        dock.setPadding(Glass.dp(this, 12), Glass.dp(this, 4),
                Glass.dp(this, 12), Glass.dp(this, 4));
        wrapper.addView(dock);

        dockItems.add(addDockItem(dock, R.drawable.ic_wifi, R.string.dock_wifi,
                new Runnable() {
                    @Override
                    public void run() {
                        openSettings(Settings.ACTION_WIFI_SETTINGS);
                    }
                }));
        dockItems.add(addDockItem(dock, R.drawable.ic_bluetooth, R.string.dock_bluetooth,
                new Runnable() {
                    @Override
                    public void run() {
                        openSettings(Settings.ACTION_BLUETOOTH_SETTINGS);
                    }
                }));
        dockItems.add(addDockItem(dock, R.drawable.ic_settings, R.string.dock_settings,
                new Runnable() {
                    @Override
                    public void run() {
                        openSettings(Settings.ACTION_SETTINGS);
                    }
                }));
        dockItems.add(addDockItem(dock, R.drawable.ic_apps, R.string.dock_apps,
                new Runnable() {
                    @Override
                    public void run() {
                        focusFirstApp();
                    }
                }));
        dockItems.add(addDockItem(dock, R.drawable.ic_controller, R.string.dock_controller,
                new Runnable() {
                    @Override
                    public void run() {
                        showControllerTutorial();
                    }
                }));
        return wrapper;
    }

    private View addDockItem(LinearLayout dock, int iconRes, int labelRes, final Runnable action) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setId(View.generateViewId());
        item.setFocusable(true);
        item.setFocusableInTouchMode(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                Glass.dp(this, 110), ViewGroup.LayoutParams.MATCH_PARENT);
        lp.leftMargin = Glass.dp(this, 4);
        lp.rightMargin = Glass.dp(this, 4);
        item.setLayoutParams(lp);
        item.setPadding(Glass.dp(this, 8), Glass.dp(this, 2),
                Glass.dp(this, 8), Glass.dp(this, 2));

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(Color.WHITE);
        icon.setFocusable(false);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
                Glass.dp(this, 26), Glass.dp(this, 26));
        icon.setLayoutParams(iconLp);
        item.addView(icon);

        TextView label = new TextView(this);
        label.setText(labelRes);
        label.setTextSize(12);
        label.setTextColor(Color.WHITE);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setFocusable(false);
        item.addView(label);

        final int col = dockItems.size(); // indice da coluna, p/ fiacao do D-pad
        item.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                // v1.0.10: o foco NAO usa escala. Neste aparelho a escala
                // de View nao e aplicada na vertical (provado por logcat +
                // pixels: scale=1.12,1.12, mas o item ficava sem crescer
                // em altura e o anel perdia as bordas de cima/embaixo).
                // O foco e so o vidro focado (anel branco) + elevacao.
                v.setBackground(hasFocus
                        ? Glass.liquidGlassFocused(MainActivity.this, 14, Glass.FRIO)
                        : null);
                if (hasFocus) {
                    v.setElevation(Glass.dp(MainActivity.this, 8));
                    // Guarda onde o foco esta, p/ o onResume restaurar depois do buildRows.
                    if (focusRestored && !rebuilding) {
                        lastFocusRow = 2;
                        lastFocusIndex = col;
                        lastFocusPkg = null;
                    }
                } else {
                    v.setElevation(0);
                }
            }
        });
        item.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    action.run();
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this,
                            R.string.cannot_open, Toast.LENGTH_SHORT).show();
                }
            }
        });
        dock.addView(item);
        return item;
    }


    // ------------------------------------------------- tutorial Lil Controller

    /**
     * Overlay tutorial (v1.0.11): explica o Lil Controller (controle pelo
     * celular) e mostra o QR que baixa o APK da release mais recente no
     * GitHub. BACK ou o botao Fechar voltam ao launcher, com o foco de
     * volta no item do dock.
     */
    private void showControllerTutorial() {
        if (tutorialOverlay == null) {
            tutorialOverlay = buildControllerTutorial();
            root.addView(tutorialOverlay);
        }
        tutorialOverlay.setVisibility(View.VISIBLE);
        tutorialOverlay.bringToFront();
        if (tutorialScroll != null) tutorialScroll.scrollTo(0, 0);
        // Menu: o foco comeca no primeiro passo; D-pad para baixo desce
        // pelos passos (a lista rola junto) ate o botao Fechar.
        final View first = tutorialFirstStep != null
                ? tutorialFirstStep : tutorialCloseBtn;
        if (first != null) {
            first.post(new Runnable() {
                @Override
                public void run() {
                    first.requestFocus();
                }
            });
        }
    }

    private void hideControllerTutorial() {
        if (tutorialOverlay != null) tutorialOverlay.setVisibility(View.GONE);
        if (!dockItems.isEmpty()) {
            dockItems.get(dockItems.size() - 1).requestFocus();
        }
    }

    /** Um passo do tutorial como item de menu focavel (vidro no foco). */
    private TextView tutorialStep(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(18);
        tv.setLineSpacing(0, 1.15f);
        tv.setTextColor(Color.WHITE);
        tv.setFocusable(true);
        tv.setFocusableInTouchMode(true);
        tv.setId(View.generateViewId());
        tv.setPadding(Glass.dp(this, 18), Glass.dp(this, 12),
                Glass.dp(this, 18), Glass.dp(this, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Glass.dp(this, 8);
        tv.setLayoutParams(lp);
        tv.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.setBackground(hasFocus
                        ? Glass.liquidGlassFocused(MainActivity.this, 14, Glass.FRIO)
                        : Glass.liquidGlass(MainActivity.this, 14, Glass.FRIO));
                if (hasFocus) v.setElevation(Glass.dp(MainActivity.this, 6));
                else v.setElevation(0);
            }
        });
        tv.setBackground(Glass.liquidGlass(this, 14, Glass.FRIO));
        return tv;
    }

    private FrameLayout buildControllerTutorial() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay.setBackgroundColor(0xE6050710);
        overlay.setVisibility(View.GONE);

        // Painel maior e com margem segura: nada encosta nas bordas.
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setBackground(Glass.liquidGlass(this, 28, Glass.FRIO));
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                Math.round(screenW * 0.86f), Math.round(screenH * 0.88f));
        panelLp.gravity = Gravity.CENTER;
        panel.setLayoutParams(panelLp);
        panel.setPadding(Glass.dp(this, 36), Glass.dp(this, 22),
                Glass.dp(this, 36), Glass.dp(this, 22));
        overlay.addView(panel);

        // Coluna esquerda: titulo fixo + passos em lista rolavel (menu).
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        leftLp.rightMargin = Glass.dp(this, 36);
        left.setLayoutParams(leftLp);
        panel.addView(left);

        TextView title = new TextView(this);
        title.setText("Lil Controller");
        title.setTextSize(34);
        title.setTextColor(Color.WHITE);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setFocusable(false);
        left.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Controle o projetor pelo celular: D-pad, mídia, "
                + "teclado e atalhos, sem precisar do controle físico. "
                + "Use o D-pad para descer pelos passos.");
        subtitle.setTextSize(17);
        subtitle.setLineSpacing(0, 1.15f);
        subtitle.setTextColor(0xCCFFFFFF);
        subtitle.setFocusable(false);
        subtitle.setPadding(0, Glass.dp(this, 8), 0, Glass.dp(this, 16));
        left.addView(subtitle);

        tutorialScroll = new ScrollView(this);
        tutorialScroll.setFocusable(false);
        tutorialScroll.setVerticalScrollBarEnabled(true);
        tutorialScroll.setScrollbarFadingEnabled(false);
        tutorialScroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        left.addView(tutorialScroll);

        LinearLayout stepsBox = new LinearLayout(this);
        stepsBox.setOrientation(LinearLayout.VERTICAL);
        stepsBox.setPadding(0, Glass.dp(this, 4), Glass.dp(this, 14),
                Glass.dp(this, 4));
        tutorialScroll.addView(stepsBox, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        String[] steps = {
                "1. Aponte a câmera do celular para o QR code ao lado "
                        + "(ou digite o endereço escrito abaixo dele).",
                "2. Toque no link e baixe o arquivo LilController.apk.",
                "3. Abra o arquivo e permita a instalação (se o Android "
                        + "perguntar, toque em \u201cInstalar mesmo assim\u201d).",
                "4. Abra o Lil Controller com o celular na mesma rede "
                        + "Wi-Fi do projetor — ele conecta sozinho.",
                "5. Use o D-pad, os botões de mídia e o teclado do celular "
                        + "para comandar a Lil TV.",
                "Pronto! Para fechar esta tela, desça até o botão Fechar "
                        + "ou pressione VOLTAR no controle.",
        };
        final List<TextView> stepViews = new ArrayList<>();
        for (String step : steps) {
            TextView tv = tutorialStep(step);
            stepsBox.addView(tv);
            stepViews.add(tv);
        }
        tutorialFirstStep = stepViews.get(0);

        // Coluna do QR: codigo + link escrito + Fechar, tudo cabendo
        // inteiro na altura do painel (QR menor que na v1.0.11).
        LinearLayout qrCol = new LinearLayout(this);
        qrCol.setOrientation(LinearLayout.VERTICAL);
        qrCol.setGravity(Gravity.CENTER_HORIZONTAL);
        qrCol.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        panel.addView(qrCol);

        FrameLayout qrCard = new FrameLayout(this);
        qrCard.setBackground(Glass.liquidGlass(this, 20, Glass.NEUTRO));
        int qrSize = Math.round(screenH * 0.33f);
        qrCard.setLayoutParams(new LinearLayout.LayoutParams(qrSize, qrSize));
        qrCard.setPadding(Glass.dp(this, 14), Glass.dp(this, 14),
                Glass.dp(this, 14), Glass.dp(this, 14));
        ImageView qr = new ImageView(this);
        qr.setImageResource(R.drawable.qr_lil_controller);
        qr.setScaleType(ImageView.ScaleType.FIT_CENTER);
        qr.setFocusable(false);
        qrCard.addView(qr, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        qrCol.addView(qrCard);

        TextView qrLabel = new TextView(this);
        qrLabel.setText("Aponte a câmera do celular");
        qrLabel.setTextSize(16);
        qrLabel.setTextColor(0xCCFFFFFF);
        qrLabel.setGravity(Gravity.CENTER);
        qrLabel.setFocusable(false);
        qrLabel.setPadding(0, Glass.dp(this, 8), 0, Glass.dp(this, 10));
        qrCol.addView(qrLabel);

        // Link escrito p/ quem nao tem camera (pedido do Roberth).
        TextView linkHint = new TextView(this);
        linkHint.setText("Sem câmera? Digite este endereço\n"
                + "no navegador do celular:");
        linkHint.setTextSize(15);
        linkHint.setLineSpacing(0, 1.15f);
        linkHint.setTextColor(0xCCFFFFFF);
        linkHint.setGravity(Gravity.CENTER);
        linkHint.setFocusable(false);
        qrCol.addView(linkHint);

        TextView link = new TextView(this);
        link.setText("github.com/robyy2k/\nlil-tv/releases");
        link.setTextSize(19);
        link.setLineSpacing(0, 1.15f);
        link.setTextColor(0xFF7DD3FC);
        link.setTypeface(null, android.graphics.Typeface.BOLD);
        link.setGravity(Gravity.CENTER);
        link.setFocusable(false);
        link.setPadding(Glass.dp(this, 16), Glass.dp(this, 8),
                Glass.dp(this, 16), Glass.dp(this, 8));
        link.setBackground(Glass.liquidGlass(this, 14, Glass.FRIO));
        LinearLayout.LayoutParams linkLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        linkLp.topMargin = Glass.dp(this, 8);
        linkLp.bottomMargin = Glass.dp(this, 10);
        link.setLayoutParams(linkLp);
        qrCol.addView(link);

        // Espaco flexivel empurra o Fechar para a base da coluna,
        // sempre inteiro e visivel.
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(
                1, 0, 1f));
        qrCol.addView(spacer);

        TextView close = new TextView(this);
        close.setText("Fechar");
        close.setTextSize(18);
        close.setTextColor(Color.WHITE);
        close.setTypeface(null, android.graphics.Typeface.BOLD);
        close.setGravity(Gravity.CENTER);
        close.setFocusable(true);
        close.setFocusableInTouchMode(true);
        close.setId(View.generateViewId());
        close.setPadding(Glass.dp(this, 44), Glass.dp(this, 11),
                Glass.dp(this, 44), Glass.dp(this, 11));
        close.setBackground(Glass.liquidGlass(this, 14, Glass.FRIO));
        close.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.setBackground(hasFocus
                        ? Glass.liquidGlassFocused(MainActivity.this, 14, Glass.FRIO)
                        : Glass.liquidGlass(MainActivity.this, 14, Glass.FRIO));
                if (hasFocus) v.setElevation(Glass.dp(MainActivity.this, 6));
                else v.setElevation(0);
            }
        });
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideControllerTutorial();
            }
        });
        tutorialCloseBtn = close;
        qrCol.addView(close);

        // Fiacao do menu: baixo desce passo a passo ate o Fechar,
        // cima volta; direita de qualquer passo vai ao Fechar e
        // esquerda do Fechar volta ao ultimo passo. Nada escapa
        // para o dock/fileiras enquanto o tutorial esta aberto.
        for (int i = 0; i < stepViews.size(); i++) {
            TextView tv = stepViews.get(i);
            tv.setNextFocusUpId(i == 0 ? tv.getId()
                    : stepViews.get(i - 1).getId());
            tv.setNextFocusDownId(i == stepViews.size() - 1
                    ? close.getId() : stepViews.get(i + 1).getId());
            tv.setNextFocusRightId(close.getId());
            tv.setNextFocusLeftId(tv.getId());
        }
        close.setNextFocusUpId(stepViews.get(stepViews.size() - 1).getId());
        close.setNextFocusDownId(close.getId());
        close.setNextFocusRightId(close.getId());
        close.setNextFocusLeftId(stepViews.get(stepViews.size() - 1).getId());

        return overlay;
    }

    // ------------------------------------------------------------- fileiras

    /** Recarrega apps + favoritos e reconstrói as duas fileiras. */
    private void buildRows() {
        rebuilding = true;
        allApps = queryLeanbackApps();
        favRow.removeAllViews();
        appsRow.removeAllViews();
        favViews.clear();
        appsViews.clear();

        Set<String> favPkgs = getFavorites();
        List<AppEntry> favs = new ArrayList<>();
        for (AppEntry e : allApps) {
            if (favPkgs.contains(e.pkg)) favs.add(e);
        }
        for (AppEntry e : favs) {
            View card = makeCard(e, true);
            favRow.addView(card);
            favViews.add(card);
        }
        // Tile "+" no fim de Favoritos: foca o primeiro card de Apps.
        View addTile = makeAddTile();
        favRow.addView(addTile);
        favViews.add(addTile);

        for (AppEntry e : allApps) {
            View card = makeCard(e, false);
            appsRow.addView(card);
            appsViews.add(card);
        }

        wireFocus();
    }

    private View makeAddTile() {
        FrameLayout tile = new FrameLayout(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardW, cardH);
        lp.rightMargin = gap;
        tile.setLayoutParams(lp);
        tile.setId(View.generateViewId());
        tile.setFocusable(true);
        tile.setFocusableInTouchMode(true);
        tile.setBackground(Glass.liquidGlass(this, 20, Glass.LAVANDA));

        TextView plus = new TextView(this);
        plus.setText("+");
        plus.setTextSize(48);
        plus.setTextColor(Color.WHITE);
        plus.setGravity(Gravity.CENTER);
        plus.setFocusable(false);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        plus.setLayoutParams(plp);
        tile.addView(plus);

        TextView hint = new TextView(this);
        hint.setText(R.string.add_tile_hint);
        hint.setTextSize(14);
        hint.setTextColor(0xE6FFFFFF);
        hint.setGravity(Gravity.CENTER);
        hint.setFocusable(false);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        hlp.bottomMargin = Glass.dp(this, 10);
        hint.setLayoutParams(hlp);
        tile.addView(hint);

        tile.setOnFocusChangeListener(focusListener(null, favScroll, true));
        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                focusFirstApp();
            }
        });
        return tile;
    }

    /**
     * Um card 20dp arredondado: vidro tingido com a cor dominante do icone
     * do app + icone grande e nitido centralizado + nome embaixo. O banner
     * leanback nao e usado: e de baixa resolucao e ficava pixelado e
     * esticado. O icone do app (launcher icon) ja e de alta resolucao.
     */
    private View makeCard(final AppEntry entry, final boolean isFavRow) {
        final FrameLayout card = new FrameLayout(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardW, cardH);
        lp.rightMargin = gap;
        card.setLayoutParams(lp);
        card.setId(View.generateViewId());
        card.setFocusable(true);
        card.setFocusableInTouchMode(true);
        card.setBackground(cardGlass(entry, false));
        final float radius = Glass.dp(this, 20);
        card.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        card.setClipToOutline(true);

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(entry.icon);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setFocusable(false);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(
                Glass.dp(this, 68), Glass.dp(this, 68));
        iconLp.gravity = Gravity.CENTER;
        iconLp.bottomMargin = Glass.dp(this, 14);
        icon.setLayoutParams(iconLp);
        card.addView(icon);

        View labelScrim = new View(this);
        labelScrim.setBackground(Glass.labelScrim());
        FrameLayout.LayoutParams scrimLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Glass.dp(this, 30));
        scrimLp.gravity = Gravity.BOTTOM;
        labelScrim.setLayoutParams(scrimLp);
        card.addView(labelScrim);

        TextView label = new TextView(this);
        label.setText(entry.label);
        // v1.0.7: rotulo menor e suave (13sp, branco 85%), nao branco puro gritando.
        label.setTextSize(13);
        label.setTextColor(0xD9FFFFFF);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setFocusable(false);
        FrameLayout.LayoutParams labelLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelLp.gravity = Gravity.BOTTOM | Gravity.START;
        labelLp.leftMargin = Glass.dp(this, 10);
        labelLp.bottomMargin = Glass.dp(this, 6);
        label.setLayoutParams(labelLp);
        card.addView(label);

        card.setTag(entry);
        card.setOnFocusChangeListener(focusListener(entry, isFavRow ? favScroll : appsScroll, isFavRow));
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchApp(entry.pkg);
            }
        });
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (isFavRow) {
                    removeFavorite(entry.pkg);
                    Toast.makeText(MainActivity.this,
                            R.string.remove_favorite, Toast.LENGTH_SHORT).show();
                    rebuildAndFocus(0, 0);
                } else {
                    addFavorite(entry.pkg);
                    Toast.makeText(MainActivity.this,
                            R.string.add_favorite, Toast.LENGTH_SHORT).show();
                    rebuildAndFocus(1, indexOfApp(entry.pkg));
                }
                return true;
            }
        });
        return card;
    }

    /**
     * Vidro do card: fumê escuro com so um sussurro da cor da marca do app;
     * no foco fica um pouco mais opaco, com anel fino branco de 2dp e
     * elevacao. O tile "+" (sem app) usa o vidro lavanda. Tudo vem do cache
     * do Glass: nada e recriado no onFocus.
     */
    private Drawable cardGlass(AppEntry entry, boolean focused) {
        if (entry == null) {
            return focused
                    ? Glass.liquidGlassFocused(this, 20, Glass.LAVANDA)
                    : Glass.liquidGlass(this, 20, Glass.LAVANDA);
        }
        int tint = AppColors.colorFor(entry.pkg, entry.icon);
        return focused
                ? Glass.liquidGlassTintedFocused(this, 20, tint)
                : Glass.liquidGlassTinted(this, 20, tint);
    }

    /**
     * Foco do card: anel claro (vidro focado) + elevacao
     * e rola a fileira para revelar o card.
     * v1.0.10: SEM escala. Neste aparelho a escala de View nao e aplicada
     * na vertical (provado por logcat + pixels: scale=1.12,1.12, mas o
     * card ficava sem crescer em altura e o anel perdia as bordas de
     * cima/embaixo). O foco e so o vidro focado + elevacao — sem corte.
     */
    private View.OnFocusChangeListener focusListener(final AppEntry entry,
                                                     final HorizontalScrollView scroll,
                                                     final boolean isFavRow) {
        return new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(final View v, boolean hasFocus) {
                // v1.0.10: sem escala no foco (ver cabecalho do listener:
                // a escala de View nao e aplicada na vertical neste
                // aparelho e o anel era cortado em cima/embaixo).
                v.setElevation(hasFocus ? Glass.dp(MainActivity.this, 16) : 0);
                v.setBackground(cardGlass(entry, hasFocus));
                if (hasFocus) {
                    // Guarda onde o foco esta, p/ o onResume restaurar depois do buildRows.
                    if (focusRestored && !rebuilding) {
                        List<View> views = isFavRow ? favViews : appsViews;
                        lastFocusRow = isFavRow ? 0 : 1;
                        lastFocusIndex = Math.max(0, views.indexOf(v));
                        lastFocusPkg = entry != null ? entry.pkg : null;
                    }
                    if (scroll != null) revealCard(scroll, v);
                }
            }
        };
    }

    /**
     * v1.0.7: rola so o necessario para o card focado ficar inteiro na
     * tela, com 20dp de margem dos dois lados. (Antes era sempre
     * v.getLeft() - 16dp, o que deixava o card da borda encostado ou
     * cortado.) v1.0.10: o card nao cresce mais no foco, mas a margem
     * de 20dp continua valendo para o anel e a sombra.
     */
    private void revealCard(final HorizontalScrollView scroll, final View v) {
        scroll.post(new Runnable() {
            @Override
            public void run() {
                int margin = Glass.dp(MainActivity.this, 20);
                int left = v.getLeft() - margin;
                int right = v.getRight() + margin;
                int sx = scroll.getScrollX();
                int vw = scroll.getWidth();
                if (left < sx) {
                    scroll.smoothScrollTo(Math.max(0, left), 0);
                } else if (right > sx + vw) {
                    scroll.smoothScrollTo(right - vw, 0);
                }
            }
        });
    }

    /**
     * Fiacao explicita do D-pad por indice de coluna:
     * fileira 1 (i) -&gt; fileira 2 min(i, n2-1); fileira 2 (i) -&gt; dock
     * min(i, 3); dock (coluna) -&gt; fileira 2 min(coluna, n2-1).
     * Cima a partir da fileira 1 nao vai a lugar nenhum (nada acima dela e focavel).
     */
    private void wireFocus() {
        for (int i = 0; i < favViews.size(); i++) {
            View v = favViews.get(i);
            v.setNextFocusUpId(v.getId());
            if (!appsViews.isEmpty()) {
                v.setNextFocusDownId(appsViews.get(Math.min(i, appsViews.size() - 1)).getId());
            } else if (!dockItems.isEmpty()) {
                v.setNextFocusDownId(dockItems.get(Math.min(i, dockItems.size() - 1)).getId());
            }
        }
        for (int i = 0; i < appsViews.size(); i++) {
            View v = appsViews.get(i);
            if (!favViews.isEmpty()) {
                v.setNextFocusUpId(favViews.get(Math.min(i, favViews.size() - 1)).getId());
            }
            if (!dockItems.isEmpty()) {
                v.setNextFocusDownId(dockItems.get(Math.min(i, dockItems.size() - 1)).getId());
            }
        }
        for (int col = 0; col < dockItems.size(); col++) {
            View d = dockItems.get(col);
            if (!appsViews.isEmpty()) {
                d.setNextFocusUpId(appsViews.get(Math.min(col, appsViews.size() - 1)).getId());
            } else if (!favViews.isEmpty()) {
                d.setNextFocusUpId(favViews.get(Math.min(col, favViews.size() - 1)).getId());
            }
            d.setNextFocusDownId(d.getId());
        }
        // Trava as bordas: esquerda/direita no fim da fileira nao pula de
        // fileira (o FocusFinder jogava o foco p/ outra fileira nesses casos).
        if (!favViews.isEmpty()) {
            favViews.get(0).setNextFocusLeftId(favViews.get(0).getId());
            favViews.get(favViews.size() - 1).setNextFocusRightId(
                    favViews.get(favViews.size() - 1).getId());
        }
        if (!appsViews.isEmpty()) {
            appsViews.get(0).setNextFocusLeftId(appsViews.get(0).getId());
            appsViews.get(appsViews.size() - 1).setNextFocusRightId(
                    appsViews.get(appsViews.size() - 1).getId());
        }
        if (!dockItems.isEmpty()) {
            dockItems.get(0).setNextFocusLeftId(dockItems.get(0).getId());
            dockItems.get(dockItems.size() - 1).setNextFocusRightId(
                    dockItems.get(dockItems.size() - 1).getId());
        }
    }

    /**
     * Volta o foco para onde estava antes do buildRows (o onResume recria
     * todas as views e o foco se perdia, caindo no primeiro item do dock).
     * Cards sao achados pelo pacote (a ordem pode mudar); o tile "+" e o
     * dock, pelo indice. Sem ultimo foco, cai no primeiro Favorito.
     */
    private void restoreFocus() {
        handler.post(new Runnable() {
            @Override
            public void run() {
                View target = findRestoreTarget();
                if (target == null) {
                    rebuilding = false;
                    return;
                }
                boolean ok = target.requestFocus();
                if (ok) {
                    focusRestored = true;
                    rebuilding = false;
                }
                if (!ok) {
                    // Janela ainda sem foco: tenta de novo em 300ms.
                    handler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            View t = findRestoreTarget();
                            if (t != null) {
                                boolean ok2 = t.requestFocus();
                                if (ok2) {
                                    focusRestored = true;
                                    rebuilding = false;
                                }
                            } else {
                                rebuilding = false;
                            }
                        }
                    }, 300);
                }
            }
        });
    }

    private View findRestoreTarget() {
        if (lastFocusRow == 2) {
            if (dockItems.isEmpty()) return null;
            return dockItems.get(Math.min(lastFocusIndex, dockItems.size() - 1));
        }
        List<View> views = lastFocusRow == 0 ? favViews : appsViews;
        if (views.isEmpty()) return null;
        if (lastFocusPkg != null) {
            for (View v : views) {
                AppEntry e = (AppEntry) v.getTag();
                if (e != null && lastFocusPkg.equals(e.pkg)) return v;
            }
        }
        return views.get(Math.max(0, Math.min(lastFocusIndex, views.size() - 1)));
    }

    private void rebuildAndFocus(final int row, final int index) {
        buildRows();
        handler.post(new Runnable() {
            @Override
            public void run() {
                List<View> views = row == 0 ? favViews : appsViews;
                if (views.isEmpty()) {
                    rebuilding = false;
                    return;
                }
                View target = views.get(Math.max(0, Math.min(index, views.size() - 1)));
                // Registra o alvo explicitamente (o listener nao registra
                // enquanto rebuilding=true).
                lastFocusRow = row;
                lastFocusIndex = Math.max(0, Math.min(index, views.size() - 1));
                AppEntry e = (AppEntry) target.getTag();
                lastFocusPkg = e != null ? e.pkg : null;
                target.requestFocus();
                // O foco acima e escolha do usuario: volta a registrar.
                rebuilding = false;
            }
        });
    }

    private void focusFirstApp() {
        if (!appsViews.isEmpty()) {
            appsViews.get(0).requestFocus();
            if (appsScroll != null) appsScroll.post(new Runnable() {
                @Override
                public void run() {
                    appsScroll.smoothScrollTo(0, 0);
                }
            });
        }
    }

    // ------------------------------------------------------------- apps/favoritos

    /** Todos os apps com categoria LEANBACK_LAUNCHER, ordenados por nome. */
    private List<AppEntry> queryLeanbackApps() {
        List<AppEntry> out = new ArrayList<>();
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                out.add(new AppEntry(pkg, pm.getApplicationLabel(ai).toString(),
                        pm.getApplicationIcon(ai), bannerOf(pm, pkg)));
            } catch (PackageManager.NameNotFoundException ignored) {
                // App sumiu entre a consulta e a leitura: ignora.
            }
        }
        Collections.sort(out, new java.util.Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        return out;
    }

    /** Banner leanback 16:9 do app; null quando o app nao tem um. */
    private Drawable bannerOf(PackageManager pm, String pkg) {
        try {
            Intent launch = launchIntent(pkg);
            ActivityInfo activity = launch == null ? null : launch.resolveActivityInfo(pm, 0);
            Drawable banner = activity == null ? null : activity.loadBanner(pm);
            if (banner != null) return banner;
        } catch (RuntimeException ignored) {
            // Recurso da atividade com defeito: tenta o banner da aplicacao.
        }
        try {
            return pm.getApplicationBanner(pkg);
        } catch (Exception ignored) {
            return null;
        }
    }

    private Intent launchIntent(String pkg) {
        PackageManager pm = getPackageManager();
        Intent i = pm.getLeanbackLaunchIntentForPackage(pkg);
        if (i == null) i = pm.getLaunchIntentForPackage(pkg);
        if (i != null) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        }
        return i;
    }

    private void launchApp(String pkg) {
        try {
            Intent i = launchIntent(pkg);
            if (i == null) throw new IllegalStateException("sem intent de abertura");
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show();
        }
    }

    private Set<String> getFavorites() {
        SharedPreferences prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Set<String> saved = prefs.getStringSet(KEY_FAVS, null);
        if (saved != null) return new LinkedHashSet<>(saved);
        // Primeira abertura: defaults, so os instalados.
        Set<String> defaults = new LinkedHashSet<>();
        for (String pkg : DEFAULT_FAVS) {
            if (launchIntent(pkg) != null) defaults.add(pkg);
        }
        prefs.edit().putStringSet(KEY_FAVS, defaults).apply();
        return defaults;
    }

    private void saveFavorites(Set<String> favs) {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putStringSet(KEY_FAVS, favs).apply();
    }

    private void addFavorite(String pkg) {
        Set<String> favs = getFavorites();
        favs.add(pkg);
        saveFavorites(favs);
    }

    private void removeFavorite(String pkg) {
        Set<String> favs = getFavorites();
        favs.remove(pkg);
        saveFavorites(favs);
    }

    private int indexOfApp(String pkg) {
        for (int i = 0; i < allApps.size(); i++) {
            if (allApps.get(i).pkg.equals(pkg)) return i;
        }
        return 0;
    }

    private void openSettings(String action) {
        Intent i = new Intent(action);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    // ------------------------------------------------------------- fundo/permissoes

    private void requestStoragePermission() {
        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQ_STORAGE);
        }
    }

    /** Foto do Porsche em /sdcard/Download; se falhar, gradiente escuro. */
    private void loadWallpaper() {
        Bitmap bmp = null;
        try {
            File f = new File(WALLPAPER);
            if (f.exists()) {
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(WALLPAPER, bounds);
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inSampleSize = Math.max(1, bounds.outWidth / 1920);
                bmp = BitmapFactory.decodeFile(WALLPAPER, opts);
            }
        } catch (Exception | OutOfMemoryError e) {
            bmp = null;
        }
        if (bmp != null) {
            bgView.setImageBitmap(bmp);
            root.setBackground(null);
        } else {
            bgView.setImageDrawable(null);
            root.setBackground(Glass.darkBackground());
        }
    }

    // ------------------------------------------------------------- showcase

    /** Primeira varredura dos arquivos do Showcase + primeira imagem. */
    private void initShowcase() {
        scanShowcaseFiles();
        if (showcaseFiles.isEmpty()) {
            // Sem imagens: fica a foto do Porsche (ou o gradiente escuro).
            showcaseTitle.setText("");
            showcaseSummary.setText("");
            return;
        }
        startShowcase();
    }

    private void scanShowcaseFiles() {
        showcaseFiles.clear();
        for (String[] item : SHOWCASE) {
            File f = new File(SHOWCASE_DIR + item[1]);
            if (f.exists() && f.length() > 0) showcaseFiles.add(item[1]);
        }
    }

    private void startShowcase() {
        if (showcaseRunning || showcaseFiles.isEmpty()) return;
        showcaseRunning = true;
        handler.removeCallbacks(showcaseRunnable);
        handler.post(showcaseRunnable);
    }

    private void stopShowcase() {
        showcaseRunning = false;
        handler.removeCallbacks(showcaseRunnable);
    }

    private final Runnable showcaseRunnable = new Runnable() {
        @Override
        public void run() {
            if (!showcaseRunning) return;
            advanceShowcase();
            handler.postDelayed(showcaseRunnable, SHOWCASE_INTERVAL_MS);
        }
    };

    /**
     * Avanca o Showcase: decodifica a proxima imagem em thread de fundo
     * (nunca na UI) e faz o crossfade na UI. Se a decodificacao falhar,
     * pula para o proximo arquivo (ate esgotar a lista).
     */
    private void advanceShowcase() {
        if (showcaseFiles.isEmpty()) return;
        final int start = (showcaseIndex + 1) % showcaseFiles.size();
        new Thread(new Runnable() {
            @Override
            public void run() {
                Bitmap bmp = null;
                int idx = start;
                for (int tried = 0; tried < showcaseFiles.size(); tried++) {
                    bmp = decodeShowcase(SHOWCASE_DIR + showcaseFiles.get(idx));
                    if (bmp != null) break;
                    idx = (idx + 1) % showcaseFiles.size();
                }
                if (bmp == null) return;
                final Bitmap ready = bmp;
                final int readyIdx = idx;
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        applyShowcase(ready, readyIdx);
                    }
                });
            }
        }).start();
    }

    /** Decodifica ja no tamanho da tela (1920x1080), sem estourar memoria. */
    private Bitmap decodeShowcase(String path) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = Math.max(1, bounds.outWidth / 1920);
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeFile(path, opts);
        } catch (Exception | OutOfMemoryError e) {
            return null;
        }
    }

    /**
     * Crossfade para a nova imagem: o view de tras recebe o bitmap e some
     * de alfa 0 para 1; o da frente some para 0. O bitmap antigo do view
     * de tras e reciclado (ele ja esta invisivel). A animacao de alfa e
     * composicao de textura (camada de hardware durante o fade), entao nao
     * redesenha o bitmap a cada frame e nao pesa no FPS.
     */
    private void applyShowcase(Bitmap bmp, int fileIdx) {
        final ImageView back = showcaseFrontIsA ? showcaseB : showcaseA;
        final ImageView front = showcaseFrontIsA ? showcaseA : showcaseB;
        Bitmap oldBack = showcaseFrontIsA ? showcaseBmpB : showcaseBmpA;
        if (oldBack != null && !oldBack.isRecycled()) oldBack.recycle();
        if (showcaseFrontIsA) {
            showcaseBmpB = bmp;
        } else {
            showcaseBmpA = bmp;
        }
        back.setImageBitmap(bmp);
        back.setAlpha(0f);

        // Titulo + resumo trocam junto com a imagem.
        String[] item = findShowcaseItem(showcaseFiles.get(fileIdx));
        if (item != null) {
            showcaseTitle.setText(item[0]);
            showcaseSummary.setText(item[2]);
        }
        showcaseIndex = fileIdx;

        back.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        front.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        back.animate().alpha(1f).setDuration(SHOWCASE_FADE_MS).start();
        front.animate().alpha(0f).setDuration(SHOWCASE_FADE_MS)
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        back.setLayerType(View.LAYER_TYPE_NONE, null);
                        front.setLayerType(View.LAYER_TYPE_NONE, null);
                    }
                }).start();
        showcaseFrontIsA = !showcaseFrontIsA;
    }

    private static String[] findShowcaseItem(String file) {
        for (String[] item : SHOWCASE) {
            if (item[1].equals(file)) return item;
        }
        return null;
    }

    // ------------------------------------------------------------- hardware/tick

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            updateHardwareStrip();
            updateDateAndStatus();
            maybeTestInternet();
            handler.postDelayed(tickRunnable, TICK_MS);
        }
    };

    private void updateHardwareStrip() {
        try {
            int temp = hw.temperaturaC();
            int cpu = hw.cpuPercent();
            int ram = hw.ramPercent(this);
            int espaco = hw.espacoPercent();
            hwTemp.setText("Temp " + (temp < 0 ? "—" : temp + "°C"));
            hwCpu.setText("CPU " + (cpu < 0 ? "—" : cpu + "%"));
            hwRam.setText("RAM " + (ram < 0 ? "—" : ram + "%"));
            hwEspaco.setText("Espaço " + (espaco < 0 ? "—" : espaco + "%"));
            hwNet.setText("Internet " + netText);
        } catch (Exception ignored) {
            // Indicadores nunca derrubam a tela.
        }
    }

    private void updateDateAndStatus() {
        try {
            String date = new SimpleDateFormat("EEEE, d 'de' MMMM",
                    new Locale("pt", "BR")).format(new Date());
            dateView.setText(Character.toUpperCase(date.charAt(0)) + date.substring(1));
        } catch (Exception ignored) {
        }
        try {
            WifiManager wm = (WifiManager) getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            wifiIcon.setAlpha(wm != null && wm.isWifiEnabled() ? 1f : 0.35f);
        } catch (Exception ignored) {
            wifiIcon.setAlpha(0.35f);
        }
        try {
            BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
            btIcon.setAlpha(bt != null && bt.isEnabled() ? 1f : 0.35f);
        } catch (Exception ignored) {
            btIcon.setAlpha(0.35f);
        }
    }

    /** Teste de internet ao abrir e a cada 60s, em thread de fundo. */
    private void maybeTestInternet() {
        long now = System.currentTimeMillis();
        if (netRunning || now - lastNetTest < NET_INTERVAL_MS) return;
        lastNetTest = now;
        netRunning = true;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final double mbps = Hardware.medirInternetMbps();
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            netText = mbps < 10
                                    ? String.format(Locale.US, "%.1f Mbps", mbps)
                                    : Math.round(mbps) + " Mbps";
                            hwNet.setText("Internet " + netText);
                            netRunning = false;
                        }
                    });
                } catch (final Exception e) {
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            netText = "—";
                            hwNet.setText("Internet —");
                            netRunning = false;
                        }
                    });
                }
            }
        }).start();
    }
}
