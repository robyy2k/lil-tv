package com.lilgoat.tvlauncher;

import android.animation.ValueAnimator;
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
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Lil TV — launcher do projetor HY320 (Android 11, 1920x1080, D-pad).
 *
 * v1.2.0 — redesign:
 *  - Home limpa: so os Favoritos (+ Showcase, clima, relogio, hardware).
 *    Sem dock e sem fileiras de Apps/Recentes na home.
 *  - Menu lateral escondido a esquerda: abre com D-pad para a esquerda a
 *    partir do primeiro item da tela (ou tecla MENU), fecha com direita/
 *    VOLTAR. Itens: Inicio, Buscar, Recentes, Apps, Timer e tela,
 *    Lil Controller, Skins, Ajustes. Deslize leve de 220 ms.
 *  - Recentes e Apps viraram telas de
 *    grade (6 colunas) acessadas pelo menu lateral, com o menu contextual
 *    de segurar OK funcionando igual.
 *  - Skins (Skin.java): "Liquid Glass" (visual original), "Letreiro
 *    Neon" (cinema de rua retro) e "Cinema" (v1.3.0, variante
 *    "Posteres" aprovada: editorial preto/vermelho, SEM showcase,
 *    titulo "Cinema." e so os tres streamings — Nuvio, Crunchyroll e
 *    YouCine — como posteres verticais numerados, com animacao suave
 *    de foco ao navegar para os lados). Troca em Skins no
 *    menu lateral (ou em Ajustes), persiste em
 *    SharedPreferences e recria a Activity.
 *  - Icones (AppIcons.java): o icone ORIGINAL de cada app, com recorte
 *    arredondado, respiro uniforme e moldura/fundo discreto na paleta
 *    da skin — identidade do app preservada.
 *
 * Foco: fiacao explicita, SEM escala no foco (neste aparelho a escala de
 * View nao e aplicada na vertical e cortava o anel — ver historico da
 * v1.0.10). O foco e borda/anel + elevacao, nas duas skins.
 */
public class MainActivity extends Activity {

    private static final String PREFS = "lil_tv";
    private static final String KEY_FAVS = "favs";
    private static final String KEY_SKIN = "skin";
    private static final String WALLPAPER = "/sdcard/Download/porsche-wallhaven.png";
    private static final int REQ_STORAGE = 1;
    private static final long TICK_MS = 3_000;
    private static final long NET_INTERVAL_MS = 60_000;
    private static final int COLS = 6;

    // Telas.
    private static final int SCREEN_HOME = 0;
    private static final int SCREEN_APPS = 1;
    private static final int SCREEN_RECENTS = 3;
    /** Fileira Recentes na home (Liquid Glass/Neon), p/ foco/restaurar. */
    private static final int ROW_HOME_RECENTS = 4;

    private static final String SHOWCASE_DIR = "/sdcard/LilTV/showcase/";
    private static final long SHOWCASE_INTERVAL_MS = 18_000;
    private static final long SHOWCASE_FADE_MS = 900;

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

    /** Skin Cinema: a home mostra SOMENTE estes tres apps de streaming. */
    private static final String[][] CINEMA_STREAMING = {
            {"com.nuvio.app", "Nuvio", "Sua biblioteca de filmes e séries"},
            {"com.crunchyroll.crunchyroid", "Crunchyroll",
                    "Anime, do clássico ao lançamento"},
            {"com.world.youcinetv", "YouCine",
                    "Catálogo completo pra maratonar"},
    };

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

    private int screenW;
    private int screenH;
    private int sideMargin;
    private int cardW;
    private int cardH;
    private int gridCardW;
    private int gridCardH;
    private int sidePanelW;
    private int gap;
    private int currentScreen = SCREEN_HOME;

    private FrameLayout root;
    private ImageView bgView;
    private ImageView showcaseA;
    private ImageView showcaseB;
    private Bitmap showcaseBmpA;
    private Bitmap showcaseBmpB;
    private boolean showcaseFrontIsA = true;
    private TextView showcaseTitle;
    private TextView showcaseSummary;
    private TextView showcaseEyebrow;
    private final List<String> showcaseFiles = new ArrayList<>();
    private int showcaseIndex = -1;
    private boolean showcaseRunning = false;
    private long showcaseIntervalMs = SHOWCASE_INTERVAL_MS;

    private TextView dateView;
    private ImageView wifiIcon;
    private ImageView btIcon;
    private TextView weatherView;
    private TextView timerChipView;
    private TextView hwTemp;
    private TextView hwCpu;
    private TextView hwRam;
    private TextView hwEspaco;
    private TextView hwNet;
    private View nightView;
    private TextView tempBanner;
    private long lastTempWarn = 0;
    private long timerDeadline = 0;
    private boolean timerWarned = false;

    // Telas e fileiras/grades.
    private View homeScreen;
    private View appsScreen;
    private View recentsScreen;
    private HorizontalScrollView favScroll;
    private View recentHomeSection;
    private HorizontalScrollView recentHomeScroll;
    private LinearLayout recentHomeRow;
    private final List<View> homeRecentViews = new ArrayList<>();
    private final Map<View, ValueAnimator> cinemaAnimators = new HashMap<>();
    private final Map<View, Object[]> cinemaHolders = new HashMap<>();
    private LinearLayout favRow;
    private FrameLayout cinemaPosterRow;
    private View cinemaTitleBlock;
    private int cinemaFocusIndex = 1;
    private LinearLayout appsGrid;
    private LinearLayout recentsGrid;
    private ScrollView appsScrollView;
    private ScrollView recentsScrollView;
    private TextView appsSubtitle;
    private TextView recentsSubtitle;
    private final List<View> favViews = new ArrayList<>();
    private final List<View> appsViews = new ArrayList<>();
    private final List<View> recentsViews = new ArrayList<>();
    /** Views da primeira coluna: esquerda nelas abre o menu lateral. */
    private final List<View> leftEdgeViews = new ArrayList<>();

    // Menu lateral.
    private FrameLayout sideMenu;
    private View sideHandle;
    private final List<View> sideMenuItems = new ArrayList<>();
    private boolean sideMenuOpen = false;
    private View preMenuFocus;

    // Overlays.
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
    private FrameLayout tutorialOverlay;
    private View tutorialCloseBtn;
    private View tutorialFirstStep;
    private ScrollView tutorialScroll;
    private View overlayReturnFocus;

    private List<AppEntry> allApps = new ArrayList<>();
    private Map<String, Long> recentTimes = new HashMap<>();
    private final Hardware hw = new Hardware();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String netText = "—";
    private long lastNetTest = 0;
    private boolean netRunning = false;

    // Ultimo foco por tela (restaurar apos buildRows/onResume/recreate).
    private int lastFocusRow = SCREEN_HOME;
    private int lastFocusIndex = 0;
    private String lastFocusPkg = null;
    private boolean focusRestored = false;
    private boolean rebuilding = false;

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
        cardW = (screenW - 2 * sideMargin - 5 * gap) / COLS;
        cardH = cardW * 9 / 16;
        // Grade: desconta tambem o padding lateral da grade (20dp x2),
        // senao a ultima coluna corta na borda (sem rolagem horizontal).
        gridCardW = (screenW - 2 * sideMargin - 2 * Glass.dp(this, 20)
                - 5 * gap) / COLS;
        gridCardH = gridCardW * 9 / 16;
        sidePanelW = Math.round(screenW * 0.28f);

        SharedPreferences prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Skin.setCurrent(prefs.getInt(KEY_SKIN, Skin.GLASS));
        showcaseIntervalMs = prefs.getLong("showcase_interval", SHOWCASE_INTERVAL_MS);
        timerDeadline = prefs.getLong("timer_deadline", 0);
        if (timerDeadline <= System.currentTimeMillis()) timerDeadline = 0;
        if (savedInstanceState != null) {
            currentScreen = savedInstanceState.getInt("screen", SCREEN_HOME);
            lastFocusRow = currentScreen;
        }
        buildUi();
        applyNightMode();
        loadWallpaper();
        fetchWeather();
        handler.postDelayed(weatherRunnable, 30 * 60_000);
        handler.post(timerRunnable);
        buildRows();
        showScreen(currentScreen, false);
        requestStoragePermission();
        handler.post(tickRunnable);
        initShowcase();
        restoreFocus();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("screen", currentScreen);
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildRows();
        handler.removeCallbacks(tickRunnable);
        handler.post(tickRunnable);
        startShowcase();
        if (!sideMenuOpen && !anyOverlayOpen()) restoreFocus();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && !sideMenuOpen && !anyOverlayOpen()) restoreFocus();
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

    private boolean anyOverlayOpen() {
        return (searchOverlay != null && searchOverlay.getVisibility() == View.VISIBLE)
                || (menuOverlay != null && menuOverlay.getVisibility() == View.VISIBLE)
                || (tutorialOverlay != null
                        && tutorialOverlay.getVisibility() == View.VISIBLE);
    }

    /**
     * D-pad: esquerda na primeira coluna abre o menu lateral; direita (ou
     * esquerda) com o menu aberto fecha; tecla MENU abre de qualquer tela.
     * Na busca, letras do teclado fisico/Lil Controller digitam.
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            int code = event.getKeyCode();
            if (searchOverlay != null
                    && searchOverlay.getVisibility() == View.VISIBLE) {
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
            } else if (!anyOverlayOpen()) {
                if (sideMenuOpen) {
                    if (code == KeyEvent.KEYCODE_DPAD_RIGHT
                            || code == KeyEvent.KEYCODE_DPAD_LEFT) {
                        closeSideMenu(true);
                        return true;
                    }
                } else if (code == KeyEvent.KEYCODE_MENU
                        || (Skin.isCinema() && currentScreen == SCREEN_HOME
                        && (code == KeyEvent.KEYCODE_DPAD_UP
                        || code == KeyEvent.KEYCODE_DPAD_DOWN))) {
                    // Cinema: ◀▶ sao do carrossel; menu abre com ▲/▼
                    // ou tecla MENU (dica "▲ MENU" no rodape).
                    openSideMenu();
                    return true;
                } else if (code == KeyEvent.KEYCODE_DPAD_LEFT) {
                    View focused = getCurrentFocus();
                    // Home Cinema: ◀▶ em loop infinito entre os posteres;
                    // o menu lateral abre pela tecla MENU.
                    boolean cinemaHome = Skin.isCinema()
                            && currentScreen == SCREEN_HOME;
                    if (!cinemaHome && focused != null
                            && leftEdgeViews.contains(focused)) {
                        openSideMenu();
                        return true;
                    }
                }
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
        if (sideMenuOpen) {
            closeSideMenu(true);
            return;
        }
        if (currentScreen != SCREEN_HOME) {
            showScreen(SCREEN_HOME, true);
            focusFirstOf(SCREEN_HOME);
            return;
        }
        // Home do launcher: VOLTAR nao sai para lugar nenhum.
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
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
        root.setClipChildren(false);

        bgView = new ImageView(this);
        bgView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bgView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(bgView);

        if (Skin.isCinema()) {
            // Cinema "Posteres": fundo preto com glow vermelho + grao,
            // SEM showcase/filmes girando e sem imagem de fundo.
            root.setBackgroundColor(Color.BLACK);
            bgView.setVisibility(View.GONE);
            View backdrop = new View(this);
            backdrop.setBackground(Skin.cinemaBackdrop(this));
            backdrop.setFocusable(false);
            backdrop.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            root.addView(backdrop);
            // Views do showcase existem (outros fluxos as referenciam),
            // mas ficam fora de cena nesta skin.
            showcaseA = new ImageView(this);
            showcaseA.setVisibility(View.GONE);
            root.addView(showcaseA);
            showcaseB = new ImageView(this);
            showcaseB.setVisibility(View.GONE);
            root.addView(showcaseB);
        } else {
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

            // Scrims de legibilidade (topo e base), sem apagar a imagem.
            View topScrim = new View(this);
            topScrim.setBackground(new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{Skin.isNeon() ? 0xB3070510 : 0x8C000000, 0x00000000}));
            FrameLayout.LayoutParams topLp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.round(screenH * 0.24f));
            topLp.gravity = Gravity.TOP;
            topScrim.setLayoutParams(topLp);
            root.addView(topScrim);
            View bottomScrim = new View(this);
            bottomScrim.setBackground(new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{0x00000000, Skin.isNeon() ? 0xD9070510 : 0xA6000000}));
            FrameLayout.LayoutParams botLp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.round(screenH * 0.52f));
            botLp.gravity = Gravity.BOTTOM;
            bottomScrim.setLayoutParams(botLp);
            root.addView(bottomScrim);

            // Scanlines do Letreiro Neon sobre o showcase (estatico, barato).
            Drawable scan = Skin.scanlines();
            if (scan != null) {
                View scanView = new View(this);
                scanView.setBackground(scan);
                scanView.setFocusable(false);
                scanView.setLayoutParams(new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT));
                root.addView(scanView);
            }
        }

        homeScreen = buildHomeScreen();
        root.addView(homeScreen);
        appsScreen = buildGridScreen(SCREEN_APPS);
        root.addView(appsScreen);
        recentsScreen = buildGridScreen(SCREEN_RECENTS);
        root.addView(recentsScreen);

        sideHandle = buildSideHandle();
        if (Skin.isCinema()) sideHandle.setVisibility(View.GONE);
        root.addView(sideHandle);
        sideMenu = buildSideMenu();
        root.addView(sideMenu);

        nightView = new View(this);
        nightView.setBackgroundColor(0x59000000);
        nightView.setFocusable(false);
        nightView.setVisibility(View.GONE);
        nightView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(nightView);

        tempBanner = new TextView(this);
        tempBanner.setTextSize(16);
        tempBanner.setTextColor(Skin.textPrimary());
        tempBanner.setTypeface(Skin.bodyTypeface(true));
        tempBanner.setGravity(Gravity.CENTER);
        tempBanner.setFocusable(false);
        tempBanner.setVisibility(View.GONE);
        tempBanner.setBackground(Skin.panel(this, 16, true));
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
     * Home da skin Cinema — variante "Posteres" aprovada pelo Roberth
     * (cinema-previa-a.png): editorial a esquerda, eyebrow "SESSAO
     * PRIVADA", titulo "Cinema." extra-light com ponto vermelho,
     * subtitulo curto e somente os tres posteres verticais numerados.
     * Sem showcase, sem filmes girando. Relogio/clima discretos no topo,
     * linha de luz sob os posteres, "◀ MENU" / "OK ABRIR" nos cantos.
     */
    private View buildCinemaHome() {
        FrameLayout content = new FrameLayout(this);
        content.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        content.setClipChildren(false);

        // Marca discreta no topo esquerdo: "LIL TV • CINEMA".
        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.HORIZONTAL);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        brand.setFocusable(false);
        FrameLayout.LayoutParams brandLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        brandLp.leftMargin = Math.round(screenW * 0.050f);
        brandLp.topMargin = Math.round(screenH * 0.052f);
        brand.setLayoutParams(brandLp);
        TextView brandA = cinemaText("LIL TV", 10, 0xFFF5E9E2, true, 0.34f);
        brand.addView(brandA);
        TextView brandDot = cinemaText(" • ", 10, Skin.CINEMA_RED_BRIGHT, true, 0f);
        brand.addView(brandDot);
        TextView brandB = cinemaText("CINEMA", 10,
                withAlphaCinema(Skin.CINEMA_TEXT, 150), false, 0.34f);
        brand.addView(brandB);
        content.addView(brand);

        // Topo direito: clima + timer + relogio (wifi/bt fora de cena).
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setFocusable(false);
        FrameLayout.LayoutParams chipLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipLp.gravity = Gravity.TOP | Gravity.RIGHT;
        chipLp.rightMargin = Math.round(screenW * 0.050f);
        chipLp.topMargin = Math.round(screenH * 0.040f);
        chip.setLayoutParams(chipLp);
        weatherView = cinemaText("", 10,
                withAlphaCinema(Skin.CINEMA_TEXT, 165), false, 0.22f);
        weatherView.setVisibility(View.GONE);
        weatherView.setPadding(0, 0, Glass.dp(this, 26), 0);
        chip.addView(weatherView);
        timerChipView = chipText(13, 0xFFFBBF24, true);
        timerChipView.setVisibility(View.GONE);
        chip.addView(timerChipView);
        dateView = chipText(13, Skin.textSecondary(), false);
        dateView.setVisibility(View.GONE);
        chip.addView(dateView);
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("HH:mm");
        clock.setFormat24Hour("HH:mm");
        clock.setTextSize(20);
        clock.setTextColor(0xFFF5E9E2);
        clock.setTypeface(Skin.cinemaLightTypeface());
        clock.setFocusable(false);
        chip.addView(clock);
        wifiIcon = new ImageView(this);
        wifiIcon.setImageResource(R.drawable.ic_wifi);
        wifiIcon.setVisibility(View.GONE);
        chip.addView(wifiIcon);
        btIcon = new ImageView(this);
        btIcon.setImageResource(R.drawable.ic_bluetooth);
        btIcon.setVisibility(View.GONE);
        chip.addView(btIcon);
        content.addView(chip);

        // Bloco editorial: eyebrow + titulo + subtitulo (parallax leve).
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setFocusable(false);
        titles.setClipChildren(false);
        FrameLayout.LayoutParams titlesLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titlesLp.leftMargin = Math.round(screenW * 0.073f);
        titlesLp.topMargin = Math.round(screenH * 0.132f);
        titles.setLayoutParams(titlesLp);
        TextView eyebrow = cinemaText("SESSÃO PRIVADA", 9,
                Skin.CINEMA_RED_BRIGHT, true, 0.46f);
        titles.addView(eyebrow);
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.BOTTOM);
        titleRow.setFocusable(false);
        titleRow.setClipChildren(false);
        TextView title = new TextView(this);
        title.setText("Cinema");
        title.setTextSize(46);
        title.setTextColor(0xFFF7F2EC);
        title.setTypeface(Skin.cinemaLightTypeface());
        title.setIncludeFontPadding(false);
        title.setFocusable(false);
        titleRow.addView(title);
        View dot = new View(this);
        int dotSize = Math.round(screenH * 0.016f);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dotSize, dotSize);
        dotLp.leftMargin = Math.round(screenW * 0.008f);
        dotLp.bottomMargin = Math.round(screenH * 0.016f);
        dot.setLayoutParams(dotLp);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(Skin.CINEMA_RED_BRIGHT);
        dot.setBackground(dotBg);
        dot.setFocusable(false);
        titleRow.addView(dot);
        LinearLayout.LayoutParams titleRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleRowLp.topMargin = Math.round(screenH * 0.012f);
        titleRow.setLayoutParams(titleRowLp);
        titles.addView(titleRow);
        TextView subtitle = new TextView(this);
        subtitle.setText("Três streamings. Nada além disso.");
        subtitle.setTextSize(13);
        subtitle.setTextColor(withAlphaCinema(Skin.CINEMA_TEXT, 175));
        subtitle.setTypeface(Skin.cinemaLightTypeface());
        subtitle.setFocusable(false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = Math.round(screenH * 0.014f);
        subtitle.setLayoutParams(subLp);
        titles.addView(subtitle);
        cinemaTitleBlock = titles;
        content.addView(titles);

        // Views do showcase fora de cena (initShowcase nao roda aqui).
        showcaseEyebrow = new TextView(this);
        showcaseEyebrow.setVisibility(View.GONE);
        content.addView(showcaseEyebrow);
        showcaseTitle = new TextView(this);
        showcaseTitle.setVisibility(View.GONE);
        content.addView(showcaseTitle);
        showcaseSummary = new TextView(this);
        showcaseSummary.setVisibility(View.GONE);
        content.addView(showcaseSummary);

        // Carrossel centrado: posicoes fixas esquerda/centro/direita,
        // o selecionado sempre no meio; os posteres animam entre elas.
        cinemaPosterRow = new FrameLayout(this);
        cinemaPosterRow.setFocusable(false);
        cinemaPosterRow.setClipChildren(false);
        cinemaPosterRow.setClipToPadding(false);
        int posterH = Math.round(screenH * 0.481f);
        FrameLayout.LayoutParams rowLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, posterH + Glass.dp(this, 44));
        rowLp.topMargin = Math.round(screenH * 0.340f);
        cinemaPosterRow.setLayoutParams(rowLp);
        content.addView(cinemaPosterRow);

        // Linha de luz fina sob os posteres ("chao" da sala).
        View lightLine = new View(this);
        lightLine.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0x00C8102E, 0x99C8102E, 0x00C8102E}));
        lightLine.setFocusable(false);
        FrameLayout.LayoutParams lineLp = new FrameLayout.LayoutParams(
                Math.round(screenW * 0.756f), Math.max(2, Glass.dp(this, 1)));
        lineLp.gravity = Gravity.CENTER_HORIZONTAL;
        lineLp.topMargin = Math.round(screenH * 0.884f);
        lightLine.setLayoutParams(lineLp);
        content.addView(lightLine);

        // Hardware fora de cena (campos existem p/ o tick/aviso de temp).
        View hw = buildHardwareStrip();
        hw.setVisibility(View.GONE);
        content.addView(hw);

        TextView hintL = cinemaText("▲  MENU", 9,
                withAlphaCinema(Skin.CINEMA_TEXT, 170), false, 0.30f);
        FrameLayout.LayoutParams hintLLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLLp.gravity = Gravity.BOTTOM | Gravity.LEFT;
        hintLLp.leftMargin = Math.round(screenW * 0.050f);
        hintLLp.bottomMargin = Math.round(screenH * 0.038f);
        hintL.setLayoutParams(hintLLp);
        content.addView(hintL);

        TextView hintR = cinemaText("OK  ABRIR", 9,
                withAlphaCinema(Skin.CINEMA_TEXT, 140), false, 0.30f);
        FrameLayout.LayoutParams hintRLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintRLp.gravity = Gravity.BOTTOM | Gravity.RIGHT;
        hintRLp.rightMargin = Math.round(screenW * 0.050f);
        hintRLp.bottomMargin = Math.round(screenH * 0.038f);
        hintR.setLayoutParams(hintRLp);
        content.addView(hintR);
        return content;
    }

    private TextView cinemaText(String text, float sizeSp, int color,
                                boolean bold, float tracking) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(sizeSp);
        tv.setTextColor(color);
        tv.setTypeface(Skin.bodyTypeface(bold));
        if (tracking > 0) tv.setLetterSpacing(tracking);
        tv.setIncludeFontPadding(false);
        tv.setFocusable(false);
        return tv;
    }

    private static int withAlphaCinema(int color, int alpha) {
        return Skin.withAlpha(color, alpha);
    }

    /** Home limpa: top bar, hardware, Favoritos e a dica do menu. */
    private View buildHomeScreen() {
        if (Skin.isCinema()) return buildCinemaHome();
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        content.setPadding(sideMargin, Math.round(screenH * 0.028f),
                sideMargin, Glass.dp(this, 14));
        content.setClipChildren(false);
        content.setClipToPadding(false);

        content.addView(buildTopBar());
        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        spacer.setFocusable(false);
        content.addView(spacer);
        content.addView(buildHardwareStrip());
        content.addView(buildHomeRecentsSection());
        content.addView(buildFavoritesSection());

        TextView hint = new TextView(this);
        hint.setText(Skin.isNeon()
                ? "◀ MENU  ·  SEGURE OK PARA OPÇÕES DO APP"
                : "◀  Menu  ·  Segure OK para opções do app");
        hint.setTextSize(13);
        hint.setTextColor(Skin.textSecondary());
        hint.setTypeface(Skin.monoTypeface(false));
        if (Skin.isNeon()) hint.setLetterSpacing(0.12f);
        hint.setFocusable(false);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.topMargin = Glass.dp(this, 6);
        hintLp.leftMargin = Glass.dp(this, 4);
        hint.setLayoutParams(hintLp);
        content.addView(hint);
        return content;
    }

    /** Fileira Recentes na home (Liquid Glass/Letreiro Neon). */
    private View buildHomeRecentsSection() {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams sectionLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sectionLp.topMargin = Glass.dp(this, 10);
        section.setLayoutParams(sectionLp);
        section.setFocusable(false);
        section.setClipChildren(false);
        section.addView(sectionTitle("Recentes"));
        recentHomeScroll = new HorizontalScrollView(this);
        recentHomeScroll.setHorizontalScrollBarEnabled(false);
        recentHomeScroll.setFocusable(false);
        recentHomeScroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                Math.round(cardH * 0.82f) + Glass.dp(this, 24)));
        recentHomeScroll.setClipToPadding(false);
        recentHomeScroll.setClipChildren(false);
        recentHomeRow = new LinearLayout(this);
        recentHomeRow.setOrientation(LinearLayout.HORIZONTAL);
        recentHomeRow.setFocusable(false);
        recentHomeRow.setClipChildren(false);
        recentHomeRow.setPadding(Glass.dp(this, 20), Glass.dp(this, 10),
                Glass.dp(this, 20), Glass.dp(this, 10));
        recentHomeScroll.addView(recentHomeRow);
        section.addView(recentHomeScroll);
        recentHomeSection = section;
        return section;
    }

    private View buildFavoritesSection() {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        section.setFocusable(false);
        section.setClipChildren(false);

        if (Skin.isNeon()) {
            TextView bulbs = new TextView(this);
            bulbs.setText("•  •  •  •  •  •  •  •  •  •  •  •");
            bulbs.setTextSize(12);
            bulbs.setTextColor(Skin.NEON_AMBER);
            bulbs.setFocusable(false);
            bulbs.setPadding(Glass.dp(this, 4), 0, 0, Glass.dp(this, 2));
            section.addView(bulbs);
        }
        TextView titleView = sectionTitle(getString(R.string.row_favorites));
        section.addView(titleView);

        favScroll = new HorizontalScrollView(this);
        favScroll.setHorizontalScrollBarEnabled(false);
        favScroll.setFocusable(false);
        favScroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, cardH + Glass.dp(this, 28)));
        favScroll.setClipToPadding(false);
        favScroll.setClipChildren(false);
        favRow = new LinearLayout(this);
        favRow.setOrientation(LinearLayout.HORIZONTAL);
        favRow.setFocusable(false);
        favRow.setClipChildren(false);
        favRow.setPadding(Glass.dp(this, 20), Glass.dp(this, 14),
                Glass.dp(this, 20), Glass.dp(this, 14));
        favScroll.addView(favRow);
        section.addView(favScroll);
        return section;
    }

    private TextView sectionTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(Skin.display(text));
        tv.setTextSize((Skin.isNeon() || Skin.isCinema()) ? 21 : 18);
        tv.setTextColor(Skin.textPrimary());
        tv.setTypeface(Skin.titleTypeface());
        if (Skin.isNeon() || Skin.isCinema()) tv.setLetterSpacing(0.18f);
        tv.setIncludeFontPadding(false);
        tv.setFocusable(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Math.round(screenH * 0.04f));
        lp.leftMargin = Glass.dp(this, 4);
        tv.setLayoutParams(lp);
        return tv;
    }

    /**
     * Tela de grade (Apps ou Recentes): cabecalho + grade rolavel de
     * 6 colunas sobre um veu escuro (o showcase continua atras, discreto).
     */
    private View buildGridScreen(int screen) {
        FrameLayout wrapper = new FrameLayout(this);
        wrapper.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        wrapper.setBackgroundColor(Skin.screenScrim());
        wrapper.setVisibility(View.GONE);
        wrapper.setClipChildren(false);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        content.setPadding(sideMargin, Math.round(screenH * 0.035f),
                sideMargin, Glass.dp(this, 14));
        content.setClipChildren(false);
        content.setClipToPadding(false);
        wrapper.addView(content);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setFocusable(false);
        content.addView(header);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titles.setFocusable(false);
        header.addView(titles);

        TextView title = new TextView(this);
        title.setText(Skin.display(screen == SCREEN_APPS ? "Apps" : "Recentes"));
        title.setTextSize((Skin.isNeon() || Skin.isCinema()) ? 40 : 34);
        title.setTextColor(Skin.textPrimary());
        title.setTypeface(Skin.titleTypeface());
        if (Skin.isNeon() || Skin.isCinema()) title.setLetterSpacing(0.14f);
        title.setFocusable(false);
        titles.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setTextSize(15);
        subtitle.setTextColor(Skin.textSecondary());
        subtitle.setTypeface(Skin.monoTypeface(false));
        subtitle.setFocusable(false);
        titles.addView(subtitle);
        if (screen == SCREEN_APPS) appsSubtitle = subtitle;
        else recentsSubtitle = subtitle;

        TextView hint = new TextView(this);
        hint.setText((Skin.isNeon() || Skin.isCinema())
                ? "◀ MENU  ·  VOLTAR = INÍCIO  ·  SEGURE OK = OPÇÕES"
                : "◀ Menu  ·  VOLTAR volta ao Início  ·  Segure OK p/ opções");
        hint.setTextSize(13);
        hint.setTextColor(Skin.textSecondary());
        hint.setTypeface(Skin.monoTypeface(false));
        hint.setFocusable(false);
        header.addView(hint);

        ScrollView scroll = new ScrollView(this);
        scroll.setFocusable(false);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = Glass.dp(this, 14);
        scroll.setLayoutParams(scrollLp);
        scroll.setClipToPadding(false);
        scroll.setClipChildren(false);
        content.addView(scroll);

        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setFocusable(false);
        grid.setClipChildren(false);
        grid.setPadding(Glass.dp(this, 20), Glass.dp(this, 14),
                Glass.dp(this, 20), Glass.dp(this, 14));
        scroll.addView(grid, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        if (screen == SCREEN_APPS) {
            appsGrid = grid;
            appsScrollView = scroll;
        } else {
            recentsGrid = grid;
            recentsScrollView = scroll;
        }
        return wrapper;
    }

    /** Top bar: destaque do showcase a esquerda; clima/data/relogio a direita. */
    private View buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        bar.setFocusable(false);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setGravity(Gravity.CENTER_VERTICAL);
        titles.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titles.setFocusable(false);
        bar.addView(titles);

        // Letreiro: "EM CARTAZ" com lampadinhas sobre o titulo do filme.
        showcaseEyebrow = new TextView(this);
        showcaseEyebrow.setText("• ★ EM CARTAZ ★ •");
        showcaseEyebrow.setTextSize(14);
        showcaseEyebrow.setTextColor(Skin.NEON_AMBER);
        showcaseEyebrow.setTypeface(Skin.monoTypeface(true));
        showcaseEyebrow.setLetterSpacing(0.3f);
        showcaseEyebrow.setFocusable(false);
        showcaseEyebrow.setVisibility(Skin.isNeon() ? View.VISIBLE : View.GONE);
        titles.addView(showcaseEyebrow);

        showcaseTitle = new TextView(this);
        showcaseTitle.setTextSize(Skin.isNeon() ? 46 : 40);
        showcaseTitle.setTextColor(Skin.isNeon() ? Skin.NEON_AMBER : Color.WHITE);
        showcaseTitle.setTypeface(Skin.titleTypeface());
        showcaseTitle.setLetterSpacing(0.14f);
        showcaseTitle.setSingleLine(true);
        showcaseTitle.setEllipsize(TextUtils.TruncateAt.END);
        showcaseTitle.setFocusable(false);
        showcaseTitle.setShadowLayer(Glass.dp(this, Skin.isNeon() ? 6 : 4), 0,
                Glass.dp(this, 2),
                Skin.isNeon() ? Skin.withAlpha(Skin.NEON_MAGENTA, 160) : 0x99000000);
        titles.addView(showcaseTitle);

        showcaseSummary = new TextView(this);
        showcaseSummary.setTextSize(15);
        showcaseSummary.setTextColor(Skin.textSecondary());
        showcaseSummary.setTypeface(Skin.bodyTypeface(false));
        showcaseSummary.setSingleLine(true);
        showcaseSummary.setEllipsize(TextUtils.TruncateAt.END);
        showcaseSummary.setFocusable(false);
        showcaseSummary.setShadowLayer(Glass.dp(this, 3), 0, Glass.dp(this, 1), 0x99000000);
        titles.addView(showcaseSummary);

        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackground(Skin.chipPanel(this));
        chip.setFocusable(false);
        chip.setPadding(Glass.dp(this, 16), Glass.dp(this, 6),
                Glass.dp(this, 16), Glass.dp(this, 6));
        bar.addView(chip);

        weatherView = chipText(16, Skin.textSecondary(), false);
        weatherView.setVisibility(View.GONE);
        chip.addView(weatherView);
        timerChipView = chipText(16, 0xFFFBBF24, true);
        timerChipView.setVisibility(View.GONE);
        chip.addView(timerChipView);
        dateView = chipText(16, Skin.textSecondary(), false);
        chip.addView(dateView);

        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("HH:mm");
        clock.setFormat24Hour("HH:mm");
        clock.setTextSize(20);
        clock.setTextColor(Skin.isNeon() ? Skin.NEON_AMBER : Color.WHITE);
        clock.setTypeface(Skin.monoTypeface(true));
        clock.setFocusable(false);
        clock.setPadding(0, 0, Glass.dp(this, 16), 0);
        chip.addView(clock);

        wifiIcon = new ImageView(this);
        wifiIcon.setImageResource(R.drawable.ic_wifi);
        wifiIcon.setColorFilter(Skin.isNeon() ? Skin.NEON_CYAN : Color.WHITE);
        wifiIcon.setFocusable(false);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
                Glass.dp(this, 26), Glass.dp(this, 26));
        iconLp.rightMargin = Glass.dp(this, 12);
        wifiIcon.setLayoutParams(iconLp);
        chip.addView(wifiIcon);

        btIcon = new ImageView(this);
        btIcon.setImageResource(R.drawable.ic_bluetooth);
        btIcon.setColorFilter(Skin.isNeon() ? Skin.NEON_CYAN : Color.WHITE);
        btIcon.setFocusable(false);
        btIcon.setLayoutParams(new LinearLayout.LayoutParams(
                Glass.dp(this, 26), Glass.dp(this, 26)));
        chip.addView(btIcon);
        return bar;
    }

    private TextView chipText(int sizeSp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setTextSize(sizeSp);
        tv.setTextColor(color);
        tv.setTypeface(Skin.monoTypeface(bold));
        tv.setFocusable(false);
        tv.setPadding(0, 0, Glass.dp(this, 16), 0);
        return tv;
    }

    private View buildHardwareStrip() {
        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(screenH * 0.03f)));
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
        tv.setText((Skin.isNeon() || Skin.isCinema()) ? text.toUpperCase(Locale.ROOT) : text);
        tv.setTextSize(14);
        tv.setTextColor(Skin.isCinema() ? Skin.withAlpha(Skin.CINEMA_RED_BRIGHT, 200)
                : Skin.isCinema() ? Skin.withAlpha(Skin.CINEMA_RED_BRIGHT, 200)
                    : Skin.isNeon() ? Skin.withAlpha(Skin.NEON_CYAN, 200) : 0xCCFFFFFF);
        tv.setTypeface(Skin.monoTypeface(false));
        tv.setFocusable(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Glass.dp(this, 28);
        tv.setLayoutParams(lp);
        parent.addView(tv);
        return tv;
    }

    // ---------------------------------------------------------- menu lateral

    /** Aba discreta na borda esquerda indicando o menu escondido. */
    private View buildSideHandle() {
        TextView handle = new TextView(this);
        handle.setText("◀");
        handle.setTextSize(16);
        handle.setTextColor(Skin.isCinema() ? Skin.CINEMA_RED_BRIGHT
                : Skin.isNeon() ? Skin.NEON_AMBER : 0xCCFFFFFF);
        handle.setGravity(Gravity.CENTER);
        handle.setFocusable(false);
        handle.setBackground(Skin.panel(this, 12, false));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                Math.round(screenW * 0.017f), Math.round(screenH * 0.09f));
        lp.gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL;
        lp.leftMargin = Glass.dp(this, 6);
        handle.setLayoutParams(lp);
        return handle;
    }

    private static final int MENU_HOME = 0;
    private static final int MENU_SEARCH = 1;
    private static final int MENU_RECENTS = 2;
    private static final int MENU_APPS = 3;
    private static final int MENU_TIMER = 4;
    private static final int MENU_CONTROLLER = 5;
    private static final int MENU_SKINS = 6;
    private static final int MENU_SETTINGS = 7;

    private FrameLayout buildSideMenu() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay.setVisibility(View.GONE);
        overlay.setFocusable(false);

        // Veu leve sobre o resto da tela (o menu e o foco, nao um modal pesado).
        View veil = new View(this);
        veil.setBackgroundColor(Skin.isCinema() ? 0x66050000
                : Skin.isNeon() ? 0x59070510 : 0x40050710);
        veil.setFocusable(false);
        veil.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay.addView(veil);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(Skin.marqueePanel(this, (Skin.isNeon() || Skin.isCinema()) ? 10 : 28));
        int panelW = sidePanelW;
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                panelW, ViewGroup.LayoutParams.MATCH_PARENT);
        panelLp.gravity = Gravity.LEFT;
        panelLp.leftMargin = Glass.dp(this, 18);
        panelLp.topMargin = Glass.dp(this, 18);
        panelLp.bottomMargin = Glass.dp(this, 18);
        panel.setLayoutParams(panelLp);
        panel.setPadding(Glass.dp(this, 22), Glass.dp(this, (Skin.isNeon() || Skin.isCinema()) ? 30 : 24),
                Glass.dp(this, 22), Glass.dp(this, 20));
        panel.setClipChildren(false);
        overlay.addView(panel);
        overlay.setTag(panel);

        TextView brand = new TextView(this);
        brand.setText((Skin.isNeon() || Skin.isCinema()) ? "LIL TV" : "Lil TV");
        brand.setTextSize((Skin.isNeon() || Skin.isCinema()) ? 38 : 30);
        brand.setTextColor(Skin.isCinema() ? Skin.CINEMA_TEXT
                : Skin.isNeon() ? Skin.NEON_AMBER : Color.WHITE);
        brand.setTypeface(Skin.titleTypeface());
        if (Skin.isNeon() || Skin.isCinema()) brand.setLetterSpacing(0.2f);
        brand.setFocusable(false);
        panel.addView(brand);

        TextView brandSub = new TextView(this);
        brandSub.setText(Skin.isCinema() ? "Skin: Cinema"
                : Skin.isNeon() ? "★ CINEMA EM CASA ★" : "Skin: " + Skin.name());
        brandSub.setTextSize(13);
        brandSub.setTextColor(Skin.textSecondary());
        brandSub.setTypeface(Skin.monoTypeface(false));
        if (Skin.isNeon() || Skin.isCinema()) brandSub.setLetterSpacing(0.18f);
        brandSub.setFocusable(false);
        brandSub.setPadding(0, Glass.dp(this, 2), 0, Glass.dp(this, 20));
        panel.addView(brandSub);

        Object[][] items = {
                {MENU_HOME, R.drawable.ic_home, "Início"},
                {MENU_SEARCH, R.drawable.ic_search, "Buscar"},
                {MENU_RECENTS, R.drawable.ic_history, "Recentes"},
                {MENU_APPS, R.drawable.ic_apps, "Apps"},
                {MENU_TIMER, R.drawable.ic_timer, "Timer e tela"},
                {MENU_CONTROLLER, R.drawable.ic_controller, "Lil Controller"},
                {MENU_SKINS, R.drawable.ic_palette, "Skins"},
                {MENU_SETTINGS, R.drawable.ic_settings, "Ajustes"},
        };
        for (Object[] item : items) {
            View v = sideMenuItem((Integer) item[0], (Integer) item[1],
                    (String) item[2]);
            panel.addView(v);
            sideMenuItems.add(v);
        }
        for (int i = 0; i < sideMenuItems.size(); i++) {
            View v = sideMenuItems.get(i);
            v.setNextFocusUpId(i == 0 ? v.getId()
                    : sideMenuItems.get(i - 1).getId());
            v.setNextFocusDownId(i == sideMenuItems.size() - 1 ? v.getId()
                    : sideMenuItems.get(i + 1).getId());
            v.setNextFocusLeftId(v.getId());
            v.setNextFocusRightId(v.getId());
        }

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(1, 0, 1f));
        spacer.setFocusable(false);
        panel.addView(spacer);

        TextView foot = new TextView(this);
        foot.setText((Skin.isNeon() || Skin.isCinema())
                ? "▶ OU VOLTAR FECHA" : "▶ ou VOLTAR fecha o menu");
        foot.setTextSize(12);
        foot.setTextColor(Skin.textSecondary());
        foot.setTypeface(Skin.monoTypeface(false));
        foot.setFocusable(false);
        panel.addView(foot);
        return overlay;
    }

    private View sideMenuItem(final int action, int iconRes, final String label) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setId(View.generateViewId());
        item.setFocusable(true);
        item.setFocusableInTouchMode(true);
        item.setTag(action);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                Math.max(Glass.dp(this, 40), Math.round(screenH * 0.066f)));
        lp.bottomMargin = Glass.dp(this, 4);
        item.setLayoutParams(lp);
        item.setPadding(Glass.dp(this, 16), 0, Glass.dp(this, 16), 0);

        final TextView marker = new TextView(this);
        marker.setText((Skin.isNeon() || Skin.isCinema()) ? "  " : "");
        marker.setTextSize(16);
        marker.setTextColor(Skin.isCinema() ? Skin.CINEMA_RED_BRIGHT : Skin.NEON_MAGENTA);
        marker.setTypeface(Skin.monoTypeface(true));
        marker.setFocusable(false);
        item.addView(marker);

        final ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(Skin.isCinema() ? withAlphaCinema(Skin.CINEMA_TEXT, 210)
                : Skin.isNeon() ? Skin.NEON_CYAN : Color.WHITE);
        icon.setFocusable(false);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(
                Glass.dp(this, 26), Glass.dp(this, 26));
        iconLp.rightMargin = Glass.dp(this, 14);
        icon.setLayoutParams(iconLp);
        item.addView(icon);

        final TextView text = new TextView(this);
        text.setText(Skin.display(label));
        text.setTextSize((Skin.isNeon() || Skin.isCinema()) ? 18 : 19);
        text.setTextColor(Skin.textPrimary());
        text.setTypeface(Skin.bodyTypeface(true));
        if (Skin.isNeon() || Skin.isCinema()) text.setLetterSpacing(0.02f);
        text.setSingleLine(true);
        text.setFocusable(false);
        item.addView(text);

        item.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.setBackground(hasFocus
                        ? Skin.panel(MainActivity.this, (Skin.isNeon() || Skin.isCinema()) ? 8 : 16, true)
                        : null);
                v.setElevation(hasFocus ? Glass.dp(MainActivity.this, 8) : 0);
                marker.setText((Skin.isNeon() || Skin.isCinema()) ? (hasFocus ? "▶ " : "  ") : "");
                text.setTextColor(hasFocus && Skin.isCinema() ? Color.WHITE
                        : hasFocus && Skin.isNeon()
                        ? Skin.NEON_AMBER : Skin.textPrimary());
                icon.setColorFilter(hasFocus && Skin.isCinema()
                        ? Skin.CINEMA_RED_BRIGHT
                        : hasFocus && Skin.isNeon()
                        ? Skin.NEON_MAGENTA
                        : Skin.isCinema() ? withAlphaCinema(Skin.CINEMA_TEXT, 210)
                        : Skin.isNeon() ? Skin.NEON_CYAN : Color.WHITE);
            }
        });
        item.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onSideMenuAction(action);
            }
        });
        return item;
    }

    private void openSideMenu() {
        if (sideMenuOpen) return;
        preMenuFocus = getCurrentFocus();
        sideMenuOpen = true;
        sideMenu.setVisibility(View.VISIBLE);
        sideMenu.bringToFront();
        if (nightView != null && nightView.getVisibility() == View.VISIBLE) {
            nightView.bringToFront();
            sideMenu.bringToFront();
        }
        View panel = (View) sideMenu.getTag();
        panel.setTranslationX(-sidePanelW - Glass.dp(this, 40));
        panel.animate().translationX(0).setDuration(220)
                .setInterpolator(new DecelerateInterpolator()).start();
        // Foco no item da tela atual.
        int index = currentScreen == SCREEN_APPS ? MENU_APPS
                : currentScreen == SCREEN_RECENTS ? MENU_RECENTS : MENU_HOME;
        final View target = sideMenuItems.get(index);
        target.post(new Runnable() {
            @Override
            public void run() {
                target.requestFocus();
            }
        });
    }

    private void closeSideMenu(final boolean returnFocus) {
        if (!sideMenuOpen) return;
        sideMenuOpen = false;
        final View panel = (View) sideMenu.getTag();
        panel.animate().translationX(-sidePanelW - Glass.dp(this, 40))
                .setDuration(200)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        sideMenu.setVisibility(View.GONE);
                        panel.setTranslationX(0);
                    }
                }).start();
        if (returnFocus) {
            View target = preMenuFocus != null && preMenuFocus.isShown()
                    ? preMenuFocus : firstViewOf(currentScreen);
            if (target != null) target.requestFocus();
        }
    }

    private void onSideMenuAction(int action) {
        overlayReturnFocus = preMenuFocus != null && preMenuFocus.isShown()
                ? preMenuFocus : firstViewOf(currentScreen);
        closeSideMenu(false);
        switch (action) {
            case MENU_HOME:
                showScreen(SCREEN_HOME, true);
                focusFirstOf(SCREEN_HOME);
                break;
            case MENU_SEARCH:
                showSearch();
                break;
            case MENU_RECENTS:
                buildRows();
                showScreen(SCREEN_RECENTS, true);
                focusFirstOf(SCREEN_RECENTS);
                break;
            case MENU_APPS:
                showScreen(SCREEN_APPS, true);
                focusFirstOf(SCREEN_APPS);
                break;
            case MENU_TIMER:
                showTimerMenu(overlayReturnFocus);
                break;
            case MENU_CONTROLLER:
                showControllerTutorial();
                break;
            case MENU_SKINS:
                showSkinsMenu(overlayReturnFocus);
                break;
            case MENU_SETTINGS:
                showSettingsMenu(overlayReturnFocus);
                break;
            default:
                break;
        }
    }

    // --------------------------------------------------------------- telas

    private void showScreen(int screen, boolean animate) {
        currentScreen = screen;
        homeScreen.setVisibility(screen == SCREEN_HOME ? View.VISIBLE : View.GONE);
        appsScreen.setVisibility(screen == SCREEN_APPS ? View.VISIBLE : View.GONE);
        recentsScreen.setVisibility(screen == SCREEN_RECENTS ? View.VISIBLE : View.GONE);
        View target = screen == SCREEN_APPS ? appsScreen
                : screen == SCREEN_RECENTS ? recentsScreen : homeScreen;
        if (animate) {
            target.setAlpha(0f);
            target.setTranslationX(Glass.dp(this, 24));
            target.animate().alpha(1f).translationX(0).setDuration(200)
                    .setInterpolator(new DecelerateInterpolator()).start();
        } else {
            target.setAlpha(1f);
            target.setTranslationX(0);
        }
    }

    private List<View> viewsOf(int screen) {
        return screen == SCREEN_APPS ? appsViews
                : screen == SCREEN_RECENTS ? recentsViews
                : screen == ROW_HOME_RECENTS ? homeRecentViews : favViews;
    }

    private View firstViewOf(int screen) {
        List<View> views = viewsOf(screen);
        if (views.isEmpty()) return null;
        // Home Cinema: foco inicial no poster central (Crunchyroll).
        if (screen == SCREEN_HOME && Skin.isCinema() && views.size() > 1) {
            return views.get(1);
        }
        return views.get(0);
    }

    private void focusFirstOf(int screen) {
        final View target = firstViewOf(screen);
        if (target == null) return;
        target.post(new Runnable() {
            @Override
            public void run() {
                target.requestFocus();
            }
        });
    }

    // ------------------------------------------------- fileiras e grades

    /** Recarrega apps e reconstrói favoritos + grades de Apps/Recentes. */
    private void buildRows() {
        rebuilding = true;
        allApps = queryLeanbackApps();
        if (favRow != null) favRow.removeAllViews();
        if (recentHomeRow != null) recentHomeRow.removeAllViews();
        homeRecentViews.clear();
        if (cinemaPosterRow != null) cinemaPosterRow.removeAllViews();
        appsGrid.removeAllViews();
        recentsGrid.removeAllViews();
        favViews.clear();
        appsViews.clear();
        recentsViews.clear();
        leftEdgeViews.clear();

        if (Skin.isCinema()) {
            // Home Cinema: somente os tres cartazes de streaming.
            for (int i = 0; i < CINEMA_STREAMING.length; i++) {
                String[] s = CINEMA_STREAMING[i];
                AppEntry found = null;
                for (AppEntry e : allApps) {
                    if (s[0].equals(e.pkg)) {
                        found = e;
                        break;
                    }
                }
                View poster = makeCinemaPoster(found, s[0], s[1], s[2], i);
                cinemaPosterRow.addView(poster);
                favViews.add(poster);
            }
            if (!favViews.isEmpty()) leftEdgeViews.add(favViews.get(0));
        } else {
            Set<String> favPkgs = getFavorites();
            for (AppEntry e : allApps) {
                if (!favPkgs.contains(e.pkg)) continue;
                View card = makeCard(e, SCREEN_HOME, null);
                favRow.addView(card);
                favViews.add(card);
            }
            View addTile = makeAddTile();
            favRow.addView(addTile);
            favViews.add(addTile);
            if (!favViews.isEmpty()) leftEdgeViews.add(favViews.get(0));
            // Recentes na home (fora da Cinema): ultimos apps usados.
            List<AppEntry> homeRecents = recentApps();
            if (recentHomeSection != null) {
                recentHomeSection.setVisibility(
                        homeRecents.isEmpty() ? View.GONE : View.VISIBLE);
            }
            for (int i = 0; i < homeRecents.size() && i < 8; i++) {
                View card = makeCard(homeRecents.get(i), ROW_HOME_RECENTS, null);
                recentHomeRow.addView(card);
                homeRecentViews.add(card);
            }
            if (!homeRecentViews.isEmpty()) {
                leftEdgeViews.add(homeRecentViews.get(0));
            }
        }

        fillGrid(appsGrid, allApps, SCREEN_APPS, appsViews);
        List<AppEntry> recents = recentApps();
        fillGrid(recentsGrid, recents, SCREEN_RECENTS, recentsViews);
        if (appsSubtitle != null) {
            appsSubtitle.setText((Skin.isNeon() || Skin.isCinema())
                    ? allApps.size() + " APPS INSTALADOS"
                    : allApps.size() + " apps instalados");
        }
        if (recentsSubtitle != null) {
            recentsSubtitle.setText(recents.isEmpty()
                    ? "Nada por aqui ainda — abra um app e ele aparece nesta tela"
                    : (Skin.isNeon() || Skin.isCinema()) ? "USADOS POR ÚLTIMO"
                            : "Apps usados por último");
        }
        wireFocus();
    }

    private void fillGrid(LinearLayout grid, List<AppEntry> entries,
                          int screen, List<View> out) {
        if (entries.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(screen == SCREEN_RECENTS
                    ? "Nenhum app recente ainda — abra um app e ele aparece aqui."
                    : "Nenhum app encontrado.");
            empty.setTextSize(18);
            empty.setTextColor(Skin.textSecondary());
            empty.setTypeface(Skin.bodyTypeface(false));
            empty.setFocusable(false);
            empty.setPadding(Glass.dp(this, 4), Glass.dp(this, 20), 0,
                    Glass.dp(this, 16));
            grid.addView(empty);
            TextView back = menuItem("Voltar ao Início");
            LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(
                    Math.round(screenW * 0.28f), ViewGroup.LayoutParams.WRAP_CONTENT);
            back.setLayoutParams(backLp);
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showScreen(SCREEN_HOME, true);
                    focusFirstOf(SCREEN_HOME);
                }
            });
            grid.addView(back);
            out.add(back);
            leftEdgeViews.add(back);
            return;
        }
        LinearLayout row = null;
        for (int i = 0; i < entries.size(); i++) {
            if (i % COLS == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setFocusable(false);
                row.setClipChildren(false);
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                rowLp.bottomMargin = gap;
                row.setLayoutParams(rowLp);
                grid.addView(row);
            }
            AppEntry e = entries.get(i);
            String sub = null;
            if (screen == SCREEN_RECENTS) {
                Long t = recentTimes.get(e.pkg);
                sub = t != null ? "Recente · " + agoText(t) : "Recente";
            }
            View card = makeCard(e, screen, sub);
            row.addView(card);
            out.add(card);
            if (i % COLS == 0) leftEdgeViews.add(card);
        }
    }

    /**
     * Poster de streaming da skin Cinema ("Posteres"): painel vertical
     * alto com wash escuro da marca, numero 01/02/03, "STREAMING",
     * icone ORIGINAL grande arredondado, nome, microdescricao e filete
     * vermelho no foco. Animacao de foco (pedido do Roberth): quem
     * recebe foco cresce/eleva com overshoot leve, quem perde recua e
     * escurece, glow/filete/icone animam junto e o conjunto faz um
     * parallax discreto. So scale/alpha/translation — leve no H713;
     * cancel() antes de animar evita acumulo em navegacao rapida.
     */
    private View makeCinemaPoster(final AppEntry entry, final String pkg,
                                  final String name, final String desc,
                                  final int index) {
        final boolean installed = entry != null;
        final int brand = AppIcons.brandColor(pkg, name,
                installed ? entry.icon : null);
        final FrameLayout poster = new FrameLayout(this);
        int w = Math.round(screenW * 0.208f);
        int h = Math.round(screenH * 0.481f);
        int[] slot = cinemaSlot(index, cinemaFocusIndex);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(slot[2], slot[3]);
        lp.leftMargin = slot[0];
        lp.topMargin = slot[1];
        poster.setLayoutParams(lp);
        poster.setId(View.generateViewId());
        poster.setFocusable(true);
        poster.setFocusableInTouchMode(true);
        poster.setBackground(Skin.cinemaPoster(this, false, installed, brand));
        poster.setClipChildren(false);
        poster.setClipToPadding(false);
        poster.setCameraDistance(screenW * 2.2f);

        int pad = Math.round(w * 0.09f);
        TextView number = cinemaText("0" + (index + 1), 9,
                withAlphaCinema(Skin.CINEMA_TEXT, 150), false, 0.18f);
        FrameLayout.LayoutParams numLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        numLp.leftMargin = pad;
        numLp.topMargin = Math.round(h * 0.055f);
        number.setLayoutParams(numLp);
        poster.addView(number);

        TextView tag = cinemaText("STREAMING", 7,
                withAlphaCinema(Skin.CINEMA_TEXT, 130), false, 0.34f);
        FrameLayout.LayoutParams tagLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tagLp.gravity = Gravity.TOP | Gravity.RIGHT;
        tagLp.rightMargin = pad;
        tagLp.topMargin = Math.round(h * 0.058f);
        tag.setLayoutParams(tagLp);
        poster.addView(tag);

        int tileSize = Math.round(w * 0.46f);
        final ImageView icon = new ImageView(this);
        icon.setImageDrawable(AppIcons.tile(this, pkg, name,
                installed ? entry.icon : null, tileSize));
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setFocusable(false);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(tileSize, tileSize);
        iconLp.gravity = Gravity.CENTER_HORIZONTAL | Gravity.TOP;
        iconLp.topMargin = Math.round(h * 0.185f);
        icon.setLayoutParams(iconLp);
        poster.addView(icon);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setFocusable(false);
        texts.setClipChildren(false);
        FrameLayout.LayoutParams textsLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        textsLp.gravity = Gravity.BOTTOM | Gravity.START;
        textsLp.leftMargin = pad;
        textsLp.rightMargin = pad;
        textsLp.bottomMargin = Math.round(h * 0.075f);
        texts.setLayoutParams(textsLp);
        poster.addView(texts);

        final TextView label = new TextView(this);
        label.setText(name);
        label.setTextSize(19);
        label.setTextColor(installed ? 0xFFF7F2EC
                : withAlphaCinema(Skin.CINEMA_MUTED, 150));
        label.setTypeface(Skin.bodyTypeface(true));
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setIncludeFontPadding(false);
        label.setFocusable(false);
        texts.addView(label);

        TextView sub = new TextView(this);
        sub.setText(installed ? desc : "Não instalado");
        sub.setTextSize(10);
        sub.setTextColor(withAlphaCinema(Skin.CINEMA_TEXT, 165));
        sub.setTypeface(Skin.cinemaLightTypeface());
        sub.setSingleLine(true);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        sub.setFocusable(false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = Math.round(h * 0.014f);
        sub.setLayoutParams(subLp);
        texts.addView(sub);

        // Filete vermelho sob a descricao: nasce com o foco (scaleX).
        final View filete = new View(this);
        filete.setBackgroundColor(Skin.CINEMA_RED_BRIGHT);
        filete.setFocusable(false);
        LinearLayout.LayoutParams fileteLp = new LinearLayout.LayoutParams(
                Math.round(w * 0.14f), Math.max(2, Glass.dp(this, 2)));
        fileteLp.topMargin = Math.round(h * 0.026f);
        filete.setLayoutParams(fileteLp);
        filete.setPivotX(0f);
        texts.addView(filete);

        // Estado inicial sem animacao, ja no slot do carrossel.
        applyCinemaPosterState(poster, icon, filete, number,
                index == cinemaFocusIndex, installed, brand, false,
                index, false, 0);

        cinemaHolders.put(poster, new Object[]{icon, filete, number,
                installed, brand});
        poster.setTag(entry);
        poster.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (!hasFocus) return; // quem anima e a transicao central
                int dir = index - cinemaFocusIndex;
                if (dir == 2) dir = -1;
                if (dir == -2) dir = 1;
                if (dir != 0) {
                    transitionCinemaTo(index, dir);
                } else {
                    // Primeiro foco: garante todos nos slots certos.
                    transitionCinemaTo(index, 0);
                }
                if (focusRestored && !rebuilding) {
                    lastFocusRow = SCREEN_HOME;
                    lastFocusIndex = index;
                    lastFocusPkg = pkg;
                }
            }
        });
        poster.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (installed) {
                    launchApp(pkg);
                } else {
                    Toast.makeText(MainActivity.this,
                            name + " não está instalado neste aparelho",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
        if (installed) {
            poster.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    showAppMenu(entry, v);
                    return true;
                }
            });
        }
        return poster;
    }

    /**
     * Slot do carrossel Cinema: {left, top, largura, altura} relativos
     * ao container. O selecionado fica sempre no centro, maior; os
     * vizinhos nas laterais, menores. top relativo ao container.
     */
    private int[] cinemaSlot(int index, int selected) {
        int baseW = Math.round(screenW * 0.208f);
        int baseH = Math.round(screenH * 0.481f);
        int gapPx = Math.round(screenW * 0.025f);
        boolean center = index == selected;
        int w = Math.round(baseW * (center ? 1.07f : 0.94f));
        int h = Math.round(baseH * (center ? 1.07f : 0.94f));
        int centerW = Math.round(baseW * 1.07f);
        int sideW = Math.round(baseW * 0.94f);
        int cx = screenW / 2;
        int slotCenterX = center ? cx
                : index == (selected + 1) % 3
                ? cx + centerW / 2 + gapPx + sideW / 2
                : cx - centerW / 2 - gapPx - sideW / 2;
        int top = center ? Math.round(screenH * 0.006f)
                : Math.round(screenH * 0.030f);
        return new int[]{slotCenterX - w / 2, top, w, h};
    }

    /**
     * Transicao do carrossel: todos os posteres deslizam para os novos
     * slots com easing; o que entra no centro cresce/ganha glow, o que
     * sai recua para a lateral. O poster que da a volta (loop) some de
     * um lado e reaparece do outro com fade, sem atravessar o centro.
     */
    private void transitionCinemaTo(int selected, int dir) {
        cinemaFocusIndex = selected;
        for (int i = 0; i < favViews.size(); i++) {
            View v = favViews.get(i);
            Object[] hd = cinemaHolders.get(v);
            if (hd == null) continue;
            boolean center = i == selected;
            // Wrap: estava numa lateral e vai para a outra (loop).
            boolean wrap = dir != 0 && !center
                    && ((dir > 0 && i == (selected + 1) % 3)
                    || (dir < 0 && i == (selected + 2) % 3));
            applyCinemaPosterState((FrameLayout) v, (ImageView) hd[0],
                    (View) hd[1], (TextView) hd[2], center,
                    (Boolean) hd[3], (Integer) hd[4], true, i, wrap, dir);
        }
        if (cinemaTitleBlock != null && dir != 0) {
            cinemaTitleBlock.animate().cancel();
            cinemaTitleBlock.setTranslationX(dir * Glass.dp(this, 5));
            cinemaTitleBlock.animate().translationX(0)
                    .setDuration(420)
                    .setInterpolator(new DecelerateInterpolator(1.6f))
                    .start();
        }
    }

    /**
     * Estado visual do poster no slot, com ou sem animacao. Anima
     * posicao/tamanho reais (LayoutParams) + alpha/rotationY: scale de
     * View sozinho nao aparecia neste aparelho (historico v1.0.10).
     */
    private void applyCinemaPosterState(final FrameLayout poster,
                                        final ImageView icon,
                                        final View filete,
                                        final TextView number,
                                        final boolean focused,
                                        boolean installed,
                                        int brand, boolean animate) {
        int index = favViews.indexOf(poster);
        applyCinemaPosterState(poster, icon, filete, number, focused,
                installed, brand, animate, Math.max(0, index), false, 0);
    }

    private void applyCinemaPosterState(final FrameLayout poster,
                                        final ImageView icon,
                                        final View filete,
                                        final TextView number,
                                        final boolean focused,
                                        boolean installed,
                                        int brand, boolean animate,
                                        int index, final boolean wrap,
                                        int dir) {
        poster.setBackground(Skin.cinemaPoster(this, focused, installed, brand));
        number.setTextColor(focused ? Skin.CINEMA_RED_BRIGHT
                : withAlphaCinema(Skin.CINEMA_TEXT, 150));
        int[] slot = cinemaSlot(index, cinemaFocusIndex);
        final int targetLeft = slot[0];
        final int targetTop = slot[1];
        final int targetW = slot[2];
        final int targetH = slot[3];
        final float targetAlpha = !installed ? (focused ? 0.9f : 0.5f)
                : focused ? 1f : 0.58f;
        final float targetIcon = focused ? 1.08f : 1f;
        poster.setElevation(focused ? Glass.dp(this, 20) : Glass.dp(this, 2));
        final FrameLayout.LayoutParams lp =
                (FrameLayout.LayoutParams) poster.getLayoutParams();
        if (!animate) {
            lp.leftMargin = targetLeft;
            lp.topMargin = targetTop;
            lp.width = targetW;
            lp.height = targetH;
            poster.setLayoutParams(lp);
            poster.setAlpha(targetAlpha);
            poster.setTranslationY(0f);
            poster.setRotationY(0f);
            icon.setScaleX(targetIcon);
            icon.setScaleY(targetIcon);
            filete.setAlpha(focused ? 1f : 0f);
            filete.setScaleX(focused ? 1f : 0.25f);
            return;
        }
        ValueAnimator old = cinemaAnimators.get(poster);
        if (old != null) old.cancel();
        final int startLeft = lp.leftMargin;
        final int startTop = lp.topMargin;
        final int startW = lp.width;
        final int startH = lp.height;
        final float startAlpha = poster.getAlpha();
        final float startIcon = icon.getScaleX();
        final float startFileteA = filete.getAlpha();
        final float startFileteS = filete.getScaleX();
        final float targetFileteA = focused ? 1f : 0f;
        final float targetFileteS = focused ? 1f : 0.25f;
        final float tilt = focused ? (dir > 0 ? -9f : dir < 0 ? 9f : 0f) : 0f;
        ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(460);
        anim.setInterpolator(new DecelerateInterpolator(1.8f));
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                float f = (Float) a.getAnimatedValue();
                if (wrap) {
                    // Some de um lado, reaparece do outro (loop infinito).
                    if (f < 0.5f) {
                        lp.leftMargin = startLeft;
                        poster.setAlpha(startAlpha * (1f - f * 2f));
                    } else {
                        lp.leftMargin = targetLeft;
                        poster.setAlpha(targetAlpha * (f * 2f - 1f));
                    }
                } else {
                    lp.leftMargin = Math.round(
                            startLeft + (targetLeft - startLeft) * f);
                    poster.setAlpha(startAlpha
                            + (targetAlpha - startAlpha) * f);
                }
                lp.topMargin = Math.round(startTop + (targetTop - startTop) * f);
                lp.width = Math.round(startW + (targetW - startW) * f);
                lp.height = Math.round(startH + (targetH - startH) * f);
                poster.setLayoutParams(lp);
                poster.setRotationY(tilt * (1f - f));
                float ic = startIcon + (targetIcon - startIcon) * f;
                icon.setScaleX(ic);
                icon.setScaleY(ic);
                filete.setAlpha(startFileteA
                        + (targetFileteA - startFileteA) * f);
                filete.setScaleX(startFileteS
                        + (targetFileteS - startFileteS) * f);
            }
        });
        cinemaAnimators.put(poster, anim);
        anim.start();
    }

    private View makeAddTile() {
        FrameLayout tile = new FrameLayout(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardW, cardH);
        lp.rightMargin = gap;
        tile.setLayoutParams(lp);
        tile.setId(View.generateViewId());
        tile.setFocusable(true);
        tile.setFocusableInTouchMode(true);
        tile.setBackground(cardPanelFor(null, false));

        TextView plus = new TextView(this);
        plus.setText("+");
        plus.setTextSize(48);
        plus.setTextColor(Skin.isCinema() ? Skin.CINEMA_RED_BRIGHT
                : Skin.isNeon() ? Skin.NEON_AMBER : Color.WHITE);
        plus.setTypeface(Skin.titleTypeface());
        plus.setGravity(Gravity.CENTER);
        plus.setFocusable(false);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        plp.bottomMargin = Glass.dp(this, 16);
        plus.setLayoutParams(plp);
        tile.addView(plus);

        TextView hint = new TextView(this);
        hint.setText(Skin.display(getString(R.string.add_tile_hint)));
        hint.setTextSize(13);
        hint.setTextColor(Skin.textSecondary());
        hint.setTypeface(Skin.monoTypeface(false));
        hint.setGravity(Gravity.CENTER);
        hint.setFocusable(false);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        hlp.bottomMargin = Glass.dp(this, 10);
        hint.setLayoutParams(hlp);
        tile.addView(hint);

        tile.setOnFocusChangeListener(focusListener(null, SCREEN_HOME));
        tile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showScreen(SCREEN_APPS, true);
                focusFirstOf(SCREEN_APPS);
            }
        });
        return tile;
    }

    /**
     * Card 16:9: painel da skin (vidro tingido / preto com neon da marca),
     * tile de icone proprio centralizado e nome embaixo (Recentes ganha o
     * subtitulo "Recente · há ...").
     */
    private View makeCard(final AppEntry entry, final int screen, String subtitle) {
        final FrameLayout card = new FrameLayout(this);
        int w = (screen == SCREEN_HOME || screen == ROW_HOME_RECENTS)
                ? cardW : gridCardW;
        int h = screen == SCREEN_HOME ? cardH
                : screen == ROW_HOME_RECENTS ? Math.round(cardH * 0.82f)
                : gridCardH;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h);
        lp.rightMargin = gap;
        card.setLayoutParams(lp);
        card.setId(View.generateViewId());
        card.setFocusable(true);
        card.setFocusableInTouchMode(true);
        card.setBackground(cardPanelFor(entry, false));
        final float radius = Glass.dp(this, Skin.cardRadiusDp());
        card.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        card.setClipToOutline(true);

        int tileSize = Math.min(Glass.dp(this, 76), Math.round(h * 0.62f));
        ImageView icon = new ImageView(this);
        icon.setImageDrawable(AppIcons.tile(this, entry.pkg, entry.label,
                entry.icon, tileSize));
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setFocusable(false);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(tileSize, tileSize);
        iconLp.gravity = Gravity.CENTER;
        iconLp.bottomMargin = Glass.dp(this, subtitle != null ? 26 : 18);
        icon.setLayoutParams(iconLp);
        card.addView(icon);

        if (!Skin.isNeon() && !Skin.isCinema()) {
            View labelScrim = new View(this);
            labelScrim.setBackground(Glass.labelScrim());
            FrameLayout.LayoutParams scrimLp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Glass.dp(this, 34));
            scrimLp.gravity = Gravity.BOTTOM;
            labelScrim.setLayoutParams(scrimLp);
            card.addView(labelScrim);
        }

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setFocusable(false);
        FrameLayout.LayoutParams textsLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        textsLp.gravity = Gravity.BOTTOM | Gravity.START;
        textsLp.leftMargin = Glass.dp(this, 12);
        textsLp.rightMargin = Glass.dp(this, 8);
        textsLp.bottomMargin = Glass.dp(this, (Skin.isNeon() || Skin.isCinema()) ? 10 : 7);
        texts.setLayoutParams(textsLp);
        card.addView(texts);

        TextView label = new TextView(this);
        label.setText(Skin.display(entry.label));
        label.setTextSize((Skin.isNeon() || Skin.isCinema()) ? 15 : 13);
        label.setTextColor(Skin.isCinema() ? Skin.CINEMA_TEXT
                : Skin.isNeon() ? Skin.NEON_TEXT : 0xD9FFFFFF);
        label.setTypeface(Skin.bodyTypeface(Skin.isNeon() || Skin.isCinema()));
        if (Skin.isNeon() || Skin.isCinema()) label.setLetterSpacing(0.06f);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setFocusable(false);
        texts.addView(label);

        if (subtitle != null) {
            TextView sub = new TextView(this);
            sub.setText((Skin.isNeon() || Skin.isCinema()) ? subtitle.toUpperCase(Locale.ROOT) : subtitle);
            sub.setTextSize(11);
            sub.setTextColor(Skin.isCinema()
                    ? Skin.withAlpha(Skin.CINEMA_RED_BRIGHT, 220)
                    : Skin.isNeon() ? Skin.withAlpha(Skin.NEON_CYAN, 210)
                    : 0x99FFFFFF);
            sub.setTypeface(Skin.monoTypeface(false));
            sub.setSingleLine(true);
            sub.setFocusable(false);
            texts.addView(sub);
        }

        card.setTag(entry);
        card.setOnFocusChangeListener(focusListener(entry, screen));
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

    private Drawable cardPanelFor(AppEntry entry, boolean focused) {
        if (entry == null) {
            return Skin.isNeon()
                    ? Skin.cardPanel(this, Skin.NEON_AMBER, focused)
                    : focused
                            ? Glass.liquidGlassFocused(this, 20, Glass.LAVANDA)
                            : Glass.liquidGlass(this, 20, Glass.LAVANDA);
        }
        int brand = AppIcons.brandColor(entry.pkg, entry.label, entry.icon);
        return Skin.cardPanel(this, brand, focused);
    }

    /** Foco sem escala (ver cabecalho): painel focado + elevacao + revelar. */
    private View.OnFocusChangeListener focusListener(final AppEntry entry,
                                                     final int screen) {
        return new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(final View v, boolean hasFocus) {
                v.setElevation(hasFocus ? Glass.dp(MainActivity.this, 16) : 0);
                v.setBackground(cardPanelFor(entry, hasFocus));
                if (hasFocus) {
                    if (focusRestored && !rebuilding) {
                        lastFocusRow = screen;
                        lastFocusIndex = Math.max(0, viewsOf(screen).indexOf(v));
                        lastFocusPkg = entry != null ? entry.pkg : null;
                    }
                    if (screen == SCREEN_HOME) revealInRow(favScroll, v);
                    else if (screen == ROW_HOME_RECENTS) {
                        revealInRow(recentHomeScroll, v);
                    } else revealInGrid(screen, v);
                }
            }
        };
    }

    private void revealInRow(final HorizontalScrollView scroll, final View v) {
        if (scroll == null) return; // home Cinema: posteres fixos, sem rolagem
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

    private void revealInGrid(final int screen, final View v) {
        final ScrollView scroll = screen == SCREEN_APPS
                ? appsScrollView : recentsScrollView;
        scroll.post(new Runnable() {
            @Override
            public void run() {
                View row = (View) v.getParent();
                if (row == null) return;
                int margin = Glass.dp(MainActivity.this, 20);
                int top = row.getTop() - margin;
                int bottom = row.getBottom() + margin;
                int sy = scroll.getScrollY();
                int vh = scroll.getHeight();
                if (top < sy) {
                    scroll.smoothScrollTo(0, Math.max(0, top));
                } else if (bottom > sy + vh) {
                    scroll.smoothScrollTo(0, bottom - vh);
                }
            }
        });
    }

    /** Fiacao explicita: fileira de favoritos e grades de 6 colunas. */
    private void wireFocus() {
        boolean cinemaHome = Skin.isCinema();
        for (int i = 0; i < favViews.size(); i++) {
            View v = favViews.get(i);
            // Cima: fileira Recentes da home (outras skins), mesma coluna.
            if (!cinemaHome && !homeRecentViews.isEmpty()) {
                v.setNextFocusUpId(homeRecentViews.get(
                        Math.min(i, homeRecentViews.size() - 1)).getId());
            } else {
                v.setNextFocusUpId(v.getId());
            }
            v.setNextFocusDownId(v.getId());
            if (cinemaHome && favViews.size() > 1) {
                // Loop infinito nos dois sentidos entre os posteres.
                v.setNextFocusLeftId(favViews.get(
                        (i - 1 + favViews.size()) % favViews.size()).getId());
                v.setNextFocusRightId(favViews.get(
                        (i + 1) % favViews.size()).getId());
            } else {
                v.setNextFocusLeftId(i == 0 ? v.getId()
                        : favViews.get(i - 1).getId());
                v.setNextFocusRightId(i == favViews.size() - 1 ? v.getId()
                        : favViews.get(i + 1).getId());
            }
        }
        for (int i = 0; i < homeRecentViews.size(); i++) {
            View v = homeRecentViews.get(i);
            v.setNextFocusUpId(v.getId());
            v.setNextFocusDownId(favViews.isEmpty() ? v.getId()
                    : favViews.get(Math.min(i, favViews.size() - 1)).getId());
            v.setNextFocusLeftId(i == 0 ? v.getId()
                    : homeRecentViews.get(i - 1).getId());
            v.setNextFocusRightId(i == homeRecentViews.size() - 1 ? v.getId()
                    : homeRecentViews.get(i + 1).getId());
        }
        wireGrid(appsViews);
        wireGrid(recentsViews);
    }

    private void wireGrid(List<View> views) {
        int n = views.size();
        for (int i = 0; i < n; i++) {
            View v = views.get(i);
            int col = i % COLS;
            v.setNextFocusLeftId(col == 0 ? v.getId() : views.get(i - 1).getId());
            v.setNextFocusRightId(col == COLS - 1 || i == n - 1 ? v.getId()
                    : views.get(i + 1).getId());
            v.setNextFocusUpId(i - COLS >= 0 ? views.get(i - COLS).getId() : v.getId());
            if (i + COLS < n) {
                v.setNextFocusDownId(views.get(i + COLS).getId());
            } else if (i / COLS < (n - 1) / COLS) {
                // Ultima linha incompleta: desce para o ultimo card.
                v.setNextFocusDownId(views.get(n - 1).getId());
            } else {
                v.setNextFocusDownId(v.getId());
            }
        }
    }

    private void restoreFocus() {
        handler.post(new Runnable() {
            @Override
            public void run() {
                View target = findRestoreTarget();
                if (target == null) {
                    rebuilding = false;
                    return;
                }
                if (target.requestFocus()) {
                    focusRestored = true;
                    rebuilding = false;
                } else {
                    handler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            View t = findRestoreTarget();
                            if (t != null && t.requestFocus()) {
                                focusRestored = true;
                            }
                            rebuilding = false;
                        }
                    }, 300);
                }
            }
        });
    }

    private View findRestoreTarget() {
        List<View> views = viewsOf(lastFocusRow == ROW_HOME_RECENTS
                && currentScreen == SCREEN_HOME
                ? ROW_HOME_RECENTS : currentScreen);
        if (views.isEmpty()) views = favViews;
        if (views.isEmpty()) return null;
        if (lastFocusRow == currentScreen && lastFocusPkg != null) {
            for (View v : views) {
                AppEntry e = (AppEntry) v.getTag();
                if (e != null && lastFocusPkg.equals(e.pkg)) return v;
            }
        }
        int index = (lastFocusRow == currentScreen
                || lastFocusRow == ROW_HOME_RECENTS) ? lastFocusIndex
                : (currentScreen == SCREEN_HOME && Skin.isCinema() ? 1 : 0);
        return views.get(Math.max(0, Math.min(index, views.size() - 1)));
    }

    private void rebuildAndFocus(final int screen, final int index) {
        buildRows();
        handler.post(new Runnable() {
            @Override
            public void run() {
                List<View> views = viewsOf(screen);
                if (views.isEmpty()) {
                    rebuilding = false;
                    return;
                }
                View target = views.get(Math.max(0, Math.min(index, views.size() - 1)));
                lastFocusRow = screen;
                lastFocusIndex = Math.max(0, Math.min(index, views.size() - 1));
                AppEntry e = (AppEntry) target.getTag();
                lastFocusPkg = e != null ? e.pkg : null;
                target.requestFocus();
                rebuilding = false;
            }
        });
    }

    // ------------------------------------------------------------- apps/favoritos

    private List<AppEntry> queryLeanbackApps() {
        List<AppEntry> out = new ArrayList<>();
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            boolean duplicate = false;
            for (AppEntry e : out) {
                if (e.pkg.equals(pkg)) {
                    duplicate = true;
                    break;
                }
            }
            if (duplicate) continue;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
                out.add(new AppEntry(pkg, pm.getApplicationLabel(ai).toString(),
                        pm.getApplicationIcon(ai), bannerOf(pm, pkg)));
            } catch (PackageManager.NameNotFoundException ignored) {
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

    private Drawable bannerOf(PackageManager pm, String pkg) {
        try {
            Intent launch = launchIntent(pkg);
            ActivityInfo activity = launch == null ? null
                    : launch.resolveActivityInfo(pm, 0);
            Drawable banner = activity == null ? null : activity.loadBanner(pm);
            if (banner != null) return banner;
        } catch (RuntimeException ignored) {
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
            getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putLong("hist_" + pkg, System.currentTimeMillis()).apply();
        } catch (Exception ignored) {
        }
        try {
            Intent i = launchIntent(pkg);
            if (i == null) throw new IllegalStateException("sem intent");
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show();
        }
    }

    private Set<String> getFavorites() {
        SharedPreferences prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Set<String> saved = prefs.getStringSet(KEY_FAVS, null);
        if (saved != null) return new LinkedHashSet<>(saved);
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

    private void openSettings(String action) {
        try {
            Intent i = new Intent(action);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show();
        }
    }

    // ------------------------------------------------------------- recentes

    /** Recentes: UsageStats (se permitido) + historico proprio de aberturas. */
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
        final Map<String, Long> times = lastUsed;
        Collections.sort(out, new java.util.Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                long ta = times.containsKey(a.pkg) ? times.get(a.pkg) : 0;
                long tb = times.containsKey(b.pkg) ? times.get(b.pkg) : 0;
                return Long.compare(tb, ta);
            }
        });
        if (out.size() > 18) out = new ArrayList<>(out.subList(0, 18));
        recentTimes = lastUsed;
        return out;
    }

    private String agoText(long t) {
        long diff = System.currentTimeMillis() - t;
        if (diff < 3600_000) return "há " + Math.max(1, diff / 60_000) + " min";
        if (diff < 24 * 3600_000) return "há " + (diff / 3600_000) + " h";
        return "há " + (diff / (24 * 3600_000)) + " d";
    }

    // ------------------------------------------------------------- menus

    /** Menu central focavel (contextual, timer, skins, ajustes). */
    private void showMenu(String title, String[] labels, Runnable[] actions,
                          View returnFocus) {
        if (menuOverlay == null) {
            menuOverlay = new FrameLayout(this);
            menuOverlay.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            menuOverlay.setBackgroundColor(Skin.isCinema() ? 0xB3050000
                    : Skin.isNeon() ? 0xB3070510 : 0xB3050710);
            menuOverlay.setVisibility(View.GONE);
            LinearLayout panel = new LinearLayout(this);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setBackground(Skin.marqueePanel(this, (Skin.isNeon() || Skin.isCinema()) ? 10 : 28));
            FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                    Math.round(screenW * 0.36f), ViewGroup.LayoutParams.WRAP_CONTENT);
            panelLp.gravity = Gravity.CENTER;
            panel.setLayoutParams(panelLp);
            panel.setPadding(Glass.dp(this, 28), Glass.dp(this, (Skin.isNeon() || Skin.isCinema()) ? 34 : 20),
                    Glass.dp(this, 28), Glass.dp(this, 20));
            menuTitleView = new TextView(this);
            menuTitleView.setTextSize((Skin.isNeon() || Skin.isCinema()) ? 28 : 24);
            menuTitleView.setTextColor(Skin.isCinema() ? Skin.CINEMA_TEXT
                    : Skin.isNeon() ? Skin.NEON_AMBER : Color.WHITE);
            menuTitleView.setTypeface(Skin.titleTypeface());
            if (Skin.isNeon() || Skin.isCinema()) menuTitleView.setLetterSpacing(0.1f);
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
        menuTitleView.setText(Skin.display(title));
        menuBox.removeAllViews();
        final List<View> items = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            final Runnable action = actions[i];
            TextView item = menuItem(labels[i]);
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
        wireVertical(items);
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

    private TextView menuItem(String label) {
        final String text = Skin.display(label);
        final TextView item = new TextView(this);
        item.setText(text);
        item.setTextSize((Skin.isNeon() || Skin.isCinema()) ? 20 : 18);
        item.setTextColor(Skin.textPrimary());
        item.setTypeface(Skin.bodyTypeface(Skin.isNeon() || Skin.isCinema()));
        if (Skin.isNeon() || Skin.isCinema()) item.setLetterSpacing(0.06f);
        item.setFocusable(true);
        item.setFocusableInTouchMode(true);
        item.setId(View.generateViewId());
        item.setPadding(Glass.dp(this, 18), Glass.dp(this, 11),
                Glass.dp(this, 18), Glass.dp(this, 11));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Glass.dp(this, 8);
        item.setLayoutParams(lp);
        item.setBackground(Skin.panel(this, (Skin.isNeon() || Skin.isCinema()) ? 8 : 14, false));
        item.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.setBackground(Skin.panel(MainActivity.this,
                        (Skin.isNeon() || Skin.isCinema()) ? 8 : 14, hasFocus));
                v.setElevation(hasFocus ? Glass.dp(MainActivity.this, 6) : 0);
                if (Skin.isNeon() || Skin.isCinema()) {
                    item.setText(hasFocus ? "▶ " + text : text);
                    item.setTextColor(hasFocus
                            ? Skin.isCinema() ? Color.WHITE : Skin.NEON_AMBER
                            : Skin.textPrimary());
                }
            }
        });
        return item;
    }

    private void wireVertical(List<View> items) {
        for (int i = 0; i < items.size(); i++) {
            View v = items.get(i);
            v.setNextFocusUpId(i == 0 ? v.getId() : items.get(i - 1).getId());
            v.setNextFocusDownId(i == items.size() - 1 ? v.getId()
                    : items.get(i + 1).getId());
            v.setNextFocusLeftId(v.getId());
            v.setNextFocusRightId(v.getId());
        }
    }

    private void hideMenu() {
        if (menuOverlay != null) menuOverlay.setVisibility(View.GONE);
        if (menuReturnFocus != null && menuReturnFocus.isShown()) {
            menuReturnFocus.requestFocus();
        }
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
                        Set<String> favs = getFavorites();
                        if (isFav) {
                            favs.remove(entry.pkg);
                            Toast.makeText(MainActivity.this,
                                    R.string.remove_favorite, Toast.LENGTH_SHORT).show();
                        } else {
                            favs.add(entry.pkg);
                            Toast.makeText(MainActivity.this,
                                    R.string.add_favorite, Toast.LENGTH_SHORT).show();
                        }
                        saveFavorites(favs);
                        rebuildAndFocus(currentScreen, lastFocusIndex);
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

    /** Skins: troca persistida + recreate (sem reiniciar o aparelho). */
    private void showSkinsMenu(View returnFocus) {
        int active = Skin.current();
        String[] labels = new String[Skin.NAMES.length + 1];
        Runnable[] actions = new Runnable[Skin.NAMES.length + 1];
        for (int i = 0; i < Skin.NAMES.length; i++) {
            final int skin = i;
            labels[i] = (i == active ? "● " : "○ ") + Skin.NAMES[i]
                    + " — " + Skin.DESCRIPTIONS[i];
            actions[i] = new Runnable() {
                @Override public void run() { applySkin(skin); }
            };
        }
        labels[Skin.NAMES.length] = "Fechar";
        actions[Skin.NAMES.length] = null;
        showMenu("Skins", labels, actions, returnFocus);
    }

    private void applySkin(int skin) {
        if (skin == Skin.current()) {
            Toast.makeText(this, "Skin " + Skin.NAMES[skin] + " já está ativa",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt(KEY_SKIN, skin).apply();
        Toast.makeText(this, "Skin: " + Skin.NAMES[skin], Toast.LENGTH_SHORT).show();
        recreate();
    }

    private void showSettingsMenu(final View returnFocus) {
        String[] labels = {
                "Ajustes do sistema",
                "Wi-Fi",
                "Bluetooth",
                "Skins (atual: " + Skin.name() + ")",
                "Fechar",
        };
        Runnable[] actions = {
                new Runnable() {
                    @Override public void run() {
                        openSettings(Settings.ACTION_SETTINGS);
                    }
                },
                new Runnable() {
                    @Override public void run() {
                        openSettings(Settings.ACTION_WIFI_SETTINGS);
                    }
                },
                new Runnable() {
                    @Override public void run() {
                        openSettings(Settings.ACTION_BLUETOOTH_SETTINGS);
                    }
                },
                new Runnable() {
                    @Override public void run() { showSkinsMenu(returnFocus); }
                },
                null,
        };
        showMenu("Ajustes", labels, actions, returnFocus);
    }

    // ------------------------------------------------------------- timer/tela

    private void showTimerMenu(View returnFocus) {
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
        showMenu("Timer e tela", labels, actions, returnFocus);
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
        if (nightView != null) {
            nightView.setBackgroundColor(0xFF000000);
            nightView.setVisibility(View.VISIBLE);
            nightView.bringToFront();
        }
        Toast.makeText(this, "Timer acabou (não consegui desligar o projetor)",
                Toast.LENGTH_LONG).show();
    }

    // ------------------------------------------------------------- busca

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
        View target = overlayReturnFocus != null && overlayReturnFocus.isShown()
                ? overlayReturnFocus : firstViewOf(currentScreen);
        if (target != null) target.requestFocus();
    }

    private FrameLayout buildSearch() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay.setBackgroundColor(Skin.overlayScrim());
        overlay.setVisibility(View.GONE);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(Skin.marqueePanel(this, (Skin.isNeon() || Skin.isCinema()) ? 10 : 28));
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                Math.round(screenW * 0.9f), Math.round(screenH * 0.88f));
        panelLp.gravity = Gravity.CENTER;
        panel.setLayoutParams(panelLp);
        panel.setPadding(Glass.dp(this, 36), Glass.dp(this, (Skin.isNeon() || Skin.isCinema()) ? 36 : 22),
                Glass.dp(this, 36), Glass.dp(this, 22));
        overlay.addView(panel);

        TextView title = new TextView(this);
        title.setText(Skin.display("Buscar"));
        title.setTextSize((Skin.isNeon() || Skin.isCinema()) ? 36 : 32);
        title.setTextColor(Skin.isCinema() ? Skin.CINEMA_TEXT
                : Skin.isNeon() ? Skin.NEON_AMBER : Color.WHITE);
        title.setTypeface(Skin.titleTypeface());
        if (Skin.isNeon() || Skin.isCinema()) title.setLetterSpacing(0.12f);
        title.setFocusable(false);
        panel.addView(title);

        searchQueryView = new TextView(this);
        searchQueryView.setTextSize(26);
        searchQueryView.setTextColor(Skin.accent());
        searchQueryView.setTypeface(Skin.monoTypeface(true));
        searchQueryView.setSingleLine(true);
        searchQueryView.setEllipsize(TextUtils.TruncateAt.START);
        searchQueryView.setFocusable(false);
        searchQueryView.setPadding(Glass.dp(this, 18), Glass.dp(this, 10),
                Glass.dp(this, 18), Glass.dp(this, 10));
        searchQueryView.setBackground(Skin.panel(this, (Skin.isNeon() || Skin.isCinema()) ? 8 : 14, false));
        LinearLayout.LayoutParams qLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qLp.topMargin = Glass.dp(this, 12);
        qLp.bottomMargin = Glass.dp(this, 16);
        searchQueryView.setLayoutParams(qLp);
        panel.addView(searchQueryView);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL);
        body.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        panel.addView(body);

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
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        body.addView(resultsScroll);

        TextView hint = new TextView(this);
        hint.setText("Dica: também dá para digitar pelo teclado do Lil Controller. "
                + "A busca dentro de cada app depende do app; o YouTube abre já buscando.");
        hint.setTextSize(14);
        hint.setTextColor(Skin.textSecondary());
        hint.setTypeface(Skin.bodyTypeface(false));
        hint.setFocusable(false);
        hint.setPadding(0, Glass.dp(this, 12), 0, 0);
        panel.addView(hint);
        return overlay;
    }

    private View searchKey(String label, final Runnable action) {
        final TextView key = new TextView(this);
        key.setText(Skin.display(label));
        key.setTextSize(label.length() > 1 ? 17 : 22);
        key.setTextColor(Skin.textPrimary());
        key.setTypeface(Skin.monoTypeface(true));
        key.setGravity(Gravity.CENTER);
        key.setFocusable(true);
        key.setFocusableInTouchMode(true);
        key.setId(View.generateViewId());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lp.rightMargin = Glass.dp(this, 6);
        lp.bottomMargin = Glass.dp(this, 6);
        key.setLayoutParams(lp);
        key.setBackground(Skin.panel(this, (Skin.isNeon() || Skin.isCinema()) ? 6 : 12, false));
        key.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.setBackground(Skin.panel(MainActivity.this,
                        (Skin.isNeon() || Skin.isCinema()) ? 6 : 12, hasFocus));
                v.setElevation(hasFocus ? Glass.dp(MainActivity.this, 6) : 0);
                key.setTextColor(hasFocus && Skin.isCinema() ? Color.WHITE
                        : hasFocus && Skin.isNeon()
                        ? Skin.NEON_AMBER : Skin.textPrimary());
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
            TextView yt = searchResultItem("Buscar no YouTube: " + term,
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
                                        "market://search?q="
                                                + URLEncoder.encode(term, "UTF-8")));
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
        for (int i = 0; i < results.size(); i++) {
            View v = results.get(i);
            v.setNextFocusUpId(i == 0 ? v.getId() : results.get(i - 1).getId());
            v.setNextFocusDownId(i == results.size() - 1 ? v.getId()
                    : results.get(i + 1).getId());
            v.setNextFocusRightId(v.getId());
            if (searchFirstKey != null) v.setNextFocusLeftId(searchFirstKey.getId());
        }
        if (!results.isEmpty()) {
            for (View key : searchKeys) {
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
        TextView item = menuItem(label);
        item.setTextSize(19);
        item.setSingleLine(true);
        item.setEllipsize(TextUtils.TruncateAt.END);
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

    // ------------------------------------------------- tutorial Lil Controller

    private void showControllerTutorial() {
        if (tutorialOverlay == null) {
            tutorialOverlay = buildControllerTutorial();
            root.addView(tutorialOverlay);
        }
        tutorialOverlay.setVisibility(View.VISIBLE);
        tutorialOverlay.bringToFront();
        if (tutorialScroll != null) tutorialScroll.scrollTo(0, 0);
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
        View target = overlayReturnFocus != null && overlayReturnFocus.isShown()
                ? overlayReturnFocus : firstViewOf(currentScreen);
        if (target != null) target.requestFocus();
    }

    private TextView tutorialStep(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(18);
        tv.setLineSpacing(0, 1.15f);
        tv.setTextColor(Skin.textPrimary());
        tv.setTypeface(Skin.bodyTypeface(false));
        tv.setFocusable(true);
        tv.setFocusableInTouchMode(true);
        tv.setId(View.generateViewId());
        tv.setPadding(Glass.dp(this, 18), Glass.dp(this, 12),
                Glass.dp(this, 18), Glass.dp(this, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Glass.dp(this, 8);
        tv.setLayoutParams(lp);
        tv.setBackground(Skin.panel(this, (Skin.isNeon() || Skin.isCinema()) ? 8 : 14, false));
        tv.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.setBackground(Skin.panel(MainActivity.this,
                        (Skin.isNeon() || Skin.isCinema()) ? 8 : 14, hasFocus));
                v.setElevation(hasFocus ? Glass.dp(MainActivity.this, 6) : 0);
            }
        });
        return tv;
    }

    private FrameLayout buildControllerTutorial() {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay.setBackgroundColor(Skin.overlayScrim());
        overlay.setVisibility(View.GONE);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setBackground(Skin.marqueePanel(this, (Skin.isNeon() || Skin.isCinema()) ? 10 : 28));
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                Math.round(screenW * 0.86f), Math.round(screenH * 0.88f));
        panelLp.gravity = Gravity.CENTER;
        panel.setLayoutParams(panelLp);
        panel.setPadding(Glass.dp(this, 36), Glass.dp(this, (Skin.isNeon() || Skin.isCinema()) ? 38 : 22),
                Glass.dp(this, 36), Glass.dp(this, 22));
        overlay.addView(panel);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        leftLp.rightMargin = Glass.dp(this, 36);
        left.setLayoutParams(leftLp);
        panel.addView(left);

        TextView title = new TextView(this);
        title.setText(Skin.display("Lil Controller"));
        title.setTextSize((Skin.isNeon() || Skin.isCinema()) ? 38 : 34);
        title.setTextColor(Skin.isCinema() ? Skin.CINEMA_TEXT
                : Skin.isNeon() ? Skin.NEON_AMBER : Color.WHITE);
        title.setTypeface(Skin.titleTypeface());
        if (Skin.isNeon() || Skin.isCinema()) title.setLetterSpacing(0.1f);
        title.setFocusable(false);
        left.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Controle o projetor pelo celular: D-pad, mídia, "
                + "teclado e atalhos, sem precisar do controle físico. "
                + "Use o D-pad para descer pelos passos.");
        subtitle.setTextSize(17);
        subtitle.setLineSpacing(0, 1.15f);
        subtitle.setTextColor(Skin.textSecondary());
        subtitle.setTypeface(Skin.bodyTypeface(false));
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
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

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

        LinearLayout qrCol = new LinearLayout(this);
        qrCol.setOrientation(LinearLayout.VERTICAL);
        qrCol.setGravity(Gravity.CENTER_HORIZONTAL);
        qrCol.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        panel.addView(qrCol);

        FrameLayout qrCard = new FrameLayout(this);
        qrCard.setBackground((Skin.isNeon() || Skin.isCinema())
                ? Skin.panel(this, 8, false)
                : Glass.liquidGlass(this, 20, Glass.NEUTRO));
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
        qrLabel.setTextColor(Skin.textSecondary());
        qrLabel.setTypeface(Skin.bodyTypeface(false));
        qrLabel.setGravity(Gravity.CENTER);
        qrLabel.setFocusable(false);
        qrLabel.setPadding(0, Glass.dp(this, 8), 0, Glass.dp(this, 10));
        qrCol.addView(qrLabel);

        TextView linkHint = new TextView(this);
        linkHint.setText("Sem câmera? Digite este endereço\nno navegador do celular:");
        linkHint.setTextSize(15);
        linkHint.setLineSpacing(0, 1.15f);
        linkHint.setTextColor(Skin.textSecondary());
        linkHint.setTypeface(Skin.bodyTypeface(false));
        linkHint.setGravity(Gravity.CENTER);
        linkHint.setFocusable(false);
        qrCol.addView(linkHint);

        TextView link = new TextView(this);
        link.setText("github.com/robyy2k/\nlil-tv/releases");
        link.setTextSize(19);
        link.setLineSpacing(0, 1.15f);
        link.setTextColor(Skin.accent());
        link.setTypeface(Skin.monoTypeface(true));
        link.setGravity(Gravity.CENTER);
        link.setFocusable(false);
        link.setPadding(Glass.dp(this, 16), Glass.dp(this, 8),
                Glass.dp(this, 16), Glass.dp(this, 8));
        link.setBackground(Skin.panel(this, (Skin.isNeon() || Skin.isCinema()) ? 8 : 14, false));
        LinearLayout.LayoutParams linkLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        linkLp.topMargin = Glass.dp(this, 8);
        linkLp.bottomMargin = Glass.dp(this, 10);
        link.setLayoutParams(linkLp);
        qrCol.addView(link);

        View spacer = new View(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(1, 0, 1f));
        spacer.setFocusable(false);
        qrCol.addView(spacer);

        TextView close = new TextView(this);
        close.setText(Skin.display("Fechar"));
        close.setTextSize(18);
        close.setTextColor(Skin.textPrimary());
        close.setTypeface(Skin.bodyTypeface(true));
        close.setGravity(Gravity.CENTER);
        close.setFocusable(true);
        close.setFocusableInTouchMode(true);
        close.setId(View.generateViewId());
        close.setPadding(Glass.dp(this, 44), Glass.dp(this, 11),
                Glass.dp(this, 44), Glass.dp(this, 11));
        close.setBackground(Skin.panel(this, (Skin.isNeon() || Skin.isCinema()) ? 8 : 14, false));
        close.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                v.setBackground(Skin.panel(MainActivity.this,
                        (Skin.isNeon() || Skin.isCinema()) ? 8 : 14, hasFocus));
                v.setElevation(hasFocus ? Glass.dp(MainActivity.this, 6) : 0);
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

        for (int i = 0; i < stepViews.size(); i++) {
            TextView tv = stepViews.get(i);
            tv.setNextFocusUpId(i == 0 ? tv.getId() : stepViews.get(i - 1).getId());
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

    // ------------------------------------------------------------- fundo/showcase

    private void requestStoragePermission() {
        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQ_STORAGE);
        }
    }

    private void loadWallpaper() {
        if (Skin.isCinema()) return; // fundo preto proprio, sem foto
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
            root.setBackground(Skin.fallbackBackground());
        }
    }

    private void initShowcase() {
        if (Skin.isCinema()) return; // sem filmes girando nesta skin
        showcaseFiles.clear();
        for (String[] item : SHOWCASE) {
            File f = new File(SHOWCASE_DIR + item[1]);
            if (f.exists() && f.length() > 0) showcaseFiles.add(item[1]);
        }
        if (showcaseFiles.isEmpty()) {
            showcaseTitle.setText((Skin.isNeon() || Skin.isCinema()) ? "LIL TV" : "");
            showcaseSummary.setText((Skin.isNeon() || Skin.isCinema())
                    ? "Escolha um favorito ou abra o menu com ◀" : "");
            return;
        }
        startShowcase();
    }

    private void startShowcase() {
        if (Skin.isCinema()) return;
        if (showcaseRunning || showcaseFiles.isEmpty()) return;
        if (showcaseIndex < 0) {
            // Primeira imagem entra mesmo com a rotacao parada.
            showcaseRunning = true;
            handler.removeCallbacks(showcaseRunnable);
            handler.post(showcaseRunnable);
            return;
        }
        if (showcaseIntervalMs <= 0) return;
        showcaseRunning = true;
        handler.removeCallbacks(showcaseRunnable);
        handler.postDelayed(showcaseRunnable, showcaseIntervalMs);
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
            if (showcaseIntervalMs > 0) {
                handler.postDelayed(showcaseRunnable, showcaseIntervalMs);
            } else {
                showcaseRunning = false;
            }
        }
    };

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

    private void applyShowcase(Bitmap bmp, int fileIdx) {
        final ImageView back = showcaseFrontIsA ? showcaseB : showcaseA;
        final ImageView front = showcaseFrontIsA ? showcaseA : showcaseB;
        Bitmap oldBack = showcaseFrontIsA ? showcaseBmpB : showcaseBmpA;
        if (oldBack != null && !oldBack.isRecycled()) oldBack.recycle();
        if (showcaseFrontIsA) showcaseBmpB = bmp;
        else showcaseBmpA = bmp;
        back.setImageBitmap(bmp);
        back.setAlpha(0f);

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

    // ------------------------------------------------------------- clima

    private final Runnable weatherRunnable = new Runnable() {
        @Override
        public void run() {
            fetchWeather();
            handler.postDelayed(weatherRunnable, 30 * 60_000);
        }
    };

    /** Clima de Sao Luis via Open-Meteo (sem chave), cache em prefs. */
    private void fetchWeather() {
        String cached = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("weather_text", null);
        if (cached != null && weatherView != null) {
            weatherView.setText(weatherForSkin(cached));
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
                                weatherView.setText(weatherForSkin(text));
                                weatherView.setVisibility(View.VISIBLE);
                            }
                        }
                    });
                } catch (Exception ignored) {
                }
            }
        }).start();
    }

    /** Na Cinema o clima vira "SAO LUIS · 27°", como na previa. */
    private String weatherForSkin(String text) {
        if (!Skin.isCinema() || text == null) return text;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("([0-9]+)°C").matcher(text);
        return m.find() ? "SÃO LUÍS · " + m.group(1) + "°" : text;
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
            hwTemp.setText(label("Temp ", temp < 0 ? "—" : temp + "°C"));
            hwCpu.setText(label("CPU ", cpu < 0 ? "—" : cpu + "%"));
            hwRam.setText(label("RAM ", ram < 0 ? "—" : ram + "%"));
            hwEspaco.setText(label("Espaço ", espaco < 0 ? "—" : espaco + "%"));
            hwNet.setText(label("Internet ", netText));
            hwTemp.setTextColor(temp > 85 ? 0xFFF87171
                    : Skin.isCinema() ? Skin.withAlpha(Skin.CINEMA_RED_BRIGHT, 200)
                    : Skin.isNeon() ? Skin.withAlpha(Skin.NEON_CYAN, 200) : 0xCCFFFFFF);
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
        }
    }

    private String label(String prefix, String value) {
        String s = prefix + value;
        return (Skin.isNeon() || Skin.isCinema()) ? s.toUpperCase(Locale.ROOT) : s;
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
                            hwNet.setText(label("Internet ", netText));
                            netRunning = false;
                        }
                    });
                } catch (final Exception e) {
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            netText = "—";
                            hwNet.setText(label("Internet ", netText));
                            netRunning = false;
                        }
                    });
                }
            }
        }).start();
    }
}
