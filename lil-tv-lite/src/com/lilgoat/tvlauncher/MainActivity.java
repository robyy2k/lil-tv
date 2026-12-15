package com.lilgoat.tvlauncher;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Lil TV Lite — tela inicial minimalista para TV Box fraco (1 GB RAM).
 * Uma tela só: 4 apps grandes, relógio, Apps / Ajustes / Lil Controller.
 * Sem internet, sem serviços, sem permissões.
 */
public class MainActivity extends Activity {

    /** Candidatos aos 4 cards grandes: mostra os primeiros instalados no aparelho. */
    private static final String[][] APPS = {
            {"Globoplay", "com.globo.globotv"},
            {"YouTube", "com.google.android.youtube.tv"},
            {"YouCine", "com.world.youcinetv"},
            {"Claro TV", "br.com.claro.now.smarttvclient"},
            {"Netflix", "com.netflix.ninja"},
            {"Prime Video", "com.amazon.amazonvideo.livingroom"},
            {"Disney+", "com.disney.disneyplus"},
            {"Max", "com.wbd.stream"},
            {"Spotify", "com.spotify.tv.android"},
            {"Plex", "com.plexapp.android"},
    };

    private boolean isInstalled(String pkg) {
        try { return getPackageManager().getApplicationInfo(pkg, 0).enabled; }
        catch (Exception e) { return false; }
    }

    /** IP local do aparelho na rede de casa (pra digitar no Lil Controller). */
    private String localIp() {
        try {
            java.util.Enumeration<java.net.NetworkInterface> ifs =
                    java.net.NetworkInterface.getNetworkInterfaces();
            String fallback = null;
            while (ifs.hasMoreElements()) {
                java.net.NetworkInterface ni = ifs.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                java.util.Enumeration<java.net.InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    java.net.InetAddress a = addrs.nextElement();
                    if (a instanceof java.net.Inet4Address && !a.isLoopbackAddress()) {
                        String ip = a.getHostAddress();
                        if (ip.startsWith("192.168.") || ip.startsWith("10.")
                                || ip.startsWith("172.")) return ip;
                        if (fallback == null) fallback = ip;
                    }
                }
            }
            if (fallback != null) return fallback;
        } catch (Exception ignored) { }
        return "sem rede";
    }

    private float u; // unidade: largura da tela / 1280
    private TextView clock, date;
    private FrameLayout root;
    private View overlay;
    private View lastFocus;
    private final Handler handler = new Handler();
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            updateClock();
            handler.postDelayed(this, 20000);
        }
    };

    private int px(float v) { return Math.round(v * u); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        u = getResources().getDisplayMetrics().widthPixels / 1280f;
        if (u <= 0) u = 1f;

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(10, 10, 14));
        root.addView(buildHome());
        setContentView(root);
    }

    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    // ---------- tela principal ----------

    private View buildHome() {
        FrameLayout home = new FrameLayout(this);

        TextView title = text("Lil TV", 30, Color.rgb(240, 240, 245), true);
        FrameLayout.LayoutParams tp = lp(px(70), px(44));
        home.addView(title, tp);
        TextView sub = text("Lite", 20, Color.rgb(120, 120, 135), false);
        home.addView(sub, lp(px(70), px(88)));

        clock = text("", 44, Color.rgb(240, 240, 245), true);
        clock.setGravity(Gravity.RIGHT);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(px(320), ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.gravity = Gravity.TOP | Gravity.RIGHT;
        cp.setMargins(0, px(36), px(70), 0);
        home.addView(clock, cp);

        date = text("", 20, Color.rgb(150, 150, 160), false);
        date.setGravity(Gravity.RIGHT);
        FrameLayout.LayoutParams dp = new FrameLayout.LayoutParams(px(420), ViewGroup.LayoutParams.WRAP_CONTENT);
        dp.gravity = Gravity.TOP | Gravity.RIGHT;
        dp.setMargins(0, px(96), px(70), 0);
        home.addView(date, dp);

        // 4 apps grandes
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        List<View> cards = new ArrayList<>();
        List<String[]> shown = new ArrayList<>();
        android.content.SharedPreferences prefs =
                getSharedPreferences("lite", MODE_PRIVATE);
        for (int i = 0; i < 4; i++) {
            String pkg = prefs.getString("slot" + i + "_pkg", null);
            String label = prefs.getString("slot" + i + "_label", null);
            if (pkg != null && label != null && isInstalled(pkg)) {
                shown.add(new String[]{label, pkg});
            }
        }
        for (String[] app : APPS) {
            boolean dup = false;
            for (String[] x : shown) if (x[1].equals(app[1])) dup = true;
            if (!dup && shown.size() < 4 && isInstalled(app[1])) shown.add(app);
        }
        if (shown.isEmpty()) {
            for (int i = 0; i < 4 && i < APPS.length; i++) shown.add(APPS[i]);
        }
        for (int idx = 0; idx < shown.size(); idx++) {
            String[] app = shown.get(idx);
            final int slot = idx;
            View card = appCard(app[0], app[1], 262, 168, 24);
            card.setOnLongClickListener(v -> { showPicker(slot); return true; });
            cards.add(card);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.setMargins(px(12), 0, px(12), 0);
            row.addView(card, p);
        }
        FrameLayout.LayoutParams rp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        rp.setMargins(0, px(228), 0, 0);
        home.addView(row, rp);

        // fileira de baixo
        LinearLayout pills = new LinearLayout(this);
        pills.setOrientation(LinearLayout.HORIZONTAL);
        pills.setGravity(Gravity.CENTER);
        View bTv = pill("TV ao vivo");
        View bApps = pill("Apps");
        View bSettings = pill("Ajustes");
        View bController = pill("Lil Controller");
        List<View> pillList = new ArrayList<>();
        if (isInstalled("com.lilgoat.tvaovivo")) pillList.add(bTv);
        pillList.add(bApps);
        pillList.add(bSettings);
        pillList.add(bController);
        for (View b : pillList) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(px(220), px(62));
            p.setMargins(px(10), 0, px(10), 0);
            pills.addView(b, p);
        }
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        pp.setMargins(0, px(500), 0, 0);
        home.addView(pills, pp);

        TextView hint = text("Controle pelo celular: Lil Controller  •  " + localIp(),
                19, Color.rgb(130, 130, 145), false);
        hint.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        hp.setMargins(0, px(636), 0, 0);
        home.addView(hint, hp);

        // navegação explícita
        for (View b : pillList) b.setId(View.generateViewId());
        for (int i = 0; i < cards.size(); i++) {
            View c = cards.get(i);
            c.setId(View.generateViewId());
            if (i > 0) c.setNextFocusLeftId(cards.get(i - 1).getId());
            if (i < cards.size() - 1) c.setNextFocusRightId(cards.get(i + 1).getId());
            c.setNextFocusDownId(pillList.get(Math.min(i, pillList.size() - 1)).getId());
            c.setNextFocusUpId(c.getId());
        }
        View[] pillRow = pillList.toArray(new View[0]);
        for (int i = 0; i < pillRow.length; i++) {
            pillRow[i].setNextFocusUpId(cards.get(Math.min(i, cards.size() - 1)).getId());
            pillRow[i].setNextFocusDownId(pillRow[i].getId());
            pillRow[i].setNextFocusLeftId(pillRow[Math.max(0, i - 1)].getId());
            pillRow[i].setNextFocusRightId(pillRow[Math.min(pillRow.length - 1, i + 1)].getId());
        }

        bTv.setOnClickListener(v -> launch("com.lilgoat.tvaovivo"));
        bApps.setOnClickListener(v -> showApps());
        bSettings.setOnClickListener(v -> openSettings());
        bController.setOnClickListener(v -> showController());

        cards.get(0).requestFocus();
        return home;
    }

    private View appCard(String label, String pkg, int w, int h, int labelSize) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setFocusable(true);
        box.setClickable(true);
        box.setPadding(px(6), px(6), px(6), px(6));
        box.setBackground(cardBg(false));

        FrameLayout imgWrap = new FrameLayout(this);
        ImageView img = new ImageView(this);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Drawable banner = null;
        try {
            banner = getPackageManager().getApplicationBanner(pkg);
        } catch (Exception ignored) { }
        if (banner != null) {
            img.setImageDrawable(banner);
        } else {
            try {
                img.setImageDrawable(getPackageManager().getApplicationIcon(pkg));
                img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            } catch (Exception ignored) { }
        }
        imgWrap.addView(img, new FrameLayout.LayoutParams(px(w), px(h)));
        imgWrap.setClipToOutline(true);
        imgWrap.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), px(18));
            }
        });
        box.addView(imgWrap);

        TextView name = text(label, labelSize, Color.rgb(235, 235, 240), true);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        np.setMargins(0, px(10), 0, 0);
        box.addView(name, np);

        box.setOnFocusChangeListener((v, focused) -> {
            v.setBackground(cardBg(focused));
            v.animate().scaleX(focused ? 1.05f : 1f).scaleY(focused ? 1.05f : 1f)
                    .setDuration(120).start();
        });
        box.setOnClickListener(v -> launch(pkg));
        return box;
    }

    private View pill(String label) {
        TextView t = text(label, 22, Color.rgb(220, 220, 228), false);
        t.setGravity(Gravity.CENTER);
        t.setFocusable(true);
        t.setClickable(true);
        t.setId(View.generateViewId());
        t.setBackground(pillBg(false));
        t.setOnFocusChangeListener((v, focused) -> {
            v.setBackground(pillBg(focused));
            ((TextView) v).setTextColor(focused ? Color.WHITE : Color.rgb(220, 220, 228));
        });
        return t;
    }

    private GradientDrawable cardBg(boolean focused) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(px(22));
        g.setColor(Color.TRANSPARENT);
        g.setStroke(px(focused ? 4 : 1), focused ? Color.WHITE : Color.rgb(40, 40, 50));
        return g;
    }

    private GradientDrawable pillBg(boolean focused) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(px(31));
        g.setColor(focused ? Color.rgb(52, 52, 66) : Color.rgb(28, 28, 36));
        g.setStroke(px(focused ? 3 : 1), focused ? Color.WHITE : Color.rgb(44, 44, 56));
        return g;
    }

    // ---------- overlays ----------

    private void showOverlay(View content) {
        closeOverlay();
        lastFocus = getCurrentFocus();
        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackgroundColor(Color.argb(242, 8, 8, 12));
        wrap.addView(content);
        overlay = wrap;
        root.addView(wrap, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void closeOverlay() {
        if (overlay != null) {
            root.removeView(overlay);
            overlay = null;
            if (lastFocus != null) lastFocus.requestFocus();
        }
    }

    private void showApps() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(px(70), px(48), px(70), px(40));
        col.addView(text("Apps", 34, Color.WHITE, true));

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(5);
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> list = getPackageManager().queryIntentActivities(q, 0);
        for (ResolveInfo ri : list) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            String label = ri.loadLabel(getPackageManager()).toString();
            View card = appCard(label, pkg, 196, 112, 19);
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.setMargins(px(10), px(14), px(10), px(6));
            grid.addView(card, p);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(grid);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        sp.setMargins(0, px(24), 0, 0);
        col.addView(scroll, sp);

        showOverlay(col);
        if (grid.getChildCount() > 0) grid.getChildAt(0).requestFocus();
    }

    /** Segurar OK num card grande: escolher qual app fica naquele lugar. */
    private void showPicker(final int slot) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(px(70), px(48), px(70), px(40));
        col.addView(text("Escolher app deste lugar", 34, Color.WHITE, true));
        col.addView(text("Toque num app pra ele ficar no card grande. VOLTAR cancela.",
                20, Color.rgb(150, 150, 160), false));

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(5);
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> list = getPackageManager().queryIntentActivities(q, 0);
        for (ResolveInfo ri : list) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            String label = ri.loadLabel(getPackageManager()).toString();
            View card = appCard(label, pkg, 196, 112, 19);
            card.setOnClickListener(v -> {
                getSharedPreferences("lite", MODE_PRIVATE).edit()
                        .putString("slot" + slot + "_pkg", pkg)
                        .putString("slot" + slot + "_label", label)
                        .apply();
                recreate();
            });
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.setMargins(px(10), px(14), px(10), px(6));
            grid.addView(card, p);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(grid);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        sp.setMargins(0, px(24), 0, 0);
        col.addView(scroll, sp);

        showOverlay(col);
        if (grid.getChildCount() > 0) grid.getChildAt(0).requestFocus();
    }

    private void showController() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(px(90), px(60), px(90), px(60));

        ImageView qr = new ImageView(this);
        qr.setImageResource(R.drawable.qr_lil_controller);
        qr.setBackgroundColor(Color.WHITE);
        qr.setPadding(px(16), px(16), px(16), px(16));
        row.addView(qr, new LinearLayout.LayoutParams(px(380), px(380)));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.setMargins(px(60), 0, 0, 0);
        row.addView(col, cp);

        col.addView(text("Controle pelo celular", 38, Color.WHITE, true));
        TextView steps = text(
                "1. Aponte a câmera do celular pro QR code\n" +
                "   ou baixe em github.com/robyy2k/lil-tv/releases\n\n" +
                "2. Instale o Lil Controller no celular,\n" +
                "   na mesma rede Wi-Fi desta TV\n\n" +
                "3. Na aba Mais do Lil Controller,\n" +
                "   digite o IP desta TV:",
                23, Color.rgb(205, 205, 215), false);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stp.setMargins(0, px(28), 0, 0);
        col.addView(steps, stp);

        TextView ip = text(localIp(), 46, Color.WHITE, true);
        LinearLayout.LayoutParams ipp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ipp.setMargins(0, px(22), 0, 0);
        col.addView(ip, ipp);

        TextView note = text("Na primeira conexão, aceite o pedido de\n" +
                "autorização que aparece nesta TV.\n\nVOLTAR fecha esta tela.",
                21, Color.rgb(150, 150, 160), false);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        np.setMargins(0, px(26), 0, 0);
        col.addView(note, np);

        row.setFocusable(true);
        showOverlay(row);
        row.requestFocus();
    }

    // ---------- ações ----------

    private void launch(String pkg) {
        PackageManager pm = getPackageManager();
        Intent i = pm.getLeanbackLaunchIntentForPackage(pkg);
        if (i == null) i = pm.getLaunchIntentForPackage(pkg);
        if (i != null) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        }
    }

    private void openSettings() {
        try {
            startActivity(new Intent().setComponent(
                    new ComponentName("com.android.tv.settings", "com.android.tv.settings.MainSettings")));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) { }
        }
    }

    private void updateClock() {
        Locale pt = new Locale("pt", "BR");
        clock.setText(new SimpleDateFormat("HH:mm", pt).format(new Date()));
        date.setText(new SimpleDateFormat("EEEE, d 'de' MMMM", pt).format(new Date()));
    }

    private TextView text(String s, float sizePx, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx * u);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private FrameLayout.LayoutParams lp(int x, int y) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(x, y, 0, 0);
        return p;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (overlay != null) {
                closeOverlay();
                return true;
            }
            return true; // tela inicial: VOLTAR não sai
        }
        return super.onKeyDown(keyCode, event);
    }
}
