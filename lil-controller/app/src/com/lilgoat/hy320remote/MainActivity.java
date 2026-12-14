package com.lilgoat.hy320remote;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final int BG = 0xFF0B0B10;
    private static final int CARD = 0xFF1B1B24;
    private static final int CARD2 = 0xFF23232F;
    private static final int BTN = 0xFF262633;
    private static final int BTN2 = 0xFF2E2E3D;
    private static final int BORDER = 0xFF343444;
    private static final int ACCENT = 0xFF8B5CF6;
    private static final int ACCENT2 = 0xFFD946EF;
    private static final int TEXT = 0xFFF5F5F8;
    private static final int MUTED = 0xFFA3A3B2;
    private static final int GREEN = 0xFF34D399;
    private static final int AMBER = 0xFFFBBF24;
    private static final int RED = 0xFFF87171;

    private AdbClient adb;
    private AdbClient adbRaw;
    private volatile AdbClient.RawStream rawStream;
    private volatile boolean injectorMode = false;

    /** Injetor de teclas (dex) p/ aparelhos onde o SELinux bloqueia /dev/input (ex.: IZY01). */
    private static final String INJECT_JAR_B64 =
            "UEsDBBQAAAAIAMCajl0xdglSnQYAAIwLAAALABwAY2xhc3Nlcy5kZXhVVAkAAwhsIGsIbCBrdXgLAAEEAAAAAAT+/wAAbZZfbBtF"
            + "Hsd/s7v2Out1st60SRp6YNyGS2kSp2nTpEnhStOA3DqA0jZSC5y09o6bJfba8dpOCncVd0iI0x0gkBCIB8SfSvSBk+4BCYQELyDB"
            + "A0Lonu8kTj0kHorE0x1ISPCd2bXjAht98vv5N7+Z+c13Z3fH5dvG9OF5mvlmM3HwAnFr6fXZN+yx9NqNT55nf3nyrb8liepEtL12"
            + "xKbo+tQgWqIwvgf8gRGJxi9hVdj3FKJh2C9gEaKnEfyvTnQN9rE40Z/B0+Cv4DnwKngdXAXXwDvgffAh+Aj8G3wH0hhjEtwHfg8e"
            + "By+Aq+Bd8Dm4Dv4PkgmiO8ACWAOPgBIogwBsgcfAs+BN8B74AHwNfgDDfUS3gQkwDebACXAanAcO4GALXAFPgefAi+AVcBX8HbwL"
            + "PgSfgs/Bv8B1cANAHooBTEcmSIF+MAAskKZQ10GwC+wGQxRqOxJpPwpuAXvBbSAL9oH9YIzC+yGukXg4F4t+90VzZxCPR/OLy4h8"
            + "ka9H9UzAT0Z1HYnyrZ58UefxKEfUeioe1rIryslEfgHx2yPf7fErPf5Ij9+Mh+vZ3TPXSJTTjypvlfokaEZag+ZJaGrIXAV/E9IO"
            + "0JzUgdHv5JqTsl2Xagur06LUw4zmMGhS2n5akFpoNCVtH01HehyTNkb3SE3C+QYwQ07qYtFRadN0XFqd7pYa9cu8NOq9U1qd7pJ6"
            + "xWmWwr3AIo3FpYF/YOgXw+GxPk1W/FUs1CabipGt2wn7e9uwk4MmY/oX2n+060rMIiWepnZKjJBOMWJy3BuxcMy61S+rTyKqgW8R"
            + "/1rsI+MAbVpi9aaxF1Xvt4bkqkfZIfKnk9hnpjFKRxAflnGb+dNDUfS3sqfMVsalr5CpiBGEHVUPyhGmFVP2FjOIvpYBawn9TNrL"
            + "NCpCgv2ZIdx9k40qh2WfDDOpyBSM+xvyM31oE798K4HKs0ynrNJHRZVRPaNjF9QzMWT4VhytpjKvXIFvyxp8yxI7Q51XVRr/dlS9"
            + "A6Ol0cNUbPVeTVE3LXGfDe32Mft/9vBcq4/uVRRdRNFLGVdYcVM+ScmEPXa4OEb7Vodp8wSjl5fM+Epc9E+hXfq6WNtrSjfjPlNb"
            + "0boZ6orayRh/e9/5KOekqawosU6O8MOc2PgrKaWoKpTV0jQaE+scpHOofReeb9/ajZqxNuiyD+qFuih0gJ74sZ/aqPa8uPcs9Rm7"
            + "U5X3XOxpk9HEGbZnwGNDA8we2L74sXfmpYveP19iafy2WDrNBgeivWhF74/OO6NjFblPh7v7VZG5Q/JJYN2snUtEEpFNRnaE4sc9"
            + "32veTdry6mqGWJ6UfIFSef9RXmrWGlOPOm2H2GliBVIKeTIKnZZF0gqn80gvFEgt4N9IwfHdRs1zc7Ugd/Zy0OTVpUqttLFIe7ot"
            + "bY9v5fJ+vdVcbnO/uUjDNzed4ZejhtGC61Ta3kbO8f1a02l6NT93br1R2woWMZOoKufVcidb5TJvcHeVOy5HSbu7LXKSs80Gd6qL"
            + "dMuvhX/Z58GG53f7WN1wJzEdRiqOfym3VHGCoNtXhpa3S7wu6lykwZ5w3m/yS6K73RN8oChEvDmGiT3/klDr57GTLa/i/nyIUGEh"
            + "1E6swcsVjJtb4c31mrtIsdXle05dIO3chQeXia1Rcu00bll4kbJWIHaR7Id+uazBh36l1puCnWLVh4ODdCC6h1PrTsPdchp8yhMy"
            + "T+Wl2iuO70CA/WebrSLZndRaMJU/6flYFu3piZ3ljbZX4lEfijv1OvddSjqB0LFRdkqcFN6mWLnSCtZJL9ca9ztVTolLvCmLpz54"
            + "4frJgBsNSIrnk+XJvbuz/ygmC6W457drG5x0L1iu1puXSas6yFdraEvUnUbAMTvpdbE/Kj4lsEPcgudzigX1ioecZi0UhDSYKpkt"
            + "bIQqX/EqFS+gWNuptDC4NA+U6VV25cqp+cezRae0gcVlF7Iu385OZEu1at2ryK0+Wa25HA0NXuFOwNG47gSTpXVe2gha1SC7UHYq"
            + "AZ/IVj1/0ql72YWZoxPZYN2ZPIROQiS3fORQsejOzBdnjx52D/FjfPpYabY8N+POlWZLzuyxeXcWo7Z5I8B06DQ/NTM1M+nydvaP"
            + "+HCxE3vZSEq+dv70hPalzoxrOuv7TpfvjGeMm98pnXfRNWPnPNL7ruqcUUVO55yq0s5ZVaOd86o4C3XOrHHaObeyTJgjzq5q5Itv"
            + "MLOi8wiSlUw4lzjbahnaqTXyxTdctUJf1BqP4uL7TlFcnKl/AlBLAQIeAxQAAAAIAMCajl0xdglSnQYAAIwLAAALABgAAAAAAAAA"
            + "AACwgQAAAABjbGFzc2VzLmRleFVUBQADCGwga3V4CwABBAAAAAAE/v8AAFBLBQYAAAAAAQABAFEAAADiBgAAAAA=";
    private final ExecutorService io = Executors.newCachedThreadPool();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextView status;
    private TextView statusDetail;
    private View statusDot;
    private TextView mediaTitle;
    private TextView mediaPos;
    private Button playPauseBtn;
    private TextView mediaTitle2;
    private TextView mediaPos2;
    private Button playPauseBtn2;
    private EditText ipField;
    private EditText textField;
    private volatile boolean polling = false;
    private volatile int lastState = -1;

    private final List<View> tabPages = new ArrayList<>();
    private final List<LinearLayout> tabButtons = new ArrayList<>();
    private final List<TextView> tabIcons = new ArrayList<>();
    private final List<TextView> tabLabels = new ArrayList<>();
    private final List<View> tabIndicators = new ArrayList<>();
    private int currentTab = 0;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        adb = new AdbClient(this);
        adbRaw = new AdbClient(this);
        SharedPreferences prefs = getSharedPreferences("remote", MODE_PRIVATE);
        String ip = prefs.getString("ip", "");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(bgGradient());
        root.setPadding(dp(16), dp(14), dp(16), dp(10));

        root.addView(buildHeader());

        FrameLayout content = new FrameLayout(this);
        LinearLayout.LayoutParams contentLp = new LinearLayout.LayoutParams(-1, 0, 1f);
        contentLp.topMargin = dp(10);
        root.addView(content, contentLp);

        tabPages.add(tabPage(buildControleTab()));
        tabPages.add(tabPage(buildMidiaTab()));
        tabPages.add(tabPage(buildTecladoTab()));
        tabPages.add(tabPage(buildMaisTab(ip)));
        for (View page : tabPages) content.addView(page, new FrameLayout.LayoutParams(-1, -1));

        root.addView(buildBottomNav());
        setContentView(root);
        selectTab(0);
        if (!ip.isEmpty()) connect();
    }

    // ================= Header =================
    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView logo = new TextView(this);
        logo.setText("LC");
        logo.setTextSize(17);
        logo.setTypeface(Typeface.DEFAULT_BOLD);
        logo.setTextColor(TEXT);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(gradient(ACCENT, ACCENT2, 16));
        logo.setElevation(dp(6));
        header.addView(logo, new LinearLayout.LayoutParams(dp(52), dp(52)));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, -2, 1f);
        colLp.leftMargin = dp(14);
        header.addView(col, colLp);

        TextView title = text("Lil Controller", 23, TEXT, true);
        title.setPadding(0, 0, 0, dp(3));
        col.addView(title);

        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(roundStroke(CARD, 999, BORDER));
        pill.setPadding(dp(10), dp(4), dp(12), dp(4));
        statusDot = new View(this);
        statusDot.setBackground(round(RED, 999));
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(8), dp(8));
        dotLp.rightMargin = dp(7);
        pill.addView(statusDot, dotLp);
        status = text("Desconectado", 12, MUTED, false);
        status.setPadding(0, 0, 0, 0);
        status.setSingleLine(true);
        status.setEllipsize(TextUtils.TruncateAt.END);
        pill.addView(status, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(pill, new LinearLayout.LayoutParams(-1, -2));
        return header;
    }

    // ================= Tabs =================
    private ScrollView tabPage(LinearLayout inner) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        inner.setPadding(dp(2), dp(2), dp(2), dp(14));
        scroll.addView(inner, new ScrollView.LayoutParams(-1, -2));
        return scroll;
    }

    private LinearLayout tabInner() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout buildControleTab() {
        LinearLayout page = tabInner();

        // Compact media card
        LinearLayout media = card();
        LinearLayout mediaTop = row();
        mediaTop.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout mediaTexts = new LinearLayout(this);
        mediaTexts.setOrientation(LinearLayout.VERTICAL);
        mediaTitle = text("Nada tocando", 16, TEXT, true);
        mediaTitle.setSingleLine(true);
        mediaTitle.setEllipsize(TextUtils.TruncateAt.END);
        mediaTexts.addView(mediaTitle);
        mediaPos = text("Toque em Mídia para os controles completos", 12, MUTED, false);
        mediaTexts.addView(mediaPos);
        mediaTop.addView(mediaTexts, new LinearLayout.LayoutParams(0, -2, 1f));
        media.addView(mediaTop);
        LinearLayout mediaRow = row();
        mediaRow.setGravity(Gravity.CENTER);
        mediaRow.addView(mediaBtn("-10s", 89, 48));
        playPauseBtn = mediaBtn("▶", 85, 48);
        playPauseBtn.setBackground(gradient(ACCENT, ACCENT2, 16));
        playPauseBtn.setTextSize(18);
        mediaRow.addView(playPauseBtn);
        mediaRow.addView(mediaBtn("+10s", 90, 48));
        media.addView(mediaRow);
        page.addView(media);

        // D-pad
        LinearLayout dpad = card();
        dpad.setGravity(Gravity.CENTER_HORIZONTAL);
        dpad.addView(centered(keyBtn("▲", 19, 72, true)));
        LinearLayout mid = row();
        mid.setGravity(Gravity.CENTER);
        mid.addView(keyBtn("◀", 21, 72, true));
        Button ok = keyBtn("OK", 23, 78, false);
        ok.setBackground(gradient(ACCENT, ACCENT2, 999));
        ok.setTextSize(19);
        ok.setTypeface(Typeface.DEFAULT_BOLD);
        mid.addView(ok);
        mid.addView(keyBtn("▶", 22, 72, true));
        dpad.addView(mid);
        dpad.addView(centered(keyBtn("▼", 20, 72, true)));
        page.addView(dpad);

        // Main grid
        LinearLayout main = card();
        main.addView(buttonRow(new String[]{"↩ Voltar", "⌂ Home", "⚙ Ajustes"}, new int[]{4, 3, 176}));
        main.addView(buttonRow(new String[]{"Vol −", "Mudo", "Vol +"}, new int[]{25, 164, 24}));
        main.addView(buttonRow(new String[]{"Canal −", "⏻ Power", "Canal +"}, new int[]{167, 26, 166}));
        page.addView(main);
        return page;
    }

    private LinearLayout buildMidiaTab() {
        LinearLayout page = tabInner();

        LinearLayout cover = new LinearLayout(this);
        cover.setOrientation(LinearLayout.VERTICAL);
        cover.setGravity(Gravity.CENTER);
        cover.setBackground(gradient(0xFF3B2166, 0xFF14101F, 26));
        cover.setElevation(dp(8));
        cover.setPadding(dp(20), dp(26), dp(20), dp(26));
        LinearLayout.LayoutParams coverLp = new LinearLayout.LayoutParams(-1, dp(196));
        coverLp.topMargin = dp(4);
        cover.setLayoutParams(coverLp);
        TextView coverIcon = text("♫", 44, 0xFFE9D5FF, true);
        coverIcon.setGravity(Gravity.CENTER);
        cover.addView(coverIcon);
        mediaTitle2 = text("Nada tocando", 20, TEXT, true);
        mediaTitle2.setGravity(Gravity.CENTER);
        mediaTitle2.setMaxLines(2);
        mediaTitle2.setEllipsize(TextUtils.TruncateAt.END);
        cover.addView(mediaTitle2);
        mediaPos2 = text("", 14, 0xFFCDBCF5, false);
        mediaPos2.setGravity(Gravity.CENTER);
        cover.addView(mediaPos2);
        page.addView(cover);

        LinearLayout controls = card();
        LinearLayout row1 = row();
        row1.setGravity(Gravity.CENTER_VERTICAL);
        row1.addView(mediaBtn("⏮", 88, 60));
        row1.addView(mediaBtn("-10s", 89, 60));
        playPauseBtn2 = mediaBtn("▶", 85, 72);
        playPauseBtn2.setBackground(gradient(ACCENT, ACCENT2, 999));
        playPauseBtn2.setTextSize(24);
        LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams(dp(76), dp(76));
        playLp.setMargins(dp(5), dp(4), dp(5), dp(4));
        playPauseBtn2.setLayoutParams(playLp);
        row1.addView(playPauseBtn2);
        row1.addView(mediaBtn("+10s", 90, 60));
        row1.addView(mediaBtn("⏭", 87, 60));
        controls.addView(row1);

        LinearLayout row2 = row();
        row2.setGravity(Gravity.CENTER);
        Button minus5 = actionButton("-5s", BTN);
        press(minus5, () -> seekSeconds(-5), false);
        row2.addView(minus5, weightedBtn());
        Button stop = actionButton("⏹ Parar", BTN);
        press(stop, () -> key(86), false);
        row2.addView(stop, weightedBtn());
        Button plus5 = actionButton("+5s", BTN);
        press(plus5, () -> seekSeconds(5), false);
        row2.addView(plus5, weightedBtn());
        controls.addView(row2);
        page.addView(controls);

        LinearLayout volume = card();
        volume.addView(sectionTitle("Volume"));
        volume.addView(buttonRow(new String[]{"Vol −", "Mudo", "Vol +"}, new int[]{25, 164, 24}));
        page.addView(volume);
        return page;
    }

    private LinearLayout buildTecladoTab() {
        LinearLayout page = tabInner();

        LinearLayout kb = card();
        kb.addView(sectionTitle("Digitar no projetor"));
        kb.addView(text("O texto vai para o campo focado na tela do projetor — busca, login, o que estiver aberto.", 13, MUTED, false));
        textField = new EditText(this);
        textField.setHint("Digite aqui...");
        textField.setTextColor(TEXT);
        textField.setHintTextColor(MUTED);
        textField.setTextSize(17);
        textField.setBackground(roundStroke(BTN, 16, BORDER));
        textField.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams fieldLp = new LinearLayout.LayoutParams(-1, -2);
        fieldLp.topMargin = dp(8);
        fieldLp.bottomMargin = dp(8);
        kb.addView(textField, fieldLp);

        LinearLayout kbRow = row();
        Button send = actionButton("Enviar texto", ACCENT);
        send.setBackground(gradient(ACCENT, ACCENT2, 14));
        send.setTypeface(Typeface.DEFAULT_BOLD);
        press(send, () -> sendText(), false);
        kbRow.addView(send, weightedBtn());
        Button del = actionButton("⌫ Apagar", BTN);
        press(del, () -> key(67), true);
        kbRow.addView(del, weightedBtn());
        Button enter = actionButton("Enter", BTN);
        press(enter, () -> key(66), false);
        kbRow.addView(enter, weightedBtn());
        kb.addView(kbRow);
        page.addView(kb);

        LinearLayout nums = card();
        nums.addView(sectionTitle("Números"));
        nums.addView(buttonRow(new String[]{"1", "2", "3"}, new int[]{8, 9, 10}));
        nums.addView(buttonRow(new String[]{"4", "5", "6"}, new int[]{11, 12, 13}));
        nums.addView(buttonRow(new String[]{"7", "8", "9"}, new int[]{14, 15, 16}));
        nums.addView(buttonRow(new String[]{"", "0", ""}, new int[]{-1, 7, -1}));
        page.addView(nums);
        return page;
    }

    private LinearLayout buildMaisTab(String ip) {
        LinearLayout page = tabInner();

        LinearLayout conn = card();
        conn.addView(sectionTitle("Conexão"));
        conn.addView(text("Digite o IP do aparelho na rede local (Wi-Fi de casa). O IP fica salvo e o app conecta sozinho ao abrir.", 13, MUTED, false));
        ipField = new EditText(this);
        ipField.setText(ip);
        ipField.setTextColor(TEXT);
        ipField.setHintTextColor(MUTED);
        ipField.setHint("Ex.: 192.168.1.10");
        ipField.setTextSize(16);
        ipField.setBackground(roundStroke(BTN, 16, BORDER));
        ipField.setPadding(dp(16), dp(13), dp(16), dp(13));
        LinearLayout.LayoutParams ipLp = new LinearLayout.LayoutParams(-1, -2);
        ipLp.topMargin = dp(8);
        ipLp.bottomMargin = dp(8);
        conn.addView(ipField, ipLp);
        Button connectBtn = actionButton("Conectar", ACCENT);
        connectBtn.setBackground(gradient(ACCENT, ACCENT2, 14));
        connectBtn.setTypeface(Typeface.DEFAULT_BOLD);
        press(connectBtn, () -> connect(), false);
        conn.addView(connectBtn, new LinearLayout.LayoutParams(-1, dp(54)));
        statusDetail = text("Desconectado", 13, MUTED, false);
        statusDetail.setPadding(0, dp(10), 0, 0);
        conn.addView(statusDetail);
        page.addView(conn);
        return page;
    }

    private View buildBottomNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackground(roundStroke(CARD, 24, BORDER));
        nav.setElevation(dp(10));
        nav.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(-1, -2);
        navLp.topMargin = dp(10);
        nav.setLayoutParams(navLp);

        String[] icons = {"✦", "♫", "⌨", "•••"};
        String[] labels = {"Controle", "Mídia", "Teclado", "Mais"};
        for (int i = 0; i < 4; i++) {
            final int index = i;
            LinearLayout tab = new LinearLayout(this);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(dp(4), dp(6), dp(4), dp(6));
            TextView icon = text(icons[i], 19, MUTED, true);
            icon.setGravity(Gravity.CENTER);
            icon.setPadding(0, 0, 0, 0);
            tab.addView(icon);
            TextView label = text(labels[i], 12, MUTED, true);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, dp(2), 0, dp(4));
            tab.addView(label);
            View indicator = new View(this);
            indicator.setBackground(round(ACCENT, 999));
            tab.addView(indicator, new LinearLayout.LayoutParams(dp(22), dp(3)));
            tab.setOnClickListener(v -> selectTab(index));
            nav.addView(tab, new LinearLayout.LayoutParams(0, -2, 1f));
            tabButtons.add(tab);
            tabIcons.add(icon);
            tabLabels.add(label);
            tabIndicators.add(indicator);
        }
        return nav;
    }

    private void selectTab(int index) {
        currentTab = index;
        for (int i = 0; i < tabPages.size(); i++) {
            boolean active = i == index;
            tabPages.get(i).setVisibility(active ? View.VISIBLE : View.GONE);
            tabButtons.get(i).setBackground(active ? roundStroke(0xFF2A2140, 18, 0xFF4C3A75) : null);
            tabIcons.get(i).setTextColor(active ? 0xFFC4B5FD : MUTED);
            tabLabels.get(i).setTextColor(active ? TEXT : MUTED);
            tabIndicators.get(i).setVisibility(active ? View.VISIBLE : View.INVISIBLE);
        }
        vibrate();
    }

    @Override
    protected void onDestroy() {
        polling = false;
        rawStream = null;
        adb.close();
        adbRaw.close();
        super.onDestroy();
    }

    private void connect() {
        String ip = ipField.getText().toString().trim();
        if (ip.isEmpty()) { setStatus("Digite o IP do aparelho na aba Mais."); return; }
        getSharedPreferences("remote", MODE_PRIVATE).edit().putString("ip", ip).apply();
        setStatus("Conectando em " + ip + "...");
        polling = false;
        rawStream = null;
        adb.close();
        adbRaw.close();
        io.execute(() -> {
            try {
                adb.connect(ip, 5555);
                String model = adb.shell("getprop ro.product.model").trim();
                injectorMode = false;
                try {
                    String devs = adb.shell("cat /proc/bus/input/devices");
                    if (devs.contains("sunxi-ir-uinput")) {
                        String event = findEventDevice(devs);
                        adbRaw.connect(ip, 5555);
                        rawStream = adbRaw.openRaw("shell:cat > /dev/input/" + event);
                    } else {
                        // SELinux bloqueia escrita em /dev/input e /dev/uhid (ex.: Izy Play):
                        // sobe um injetor persistente via app_process e manda os keycodes por ele.
                        String have = adb.shell("ls -l /data/local/tmp/inject.jar 2>/dev/null").trim();
                        if (!have.contains(" 1865 ")) {
                            adb.shell("echo " + INJECT_JAR_B64 + " | base64 -d > /data/local/tmp/inject.jar");
                        }
                        adbRaw.connect(ip, 5555);
                        rawStream = adbRaw.openRaw("shell:app_process -cp /data/local/tmp/inject.jar / Injector");
                        injectorMode = true;
                    }
                } catch (Exception e) {
                    rawStream = null;
                    injectorMode = false;
                }
                ui.post(() -> setStatus("Conectado (" + model + ") via " + ip));
                startPolling();
            } catch (Exception e) {
                ui.post(() -> setStatus("Falhou: " + e.getMessage() + " — confere se tá na mesma rede Wi-Fi e aceita o aviso na tela da TV, se aparecer."));
            }
        });
    }

    private void startPolling() {
        if (polling) return;
        polling = true;
        io.execute(() -> {
            while (polling && adb.connected) {
                try {
                    String out = adb.shell("cat /proc/uptime; dumpsys media_session | grep -E 'state=PlaybackState|metadata:' | head -8");
                    updateMedia(out);
                } catch (Exception e) {
                    ui.post(() -> setStatus("Conexão caiu. Toca em Conectar de novo."));
                    break;
                }
                try { Thread.sleep(1500); } catch (InterruptedException ignored) {}
            }
            polling = false;
        });
    }

    private void updateMedia(String out) {
        // Pick the session with the most "active" state (3=playing, 2=paused)
        Pattern statePat = Pattern.compile("state=PlaybackState \\{state=(\\d+), position=(\\d+), buffered position=\\d+, speed=([0-9.]+), updated=(\\d+)");
        Pattern metaPat = Pattern.compile("metadata: size=\\d+, description=(.*)");
        double uptimeMs = 0;
        Matcher up = Pattern.compile("^(\\d+\\.\\d+)").matcher(out);
        if (up.find()) uptimeMs = Double.parseDouble(up.group(1)) * 1000;

        String[] lines = out.split("\n");
        int bestState = -1; long bestPos = 0; String bestTitle = null;
        String pendingTitle = null;
        for (String line : lines) {
            Matcher sm = statePat.matcher(line);
            if (sm.find()) {
                int st = Integer.parseInt(sm.group(1));
                long pos = Long.parseLong(sm.group(2));
                double speed = Double.parseDouble(sm.group(3));
                long updated = Long.parseLong(sm.group(4));
                if (st == 3 && speed > 0 && uptimeMs > updated) {
                    pos += (long) ((uptimeMs - updated) * speed);
                }
                if (st == 3 || (st == 2 && bestState != 3)) {
                    bestState = st; bestPos = pos; pendingTitle = null;
                }
            }
            Matcher mm = metaPat.matcher(line);
            if (mm.find() && bestState != -1 && pendingTitle == null) {
                pendingTitle = mm.group(1).trim();
                if (!pendingTitle.equals("null") && !pendingTitle.isEmpty()) bestTitle = pendingTitle;
            }
        }
        final int st = bestState; final long pos = bestPos; final String title = bestTitle;
        lastState = st;
        ui.post(() -> {
            if (st == 3 || st == 2) {
                String t = title != null ? title : "Tocando agora";
                String p = (st == 3 ? "▶ Tocando · " : "⏸ Pausado · ") + fmtTime(pos);
                String glyph = st == 3 ? "⏸" : "▶";
                if (mediaTitle != null) mediaTitle.setText(t);
                if (mediaPos != null) mediaPos.setText(p);
                if (playPauseBtn != null) playPauseBtn.setText(glyph);
                if (mediaTitle2 != null) mediaTitle2.setText(t);
                if (mediaPos2 != null) mediaPos2.setText(p);
                if (playPauseBtn2 != null) playPauseBtn2.setText(glyph);
            } else {
                if (mediaTitle != null) mediaTitle.setText("Nada tocando");
                if (mediaPos != null) mediaPos.setText("Toque em Mídia para os controles completos");
                if (playPauseBtn != null) playPauseBtn.setText("▶");
                if (mediaTitle2 != null) mediaTitle2.setText("Nada tocando");
                if (mediaPos2 != null) mediaPos2.setText("");
                if (playPauseBtn2 != null) playPauseBtn2.setText("▶");
            }
        });
    }

    private String fmtTime(long ms) {
        long s = ms / 1000;
        if (s >= 3600) return String.format(Locale.US, "%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
        return String.format(Locale.US, "%d:%02d", s / 60, s % 60);
    }

    private void key(int code) {
        if (code == 176) { // Ajustes: tecla não abre nada na maioria das caixas
            shell("am start -n com.android.tv.settings/.MainSettings || am start -a android.settings.SETTINGS");
            return;
        }
        AdbClient.RawStream rs = rawStream;
        if (rs == null) { shell("input keyevent " + code); return; }
        if (injectorMode) {
            io.execute(() -> {
                try {
                    rs.write((code + "\n").getBytes("UTF-8"));
                } catch (Exception e) {
                    rawStream = null;
                    shell("input keyevent " + code);
                }
            });
            return;
        }
        int linux = (code == 26 || code == 224) ? 116 : code;
        io.execute(() -> {
            try {
                rs.write(inputEvent(1, linux, 1));
                rs.write(inputEvent(0, 0, 0));
                rs.write(inputEvent(1, linux, 0));
                rs.write(inputEvent(0, 0, 0));
            } catch (Exception e) {
                rawStream = null;
                shell("input keyevent " + code);
            }
        });
    }

    private static byte[] inputEvent(int type, int code, int value) {
        java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(16).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        b.putInt(0); b.putInt(0);
        b.putShort((short) type); b.putShort((short) code); b.putInt(value);
        return b.array();
    }

    private static String findEventDevice(String devices) {
        String[] blocks = devices.split("\n\n");
        for (String block : blocks) {
            if (block.contains("sunxi-ir-uinput")) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("event(\\d+)").matcher(block);
                if (m.find()) return "event" + m.group(1);
            }
        }
        return "event6";
    }

    /** FF/RW keyevents jump ~10s in most apps; for 5s we send the key and rely on app step, documented in UI. */
    private void seekSeconds(int seconds) {
        // cmd media_session não existe em várias TV boxes (ex.: IZY01);
        // FF/RW injetado funciona em qualquer aparelho.
        key(seconds > 0 ? 90 : 89);
    }

    private void sendText() {
        String t = textField.getText().toString();
        if (t.isEmpty()) return;
        StringBuilder enc = new StringBuilder();
        for (char c : t.toCharArray()) {
            if (c == ' ') enc.append("%s");
            else if ("\\\"'`$&|;<>*?~#()[]{}".indexOf(c) >= 0) enc.append('\\').append(c);
            else enc.append(c);
        }
        shell("input text \"" + enc + "\"");
        textField.setText("");
    }

    private void shell(String cmd) {
        io.execute(() -> {
            try {
                if (!adb.connected) { ui.post(() -> toast("Não conectado")); return; }
                adb.shell(cmd);
            } catch (Exception e) {
                ui.post(() -> setStatus("Erro: " + e.getMessage()));
            }
        });
    }

    // ================= UI helpers =================
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private GradientDrawable bgGradient() {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF15101F, BG, 0xFF0E0B16});
        return g;
    }

    private GradientDrawable gradient(int start, int end, int radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{start, end});
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable roundStroke(int color, int radiusDp, int strokeColor) {
        GradientDrawable g = round(color, radiusDp);
        g.setStroke(Math.max(1, dp(1)), strokeColor);
        return g;
    }

    private GradientDrawable btnBg() {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{BTN2, BTN});
        g.setCornerRadius(dp(14));
        g.setStroke(Math.max(1, dp(1)), BORDER);
        return g;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(3), 0, dp(3));
        return t;
    }

    private TextView sectionTitle(String s) {
        TextView t = text(s, 16, TEXT, true);
        t.setPadding(0, 0, 0, dp(6));
        return t;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setPadding(0, dp(3), 0, dp(3));
        return l;
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{CARD2, CARD});
        g.setCornerRadius(dp(24));
        g.setStroke(Math.max(1, dp(1)), BORDER);
        l.setBackground(g);
        l.setElevation(dp(5));
        l.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        l.setLayoutParams(p);
        return l;
    }

    private LinearLayout.LayoutParams weightedBtn() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(54), 1f);
        p.setMargins(dp(4), dp(4), dp(4), dp(4));
        return p;
    }

    private Button actionButton(String label, int color) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(TEXT);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setBackground(color == BTN ? btnBg() : roundStroke(color, 14, BORDER));
        b.setElevation(dp(3));
        return b;
    }

    private Button keyBtn(String label, int code, int sizeDp, boolean repeat) {
        Button b = actionButton(label, BTN);
        b.setTextSize(20);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{BTN2, BTN});
        g.setCornerRadius(dp(sizeDp / 2));
        g.setStroke(Math.max(1, dp(1)), BORDER);
        b.setBackground(g);
        press(b, () -> key(code), repeat);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        p.setMargins(dp(6), dp(5), dp(6), dp(5));
        b.setLayoutParams(p);
        return b;
    }

    private Button mediaBtn(String label, int code, int heightDp) {
        Button b = actionButton(label, BTN);
        b.setTextSize(15);
        press(b, () -> {
            if (code == 90) seekSeconds(10);
            else if (code == 89) seekSeconds(-10);
            else key(code);
        }, false);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(heightDp), 1f);
        p.setMargins(dp(4), dp(4), dp(4), dp(4));
        b.setLayoutParams(p);
        return b;
    }

    private LinearLayout buttonRow(String[] labels, int[] codes) {
        LinearLayout r = row();
        for (int i = 0; i < labels.length; i++) {
            if (codes[i] < 0) {
                View spacer = new View(this);
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, dp(54), 1f);
                sp.setMargins(dp(4), dp(4), dp(4), dp(4));
                r.addView(spacer, sp);
                continue;
            }
            final int code = codes[i];
            boolean repeat = code == 24 || code == 25 || code == 166 || code == 167;
            Button b = actionButton(labels[i], BTN);
            press(b, () -> key(code), repeat);
            r.addView(b, weightedBtn());
        }
        return r;
    }

    private LinearLayout centered(View v) {
        LinearLayout l = row();
        l.setGravity(Gravity.CENTER);
        l.addView(v);
        return l;
    }

    /** Toque com escala 0.96 + vibração curta; repete ao segurar se repeat=true. */
    private void press(View v, Runnable action, boolean repeat) {
        final Handler handler = new Handler(Looper.getMainLooper());
        final Runnable[] repeater = new Runnable[1];
        repeater[0] = () -> {
            vibrateTick();
            action.run();
            handler.postDelayed(repeater[0], 90);
        };
        v.setOnTouchListener((view, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(70).start();
                    vibrate();
                    action.run();
                    if (repeat) handler.postDelayed(repeater[0], 400);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    handler.removeCallbacks(repeater[0]);
                    view.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                    return true;
                default:
                    return true;
            }
        });
    }

    /** Sensação de toque: pulso curto e firme ao apertar qualquer botão. */
    private void vibrate() { vibratePulse(28, 230); }

    /** Pulso leve a cada repetição ao segurar D-pad/volume. */
    private void vibrateTick() { vibratePulse(10, 140); }

    private void vibratePulse(long ms, int amplitude) {
        try {
            Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, amplitude));
            }
        } catch (Exception ignored) {}
    }

    private void setStatus(String s) {
        if (status != null) status.setText(s);
        if (statusDetail != null) statusDetail.setText(s);
        if (statusDot != null) {
            int color = s.startsWith("Conectado") ? GREEN
                    : s.startsWith("Conectando") ? AMBER : RED;
            statusDot.setBackground(round(color, 999));
        }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
