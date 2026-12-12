package com.lilgoat.tvlauncher;

import android.Manifest;
import android.app.Activity;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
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
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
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

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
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

    // v1.1.0: fileira Continuar assistindo (recentes), clima, timer,
    // busca, menus e modo noturno.
    private View recentsSection;
    private HorizontalScrollView recentsScroll;
    private LinearLayout recentsRow;
    private final List<View> recentsViews = new ArrayList<>();
    private TextView weatherView;
    private TextView timerChipView;
    private View nightView;
    private TextView tempBanner;
    private long lastTempWarn = 0;
    private long timerDeadline = 0;
    private boolean timerWarned = false;
    private long showcaseIntervalMs = SHOWCASE_INTERVAL_MS;
    private FrameLayout menuOverlay;
    private LinearLayout menuBox;
    private TextView menuTitleView;
    private View menuReturnFocus;
    private FrameLayout searchOverlay;
    private TextView searchQueryView;
    private LinearLayout searchResultsBox;
    private final StringBuilder searchQuery = new StringBuilder();
    private final List<View> searchKeys = new ArrayList<>();
    private View searchFirstKey;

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

        showcaseIntervalMs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getLong("showcase_interval", SHOWCASE_INTERVAL_MS);
        timerDeadline = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getLong("timer_deadline", 0);
        if (timerDeadline <= System.currentTimeMillis()) timerDeadline = 0;
        buildUi();
        applyNightMode();
        loadWallpaper();
        fetchWeather();
        handler.postDelayed(weatherRunnable, 30 * 60_000);
        handler.post(timerRunnable);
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

    /** Teclado fisico / Lil Controller digitando na busca. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (searchOverlay != null && searchOverlay.getVisibility() == View.VISIBLE
                && event.getAction() == KeyEvent.ACTION_DOWN) {
            int code = event.getKeyCode();
            if (code == KeyEvent.KEYCODE_DEL) {
                if (searchQuery.length() > 0) {
                    searchQuery.deleteCharAt(searchQuery.length() - 1);
                    updateSearch();
                }
                return true;
            }
            if (code == KeyEvent.KEYCODE_SPACE) {
                searchQuery.append(' ');
                updateSearch();
                return true;
            }
            int ch = event.getUnicodeChar();
            if (ch >= 32 && ch < 127) {
                searchQuery.append((char) ch);
                updateSearch();
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (searchOverlay != null && searchOverlay.getVisibility() == View.VISIBLE) {
            hideSearch();
            return;
        }
        if (menuOverlay != null && menuOverlay.getVisibility() == View.VISIBLE) {
            hideMenu();
            return;
        }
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
        recentsSection = buildRowSection(getString(R.string.row_recents), 3);
        content.addView(recentsSection);
        content.addView(buildRowSection(getString(R.string.row_favorites), 0));
        content.addView(buildRowSection(getString(R.string.row_apps), 1));
        content.addView(buildDock());

        // Modo noturno: camada escura sobre tudo (overlays entram depois
        // e ficam por cima via bringToFront ao abrir).
        nightView = new View(this);
        nightView.setBackgroundColor(0x59000000);
        nightView.setFocusable(false);
        nightView.setVisibility(View.GONE);
        nightView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(nightView);

        // Aviso de temperatura alta (discreto, topo central).
        tempBanner = new TextView(this);
        tempBanner.setTextSize(16);
        tempBanner.setTextColor(Color.WHITE);
        tempBanner.setTypeface(null, android.graphics.Typeface.BOLD);
        tempBanner.setGravity(Gravity.CENTER);
        tempBanner.setFocusable(false);
        tempBanner.setVisibility(View.GONE);
        tempBanner.setBackground(Glass.liquidGlass(this, 16, Glass.VIOLETA));
        tempBanner.setPadding(Glass.dp(this, 20), Glass.dp(this, 8),
                Glass.dp(this, 20), Glass.dp(this, 8));
        FrameLayout.LayoutParams bannerLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bannerLp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        bannerLp.topMargin = Glass.dp(this, 64);
        tempBanner.setLayoutParams(bannerLp);
        root.addView(tempBanner);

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

        weatherView = new TextView(this);
        weatherView.setTextSize(16);
        weatherView.setTextColor(0xCCFFFFFF);
        weatherView.setFocusable(false);
        weatherView.setVisibility(View.GONE);
        weatherView.setPadding(0, 0, Glass.dp(this, 16), 0);
        chip.addView(weatherView);

        timerChipView = new TextView(this);
        timerChipView.setTextSize(16);
        timerChipView.setTextColor(0xFFFBBF24);
        timerChipView.setTypeface(null, android.graphics.Typeface.BOLD);
        timerChipView.setFocusable(false);
        timerChipView.setVisibility(View.GONE);
        timerChipView.setPadding(0, 0, Glass.dp(this, 16), 0);
        chip.addView(timerChipView);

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
    private View buildRowSection(String title, int kind) {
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
        int rowH = kind == 3 ? Glass.dp(this, 56) : cardH;
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, rowH + Glass.dp(this, 28)));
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

        if (kind == 0) {
            favScroll = scroll;
            favRow = row;
        } else if (kind == 3) {
            recentsScroll = scroll;
            recentsRow = row;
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

        dockItems.add(addDockItem(dock, R.drawable.ic_search, R.string.dock_search,
                new Runnable() {
                    @Override
                    public void run() {
                        showSearch();
                    }
                }));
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
        dockItems.add(addDockItem(dock, R.drawable.ic_timer, R.string.dock_timer,
                new Runnable() {
                    @Override
                    public void run() {
                        showTimerMenu();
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
        recentsRow.removeAllViews();
        favViews.clear();
        appsViews.clear();
        recentsViews.clear();

        List<AppEntry> recents = recentApps();
        recentsSection.setVisibility(recents.isEmpty() ? View.GONE : View.VISIBLE);
        for (AppEntry e : recents) {
            View card = makeRecentCard(e);
            recentsRow.addView(card);
            recentsViews.add(card);
        }

        Set<String> favPkgs = getFavorites();
        List<AppEntry> favs = new ArrayList<>();
        for (AppEntry e : allApps) {
            if (favPkgs.contains(e.pkg)) favs.add(e);
        }
        for (AppEntry e : favs) {
            View card = makeCard(e, 0);
            favRow.addView(card);
            favViews.add(card);
        }
        // Tile "+" no fim de Favoritos: foca o primeiro card de Apps.
        View addTile = makeAddTile();
        favRow.addView(addTile);
        favViews.add(addTile);

        for (AppEntry e : allApps) {
            View card = makeCard(e, 1);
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

        tile.setOnFocusChangeListener(focusListener(null, favScroll, 0));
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
    private View makeCard(final AppEntry entry, final int rowCode) {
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
        card.setOnFocusChangeListener(focusListener(entry, rowCode == 0 ? favScroll : appsScroll, rowCode));
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchApp(entry.pkg);
            }
        });
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showAppMenu(entry, v);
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
                                                     final int rowCode) {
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
                        List<View> views = rowCode == 3 ? recentsViews
                                : rowCode == 0 ? favViews : appsViews;
                        lastFocusRow = rowCode;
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
        // Cadeia vertical: Recentes (se houver) -> Favoritos -> Apps -> dock.
        List<List<View>> chain = new ArrayList<>();
        if (!recentsViews.isEmpty()) chain.add(recentsViews);
        if (!favViews.isEmpty()) chain.add(favViews);
        if (!appsViews.isEmpty()) chain.add(appsViews);
        if (!dockItems.isEmpty()) chain.add(dockItems);
        for (int r = 0; r < chain.size(); r++) {
            List<View> row = chain.get(r);
            for (int i = 0; i < row.size(); i++) {
                View v = row.get(i);
                if (r == 0) {
                    v.setNextFocusUpId(v.getId());
                } else {
                    List<View> above = chain.get(r - 1);
                    v.setNextFocusUpId(above.get(Math.min(i, above.size() - 1)).getId());
                }
                if (r == chain.size() - 1) {
                    v.setNextFocusDownId(v.getId());
                } else {
                    List<View> below = chain.get(r + 1);
                    v.setNextFocusDownId(below.get(Math.min(i, below.size() - 1)).getId());
                }
            }
            if (!row.isEmpty()) {
                row.get(0).setNextFocusLeftId(row.get(0).getId());
                row.get(row.size() - 1).setNextFocusRightId(row.get(row.size() - 1).getId());
            }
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
        List<View> views = lastFocusRow == 3 ? recentsViews
                : lastFocusRow == 0 ? favViews : appsViews;
        if (views.isEmpty()) {
            views = favViews;
            if (views.isEmpty()) return null;
        }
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
                List<View> views = row == 3 ? recentsViews : row == 0 ? favViews : appsViews;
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
        // Historico proprio p/ a fileira Continuar assistindo (funciona
        // mesmo sem a permissao de estatisticas de uso).
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            prefs.edit().putLong("hist_" + pkg, System.currentTimeMillis()).apply();
        } catch (Exception ignored) {
        }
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
        if (showcaseRunning || showcaseFiles.isEmpty() || showcaseIntervalMs <= 0) return;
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
            if (showcaseIntervalMs > 0) handler.postDelayed(showcaseRunnable, showcaseIntervalMs);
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

    // ------------------------------------------------- v1.1.0: recentes

    /**
     * Continuar assistindo: apps usados por ultimo (UsageStatsManager,
     * se a permissao estiver concedida) combinados com o historico
     * proprio de aberturas pela Lil TV. So apps da tela inicial.
     */
    private List<AppEntry> recentApps() {
        Map<String, Long> lastUsed = new HashMap<>();
        try {
            UsageStatsManager usm = (UsageStatsManager)
                    getSystemService(Context.USAGE_STATS_SERVICE);
            long now = System.currentTimeMillis();
            List<UsageStats> stats = usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY, now - 7L * 24 * 3600_000, now);
            if (stats != null) {
                for (UsageStats st : stats) {
                    if (st.getLastTimeUsed() > 0) {
                        Long prev = lastUsed.get(st.getPackageName());
                        if (prev == null || st.getLastTimeUsed() > prev) {
                            lastUsed.put(st.getPackageName(), st.getLastTimeUsed());
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            // Sem permissao: fica so o historico proprio.
        }
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
                if (e.getKey().startsWith("hist_") && e.getValue() instanceof Long) {
                    String pkg = e.getKey().substring(5);
                    long t = (Long) e.getValue();
                    Long prev = lastUsed.get(pkg);
                    if (prev == null || t > prev) lastUsed.put(pkg, t);
                }
            }
        } catch (Exception ignored) {
        }
        List<AppEntry> out = new ArrayList<>();
        for (AppEntry e : allApps) {
            if (lastUsed.containsKey(e.pkg)) out.add(e);
        }
        Collections.sort(out, new java.util.Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                long ta = lastUsed.containsKey(a.pkg) ? lastUsed.get(a.pkg) : 0;
                long tb = lastUsed.containsKey(b.pkg) ? lastUsed.get(b.pkg) : 0;
                return Long.compare(tb, ta);
            }
        });
        if (out.size() > 10) out = new ArrayList<>(out.subList(0, 10));
        // Guarda o horario no tag via mapa temporario p/ o subtitulo.
        recentTimes = lastUsed;
        return out;
    }

    private Map<String, Long> recentTimes = new HashMap<>();

    private String agoText(long t) {
        long diff = System.currentTimeMillis() - t;
        if (diff < 3600_000) return "há " + Math.max(1, diff / 60_000) + " min";
        if (diff < 24 * 3600_000) return "há " + (diff / 3600_000) + " h";
        return "há " + (diff / (24 * 3600_000)) + " d";
    }

    /** Card compacto da fileira Continuar assistindo. */
    private View makeRecentCard(final AppEntry entry) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                cardW, Glass.dp(this, 56));
        lp.rightMargin = gap;
        card.setLayoutParams(lp);
        card.setId(View.generateViewId());
        card.setFocusable(true);
        card.setFocusableInTouchMode(true);
        card.setBackground(cardGlass(entry, false));
        card.setPadding(Glass.dp(this, 12), Glass.dp(this, 6),
                Glass.dp(this, 12), Glass.dp(this, 6));
        card.setClipChildren(false);

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(entry.icon);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setFocusable(false);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
                Glass.dp(this, 36), Glass.dp(this, 36));
        iconLp.rightMargin = Glass.dp(this, 10);
        icon.setLayoutParams(iconLp);
        card.addView(icon);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setFocusable(false);
        TextView label = new TextView(this);
        label.setText(entry.label);
        label.setTextSize(15);
        label.setTextColor(Color.WHITE);
        label.setTypeface(null, android.graphics.Typeface.BOLD);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setFocusable(false);
        texts.addView(label);
        TextView sub = new TextView(this);
        Long t = recentTimes.get(entry.pkg);
        sub.setText(t != null ? "Continuar · " + agoText(t) : "Continuar");
        sub.setTextSize(12);
        sub.setTextColor(0xB3FFFFFF);
        sub.setSingleLine(true);
        sub.setFocusable(false);
        texts.addView(sub);
        card.addView(texts);

        card.setTag(entry);
        card.setOnFocusChangeListener(focusListener(entry, recentsScroll, 3));
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchApp(entry.pkg);
            }
        });
        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                showAppMenu(entry, v);
                return true;
            }
        });
        return card;
    }

    // ------------------------------------------------- v1.1.0: menu generico

    /** Menu de vidro central focavel (contextual, timer etc.). */
    private void showMenu(String title, String[] labels, Runnable[] actions,
                          View returnFocus) {
        if (menuOverlay == null) {
            menuOverlay = new FrameLayout(this);
            menuOverlay.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            menuOverlay.setBackgroundColor(0xB3050710);
            menuOverlay.setVisibility(View.GONE);
            LinearLayout panel = new LinearLayout(this);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setBackground(Glass.liquidGlass(this, 28, Glass.FRIO));
            FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                    Math.round(screenW * 0.34f),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            panelLp.gravity = Gravity.CENTER;
            panel.setLayoutParams(panelLp);
            panel.setPadding(Glass.dp(this, 28), Glass.dp(this, 20),
                    Glass.dp(this, 28), Glass.dp(this, 20));
            menuTitleView = new TextView(this);
            menuTitleView.setTextSize(24);
            menuTitleView.setTextColor(Color.WHITE);
            menuTitleView.setTypeface(null, android.graphics.Typeface.BOLD);
            menuTitleView.setFocusable(false);
            menuTitleView.setPadding(0, 0, 0, Glass.dp(this, 14));
            panel.addView(menuTitleView);
            menuBox = new LinearLayout(this);
            menuBox.setOrientation(LinearLayout.VERTICAL);
            panel.addView(menuBox);
            menuOverlay.addView(panel);
            root.addView(menuOverlay);
        }
        menuReturnFocus = returnFocus;
        menuTitleView.setText(title);
        menuBox.removeAllViews();
        final List<View> items = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            final Runnable action = actions[i];
            TextView item = new TextView(this);
            item.setText(labels[i]);
            item.setTextSize(18);
            item.setTextColor(Color.WHITE);
            item.setFocusable(true);
            item.setFocusableInTouchMode(true);
            item.setId(View.generateViewId());
            item.setPadding(Glass.dp(this, 18), Glass.dp(this, 11),
                    Glass.dp(this, 18), Glass.dp(this, 11));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Glass.dp(this, 8);
            item.setLayoutParams(lp);
            item.setBackground(Glass.liquidGlass(this, 14, Glass.FRIO));
            item.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override
                public void onFocusChange(View v, boolean hasFocus) {
                    v.setBackground(hasFocus
                            ? Glass.liquidGlassFocused(MainActivity.this, 14, Glass.FRIO)
                            : Glass.liquidGlass(MainActivity.this, 14, Glass.FRIO));
                    v.setElevation(hasFocus ? Glass.dp(MainActivity.this, 6) : 0);
                }
            });
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    hideMenu();
                    if (action != null) action.run();
                }
            });
            menuBox.addView(item);
            items.add(item);
        }
        for (int i = 0; i < items.size(); i++) {
            View v = items.get(i);
            v.setNextFocusUpId(i == 0 ? v.getId() : items.get(i - 1).getId());
            v.setNextFocusDownId(i == items.size() - 1 ? v.getId()
                    : items.get(i + 1).getId());
            v.setNextFocusLeftId(v.getId());
            v.setNextFocusRightId(v.getId());
        }
        menuOverlay.setVisibility(View.VISIBLE);
        menuOverlay.bringToFront();
        if (!items.isEmpty()) {
            final View first = items.get(0);
            first.post(new Runnable() {
                @Override
                public void run() {
                    first.requestFocus();
                }
            });
        }
    }

    private void hideMenu() {
        if (menuOverlay != null) menuOverlay.setVisibility(View.GONE);
        if (menuReturnFocus != null) menuReturnFocus.requestFocus();
    }

    /** Menu segurando OK num app. */
    private void showAppMenu(final AppEntry entry, View from) {
        final boolean isFav = getFavorites().contains(entry.pkg);
        String[] labels = {
                "Abrir",
                isFav ? "Remover dos favoritos" : "Adicionar aos favoritos",
                "Limpar cache",
                "Informações do app",
                "Desinstalar",
                "Fechar",
        };
        Runnable[] actions = {
                new Runnable() {
                    @Override public void run() { launchApp(entry.pkg); }
                },
                new Runnable() {
                    @Override public void run() {
                        if (isFav) {
                            removeFavorite(entry.pkg);
                            Toast.makeText(MainActivity.this,
                                    R.string.remove_favorite, Toast.LENGTH_SHORT).show();
                        } else {
                            addFavorite(entry.pkg);
                            Toast.makeText(MainActivity.this,
                                    R.string.add_favorite, Toast.LENGTH_SHORT).show();
                        }
                        rebuildAndFocus(lastFocusRow, lastFocusIndex);
                    }
                },
                new Runnable() {
                    @Override public void run() { clearAppCache(entry); }
                },
                new Runnable() {
                    @Override public void run() {
                        try {
                            Intent i = new Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + entry.pkg));
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(i);
                        } catch (Exception e) {
                            Toast.makeText(MainActivity.this,
                                    R.string.cannot_open, Toast.LENGTH_SHORT).show();
                        }
                    }
                },
                new Runnable() {
                    @Override public void run() {
                        try {
                            Intent i = new Intent(Intent.ACTION_DELETE,
                                    Uri.parse("package:" + entry.pkg));
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(i);
                        } catch (Exception e) {
                            Toast.makeText(MainActivity.this,
                                    R.string.cannot_open, Toast.LENGTH_SHORT).show();
                        }
                    }
                },
                null,
        };
        showMenu(entry.label, labels, actions, from);
    }

    /** Limpar cache via API oculta (assinatura de plataforma). */
    private void clearAppCache(AppEntry entry) {
        boolean ok = false;
        try {
            Method m = PackageManager.class.getMethod(
                    "deleteApplicationCacheFiles", String.class,
                    Class.forName("android.content.pm.IPackageDataObserver"));
            m.invoke(getPackageManager(), entry.pkg, null);
            ok = true;
        } catch (Exception ignored) {
            ok = false;
        }
        Toast.makeText(this, ok ? "Cache de " + entry.label + " limpo"
                : "Não foi possível limpar o cache de " + entry.label,
                Toast.LENGTH_SHORT).show();
    }

    // ------------------------------------------------- v1.1.0: timer/tela

    private void showTimerMenu() {
        final boolean night = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean("night_mode", false);
        String timerLabel = timerDeadline > System.currentTimeMillis()
                ? "Timer ativo: faltam " + remainingText() + " (tocar p/ cancelar)"
                : "Timer para desligar";
        String[] labels = {
                timerLabel,
                "Desligar em 30 min",
                "Desligar em 60 min",
                "Desligar em 90 min",
                night ? "Modo noturno: desligar" : "Modo noturno: ligar",
                "Showcase: " + showcaseLabel(),
                "Fechar",
        };
        Runnable[] actions = {
                new Runnable() {
                    @Override public void run() {
                        if (timerDeadline > System.currentTimeMillis()) {
                            setTimer(0);
                            Toast.makeText(MainActivity.this,
                                    "Timer cancelado", Toast.LENGTH_SHORT).show();
                        }
                    }
                },
                new Runnable() {
                    @Override public void run() { setTimer(30); }
                },
                new Runnable() {
                    @Override public void run() { setTimer(60); }
                },
                new Runnable() {
                    @Override public void run() { setTimer(90); }
                },
                new Runnable() {
                    @Override public void run() {
                        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                                .putBoolean("night_mode", !night).apply();
                        applyNightMode();
                    }
                },
                new Runnable() {
                    @Override public void run() { cycleShowcase(); }
                },
                null,
        };
        View from = dockItems.isEmpty() ? null
                : dockItems.get(Math.min(5, dockItems.size() - 1));
        showMenu("Timer e tela", labels, actions, from);
    }

    private String showcaseLabel() {
        if (showcaseIntervalMs <= 0) return "parado (tocar p/ mudar)";
        return "troca a cada " + (showcaseIntervalMs / 1000) + " s (tocar p/ mudar)";
    }

    private void cycleShowcase() {
        long[] options = {18_000, 10_000, 30_000, 0};
        long next = options[0];
        for (int i = 0; i < options.length; i++) {
            if (options[i] == showcaseIntervalMs) {
                next = options[(i + 1) % options.length];
                break;
            }
        }
        showcaseIntervalMs = next;
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong("showcase_interval", next).apply();
        stopShowcase();
        if (next > 0) startShowcase();
        Toast.makeText(this, "Showcase: " + showcaseLabel(),
                Toast.LENGTH_SHORT).show();
    }

    private void applyNightMode() {
        boolean night = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean("night_mode", false);
        if (nightView != null) {
            nightView.setVisibility(night ? View.VISIBLE : View.GONE);
            if (night) nightView.bringToFront();
        }
    }

    private void setTimer(int minutes) {
        timerWarned = false;
        timerDeadline = minutes <= 0 ? 0
                : System.currentTimeMillis() + minutes * 60_000L;
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong("timer_deadline", timerDeadline).apply();
        if (minutes > 0) {
            Toast.makeText(this, "O projetor vai desligar em " + minutes + " min",
                    Toast.LENGTH_SHORT).show();
        }
        updateTimerChip();
    }

    private String remainingText() {
        long left = Math.max(0, timerDeadline - System.currentTimeMillis());
        long min = left / 60_000;
        long sec = (left % 60_000) / 1000;
        return min + ":" + (sec < 10 ? "0" : "") + sec;
    }

    private void updateTimerChip() {
        if (timerChipView == null) return;
        if (timerDeadline > System.currentTimeMillis()) {
            timerChipView.setText("Timer " + remainingText());
            timerChipView.setVisibility(View.VISIBLE);
        } else {
            timerChipView.setVisibility(View.GONE);
        }
    }

    /** Roda sempre (mesmo com outro app na frente, se o processo viver). */
    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            try {
                if (timerDeadline > 0) {
                    long left = timerDeadline - System.currentTimeMillis();
                    updateTimerChip();
                    if (left <= 60_000 && left > 0 && !timerWarned) {
                        timerWarned = true;
                        Toast.makeText(MainActivity.this,
                                "O projetor vai desligar em 1 min — abra o Timer "
                                        + "na Lil TV para cancelar",
                                Toast.LENGTH_LONG).show();
                    }
                    if (left <= 0) {
                        timerDeadline = 0;
                        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                                .putLong("timer_deadline", 0).apply();
                        updateTimerChip();
                        sleepProjector();
                    }
                }
            } catch (Exception ignored) {
            }
            handler.postDelayed(timerRunnable, 1000);
        }
    };

    /** Dorme/desliga de verdade se a assinatura de plataforma permitir. */
    private void sleepProjector() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            Method goToSleep = PowerManager.class.getMethod("goToSleep", long.class);
            goToSleep.invoke(pm, android.os.SystemClock.uptimeMillis());
            return;
        } catch (Exception ignored) {
        }
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            Method shutdown = PowerManager.class.getMethod(
                    "shutdown", boolean.class, String.class, boolean.class);
            shutdown.invoke(pm, false, null, false);
            return;
        } catch (Exception ignored) {
        }
        // Ultimo recurso: tela preta + aviso (documentado no relatorio).
        if (nightView != null) {
            nightView.setBackgroundColor(0xFF000000);
            nightView.setVisibility(View.VISIBLE);
            nightView.bringToFront();
        }
        Toast.makeText(this, "Timer acabou (não consegui desligar o projetor)",
                Toast.LENGTH_LONG).show();
    }

    // ------------------------------------------------- v1.1.0: clima

    private final Runnable weatherRunnable = new Runnable() {
        @Override
        public void run() {
            fetchWeather();
            handler.postDelayed(weatherRunnable, 30 * 60_000);
        }
    };

    /** Clima de Sao Luis via Open-Meteo (sem chave), cache em prefs. */
    private void fetchWeather() {
        // Cache primeiro: aparece na hora, mesmo sem internet.
        String cached = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("weather_text", null);
        if (cached != null && weatherView != null) {
            weatherView.setText(cached);
            weatherView.setVisibility(View.VISIBLE);
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    URL url = new URL("https://api.open-meteo.com/v1/forecast"
                            + "?latitude=-2.53&longitude=-44.30"
                            + "&current=temperature_2m,weather_code"
                            + "&timezone=America%2FFortaleza");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(6000);
                    conn.setReadTimeout(6000);
                    BufferedReader r = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                    r.close();
                    String json = sb.toString();
                    java.util.regex.Matcher m = java.util.regex.Pattern
                            .compile("\"temperature_2m\":\\s*([0-9.]+)").matcher(json);
                    java.util.regex.Matcher c = java.util.regex.Pattern
                            .compile("\"weather_code\":\\s*([0-9]+)").matcher(json);
                    if (!m.find()) return;
                    int temp = Math.round(Float.parseFloat(m.group(1)));
                    int code = c.find() ? Integer.parseInt(c.group(1)) : -1;
                    String cond = code == 0 ? "céu limpo"
                            : code <= 3 ? "nublado"
                            : code <= 48 ? "neblina"
                            : code <= 67 ? "chuva"
                            : code <= 82 ? "pancadas de chuva"
                            : code >= 95 ? "tempestade" : "";
                    final String text = "São Luís " + temp + "°C"
                            + (cond.isEmpty() ? "" : " · " + cond);
                    getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                            .putString("weather_text", text).apply();
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (weatherView != null) {
                                weatherView.setText(text);
                                weatherView.setVisibility(View.VISIBLE);
                            }
                        }
                    });
                } catch (Exception ignored) {
                    // Sem internet: fica o cache ou some, sem quebrar.
                }
            }
        }).start();
    }

    // ------------------------------------------------- v1.1.0: busca

    private void showSearch() {
        if (searchOverlay == null) {
            searchOverlay = buildSearch();
            root.addView(searchOverlay);
        }
        searchOverlay.setVisibility(View.VISIBLE);
        searchOverlay.bringToFront();
        updateSearch();
        if (searchFirstKey != null) {
            searchFirstKey.post(new Runnable() {
                @Override
                public void run() {
                    searchFirstKey.requestFocus();
                }
            });
        }
    }

    private void hideSearch() {
        if (searchOverlay != null) searchOverlay.setVisibility(View.GONE);
        if (!dockItems.isEmpty()) dockItems.get(0).requestFocus();
    }

    private FrameLayout buildSearch() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        overlay.setBackgroundColor(0xE6050710);
        overlay.setVisibility(View.GONE);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(Glass.liquidGlass(this, 28, Glass.FRIO));
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                Math.round(screenW * 0.9f), Math.round(screenH * 0.88f));
        panelLp.gravity = Gravity.CENTER;
        panel.setLayoutParams(panelLp);
        panel.setPadding(Glass.dp(this, 36), Glass.dp(this, 22),
                Glass.dp(this, 36), Glass.dp(this, 22));
        overlay.addView(panel);

        TextView title = new TextView(this);
        title.setText("Buscar");
        title.setTextSize(32);
        title.setTextColor(Color.WHITE);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setFocusable(false);
        panel.addView(title);

        searchQueryView = new TextView(this);
        searchQueryView.setTextSize(26);
        searchQueryView.setTextColor(0xFF7DD3FC);
        searchQueryView.setTypeface(null, android.graphics.Typeface.BOLD);
        searchQueryView.setSingleLine(true);
        searchQueryView.setEllipsize(TextUtils.TruncateAt.START);
        searchQueryView.setFocusable(false);
        searchQueryView.setPadding(Glass.dp(this, 18), Glass.dp(this, 10),
                Glass.dp(this, 18), Glass.dp(this, 10));
        searchQueryView.setBackground(Glass.liquidGlass(this, 14, Glass.NEUTRO));
        LinearLayout.LayoutParams qLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        qLp.topMargin = Glass.dp(this, 12);
        qLp.bottomMargin = Glass.dp(this, 16);
        searchQueryView.setLayoutParams(qLp);
        panel.addView(searchQueryView);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL);
        body.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        panel.addView(body);

        // Teclado na tela (D-pad) — tambem aceita o teclado do celular.
        LinearLayout keyboard = new LinearLayout(this);
        keyboard.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams kbLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1.15f);
        kbLp.rightMargin = Glass.dp(this, 32);
        keyboard.setLayoutParams(kbLp);
        body.addView(keyboard);

        String[] rows = {"1234567890", "QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM"};
        List<List<View>> grid = new ArrayList<>();
        for (String rowText : rows) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            List<View> rowViews = new ArrayList<>();
            for (int i = 0; i < rowText.length(); i++) {
                final char ch = rowText.charAt(i);
                View key = searchKey(String.valueOf(ch), new Runnable() {
                    @Override public void run() {
                        searchQuery.append(ch);
                        updateSearch();
                    }
                });
                row.addView(key);
                rowViews.add(key);
                searchKeys.add(key);
            }
            if (rowText.startsWith("Z")) {
                View del = searchKey("⌫", new Runnable() {
                    @Override public void run() {
                        if (searchQuery.length() > 0) {
                            searchQuery.deleteCharAt(searchQuery.length() - 1);
                            updateSearch();
                        }
                    }
                });
                row.addView(del);
                rowViews.add(del);
                searchKeys.add(del);
            }
            keyboard.addView(row);
            grid.add(rowViews);
        }
        // Linha de acoes do teclado.
        LinearLayout actionsRow = new LinearLayout(this);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        actionsRow.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        List<View> actionViews = new ArrayList<>();
        View space = searchKey("Espaço", new Runnable() {
            @Override public void run() {
                searchQuery.append(' ');
                updateSearch();
            }
        });
        View clear = searchKey("Limpar", new Runnable() {
            @Override public void run() {
                searchQuery.setLength(0);
                updateSearch();
            }
        });
        View close = searchKey("Fechar", new Runnable() {
            @Override public void run() { hideSearch(); }
        });
        actionsRow.addView(space);
        actionsRow.addView(clear);
        actionsRow.addView(close);
        actionViews.add(space);
        actionViews.add(clear);
        actionViews.add(close);
        searchKeys.add(space);
        searchKeys.add(clear);
        searchKeys.add(close);
        keyboard.addView(actionsRow);
        grid.add(actionViews);
        searchFirstKey = grid.get(0).get(0);

        // Fiacao do teclado: grade explicita, direita da ultima coluna
        // vai para os resultados (atualizado em updateSearch).
        for (int r = 0; r < grid.size(); r++) {
            List<View> row = grid.get(r);
            for (int i = 0; i < row.size(); i++) {
                View v = row.get(i);
                v.setNextFocusLeftId(i == 0 ? v.getId() : row.get(i - 1).getId());
                if (i < row.size() - 1) v.setNextFocusRightId(row.get(i + 1).getId());
                if (r == 0) {
                    v.setNextFocusUpId(v.getId());
                } else {
                    List<View> above = grid.get(r - 1);
                    v.setNextFocusUpId(above.get(Math.min(i, above.size() - 1)).getId());
                }
                if (r == grid.size() - 1) {
                    v.setNextFocusDownId(v.getId());
                } else {
                    List<View> below = grid.get(r + 1);
                    v.setNextFocusDownId(below.get(Math.min(i, below.size() - 1)).getId());
                }
            }
        }

        // Resultados: apps filtrados + buscar o termo fora.
        ScrollView resultsScroll = new ScrollView(this);
        resultsScroll.setFocusable(false);
        resultsScroll.setVerticalScrollBarEnabled(true);
        resultsScroll.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        searchResultsBox = new LinearLayout(this);
        searchResultsBox.setOrientation(LinearLayout.VERTICAL);
        searchResultsBox.setPadding(0, Glass.dp(this, 4), Glass.dp(this, 14),
                Glass.dp(this, 4));
        resultsScroll.addView(searchResultsBox, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        body.addView(resultsScroll);

        TextView hint = new TextView(this);
        hint.setText("Dica: também dá para digitar pelo teclado do Lil Controller. "
                + "A busca dentro de cada app depende do app; o YouTube abre já buscando.");
        hint.setTextSize(14);
        hint.setTextColor(0x99FFFFFF);
        hint.setFocusable(false);
        hint.setPadding(0, Glass.dp(this, 12), 0, 0);
        panel.addView(hint);

        return overlay;
    }

    private View searchKey(String label, final Runnable action) {
        TextView key = new TextView(this);
        key.setText(label);
        key.setTextSize(label.length() > 1 ? 17 : 22);
        key.setTextColor(Color.WHITE);
        key.setTypeface(null, android.graphics.Typeface.BOLD);
        key.setGravity(Gravity.CENTER);
        key.setFocusable(true);
        key.setFocusableInTouchMode(true);
        key.setId(View.generateViewId());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.rightMargin = Glass.dp(this, 6);
        lp.bottomMargin = Glass.dp(this, 6);
        key.setLayoutParams(lp);
        key.setBackground(Glass.liquidGlass(this, 12, Glass.FRIO));
        key.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.setBackground(hasFocus
                        ? Glass.liquidGlassFocused(MainActivity.this, 12, Glass.FRIO)
                        : Glass.liquidGlass(MainActivity.this, 12, Glass.FRIO));
                v.setElevation(hasFocus ? Glass.dp(MainActivity.this, 6) : 0);
            }
        });
        key.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });
        return key;
    }

    private String normalize(String s) {
        String n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private void updateSearch() {
        String q = searchQuery.toString();
        searchQueryView.setText(q.isEmpty() ? "Digite para buscar…" : q + "▌");
        searchResultsBox.removeAllViews();
        final List<View> results = new ArrayList<>();
        String nq = normalize(q.trim());
        int shown = 0;
        for (final AppEntry e : allApps) {
            if (!nq.isEmpty() && !normalize(e.label).contains(nq)) continue;
            if (shown >= 8) break;
            shown++;
            TextView item = searchResultItem(e.label, new Runnable() {
                @Override public void run() {
                    hideSearch();
                    launchApp(e.pkg);
                }
            });
            searchResultsBox.addView(item);
            results.add(item);
        }
        if (!q.trim().isEmpty()) {
            final String term = q.trim();
            TextView yt = searchResultItem("▶  Buscar no YouTube: " + term,
                    new Runnable() {
                        @Override public void run() { searchOnYouTube(term); }
                    });
            searchResultsBox.addView(yt);
            results.add(yt);
            TextView store = searchResultItem("Buscar na Play Store: " + term,
                    new Runnable() {
                        @Override public void run() {
                            try {
                                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(
                                        "market://search?q=" + URLEncoder.encode(term, "UTF-8")));
                                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(i);
                            } catch (Exception ex) {
                                Toast.makeText(MainActivity.this,
                                        R.string.cannot_open, Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
            searchResultsBox.addView(store);
            results.add(store);
        }
        // Fiacao dos resultados + ponte teclado -> resultados.
        for (int i = 0; i < results.size(); i++) {
            View v = results.get(i);
            v.setNextFocusUpId(i == 0 ? v.getId() : results.get(i - 1).getId());
            v.setNextFocusDownId(i == results.size() - 1 ? v.getId()
                    : results.get(i + 1).getId());
            v.setNextFocusRightId(v.getId());
            if (searchFirstKey != null) v.setNextFocusLeftId(searchFirstKey.getId());
        }
        if (!results.isEmpty()) {
            // Ultima coluna de cada linha do teclado aponta p/ resultados.
            for (View key : searchKeys) {
                // So redireciona quem ja apontava para si mesmo na direita
                // (fim de linha) ou para um resultado antigo.
                int right = key.getNextFocusRightId();
                if (right == View.NO_ID || right == key.getId()
                        || searchResultsBox.findViewById(right) == null
                        && !isSearchKey(right)) {
                    key.setNextFocusRightId(results.get(0).getId());
                }
            }
        }
    }

    private boolean isSearchKey(int id) {
        for (View k : searchKeys) if (k.getId() == id) return true;
        return false;
    }

    private TextView searchResultItem(String label, final Runnable action) {
        TextView item = new TextView(this);
        item.setText(label);
        item.setTextSize(19);
        item.setTextColor(Color.WHITE);
        item.setSingleLine(true);
        item.setEllipsize(TextUtils.TruncateAt.END);
        item.setFocusable(true);
        item.setFocusableInTouchMode(true);
        item.setId(View.generateViewId());
        item.setPadding(Glass.dp(this, 18), Glass.dp(this, 12),
                Glass.dp(this, 18), Glass.dp(this, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Glass.dp(this, 8);
        item.setLayoutParams(lp);
        item.setBackground(Glass.liquidGlass(this, 14, Glass.FRIO));
        item.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.setBackground(hasFocus
                        ? Glass.liquidGlassFocused(MainActivity.this, 14, Glass.FRIO)
                        : Glass.liquidGlass(MainActivity.this, 14, Glass.FRIO));
                v.setElevation(hasFocus ? Glass.dp(MainActivity.this, 6) : 0);
            }
        });
        item.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });
        return item;
    }

    private void searchOnYouTube(String term) {
        try {
            String url = "https://www.youtube.com/results?search_query="
                    + URLEncoder.encode(term, "UTF-8");
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            // SmartTube/YouTube TV abrem ja na busca; senao, navegador.
            if (launchIntent("org.smarttube.stable") != null) {
                i.setPackage("org.smarttube.stable");
            } else if (launchIntent("com.google.android.youtube.tv") != null) {
                i.setPackage("com.google.android.youtube.tv");
            }
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show();
        }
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
            hwTemp.setTextColor(temp > 85 ? 0xFFF87171 : 0xCCFFFFFF);
            if (temp > 85 && System.currentTimeMillis() - lastTempWarn > 5 * 60_000) {
                lastTempWarn = System.currentTimeMillis();
                tempBanner.setText("Temperatura alta: " + temp
                        + "°C — considere pausar ou ventilar o projetor");
                tempBanner.setVisibility(View.VISIBLE);
                tempBanner.bringToFront();
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        tempBanner.setVisibility(View.GONE);
                    }
                }, 8000);
            }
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
