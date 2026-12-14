package com.lilgoat.tvaovivo;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.view.SurfaceView;

import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TV ao vivo: mesma fonte do recurso do MS Projetor (lista pública iptv-org,
 * canais abertos do Brasil), em app próprio e leve.
 */
public class MainActivity extends Activity {
    private static final String PLAYLIST_URL = "https://iptv-org.github.io/iptv/countries/br.m3u";
    private static final int BG = 0xFF0B0B10;
    private static final int CARD = 0xFF1B1B24;
    private static final int ACCENT = 0xFF8B5CF6;
    private static final int TEXT = 0xFFF5F5F8;
    private static final int MUTED = 0xFFA3A3B2;

    private static class Channel {
        String name, group, url;
    }

    private final List<Channel> channels = new ArrayList<>();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private ListView list;
    private TextView status;
    private FrameLayout playerBox;
    private SurfaceView surface;
    private ExoPlayer player;
    private TextView nowPlaying;
    private int playingIndex = -1;
    private BaseAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(buildUi());
        loadChannels();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    private View buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(40), dp(24), dp(40), dp(20));

        TextView title = new TextView(this);
        title.setText("TV ao vivo");
        title.setTextColor(TEXT);
        title.setTextSize(30);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(title);

        status = new TextView(this);
        status.setText("Carregando canais...");
        status.setTextColor(MUTED);
        status.setTextSize(15);
        status.setPadding(0, dp(4), 0, dp(14));
        col.addView(status);

        list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(dp(6));
        StateListDrawable sel = new StateListDrawable();
        GradientDrawable focused = round(0xFF2A2140, 12);
        focused.setStroke(dp(2), Color.WHITE);
        sel.addState(new int[]{android.R.attr.state_focused}, focused);
        sel.addState(new int[]{android.R.attr.state_selected}, round(0xFF23232F, 12));
        sel.addState(new int[]{}, round(CARD, 12));
        list.setSelector(sel);
        list.setDrawSelectorOnTop(false);
        list.setChoiceMode(AbsListView.CHOICE_MODE_SINGLE);
        adapter = new BaseAdapter() {
            @Override public int getCount() { return channels.size(); }
            @Override public Object getItem(int i) { return channels.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                LinearLayout row;
                TextView name, group;
                if (convert instanceof LinearLayout) {
                    row = (LinearLayout) convert;
                    name = (TextView) row.getChildAt(0);
                    group = (TextView) row.getChildAt(1);
                } else {
                    row = new LinearLayout(MainActivity.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(18), dp(12), dp(18), dp(12));
                    name = new TextView(MainActivity.this);
                    name.setTextColor(TEXT);
                    name.setTextSize(19);
                    name.setTypeface(Typeface.DEFAULT_BOLD);
                    name.setSingleLine(true);
                    group = new TextView(MainActivity.this);
                    group.setTextColor(MUTED);
                    group.setTextSize(13);
                    group.setSingleLine(true);
                    group.setGravity(Gravity.END);
                    row.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
                    row.addView(group, new LinearLayout.LayoutParams(0, -2, 1f));
                }
                Channel c = channels.get(i);
                name.setText((i + 1) + "   " + c.name);
                group.setText(c.group);
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> play(position));
        col.addView(list, new LinearLayout.LayoutParams(-1, 0, 1f));
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        // Player em tela cheia
        playerBox = new FrameLayout(this);
        playerBox.setBackgroundColor(Color.BLACK);
        playerBox.setVisibility(View.GONE);
        surface = new SurfaceView(this);
        playerBox.addView(surface, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        nowPlaying = new TextView(this);
        nowPlaying.setTextColor(Color.WHITE);
        nowPlaying.setTextSize(20);
        nowPlaying.setTypeface(Typeface.DEFAULT_BOLD);
        nowPlaying.setPadding(dp(22), dp(12), dp(22), dp(12));
        nowPlaying.setBackground(round(0xCC14141C, 12));
        FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.START);
        np.setMargins(dp(28), 0, 0, dp(28));
        playerBox.addView(nowPlaying, np);
        root.addView(playerBox, new FrameLayout.LayoutParams(-1, -1));

        player = new ExoPlayer.Builder(this)
                .setMediaSourceFactory(new DefaultMediaSourceFactory(
                        new DefaultHttpDataSource.Factory()
                                .setUserAgent("Mozilla/5.0 (Linux; Android TV)")
                                .setAllowCrossProtocolRedirects(true)
                                .setConnectTimeoutMs(15000)
                                .setReadTimeoutMs(20000)))
                .build();
        player.setVideoSurfaceView(surface);
        player.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_BUFFERING) showNow("Carregando...");
                if (state == Player.STATE_READY) showNow(null);
            }
            @Override public void onPlayerError(PlaybackException error) {
                showNow("Canal indisponível agora. VOLTAR e tenta outro.");
            }
        });
        return root;
    }

    private void showNow(String override) {
        if (playingIndex < 0 || playingIndex >= channels.size()) return;
        Channel c = channels.get(playingIndex);
        nowPlaying.setText(override != null ? c.name + "  ·  " + override
                : (playingIndex + 1) + "  " + c.name);
        nowPlaying.setVisibility(View.VISIBLE);
        ui.removeCallbacks(hideNow);
        if (override == null) ui.postDelayed(hideNow, 4000);
    }

    private final Runnable hideNow = () -> nowPlaying.setVisibility(View.GONE);

    private void play(int index) {
        if (index < 0 || index >= channels.size()) return;
        playingIndex = index;
        Channel c = channels.get(index);
        playerBox.setVisibility(View.VISIBLE);
        showNow("Carregando...");
        player.setMediaItem(MediaItem.fromUri(Uri.parse(c.url)));
        player.prepare();
        player.play();
    }

    private void stopPlayer() {
        player.stop();
        playerBox.setVisibility(View.GONE);
        playingIndex = -1;
        list.requestFocus();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (playerBox.getVisibility() == View.VISIBLE) {
            switch (keyCode) {
                case KeyEvent.KEYCODE_BACK:
                case KeyEvent.KEYCODE_ESCAPE:
                    stopPlayer();
                    return true;
                case KeyEvent.KEYCODE_CHANNEL_UP:
                case KeyEvent.KEYCODE_DPAD_UP:
                    play((playingIndex + 1) % channels.size());
                    return true;
                case KeyEvent.KEYCODE_CHANNEL_DOWN:
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    play((playingIndex - 1 + channels.size()) % channels.size());
                    return true;
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER:
                    showNow(null);
                    return true;
                case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                    if (player.isPlaying()) player.pause(); else player.play();
                    showNow(player.isPlaying() ? "Tocando" : "Pausado");
                    return true;
                case KeyEvent.KEYCODE_MEDIA_PLAY:
                    player.play();
                    return true;
                case KeyEvent.KEYCODE_MEDIA_PAUSE:
                    player.pause();
                    return true;
                case KeyEvent.KEYCODE_MEDIA_NEXT:
                case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
                    play((playingIndex + 1) % channels.size());
                    return true;
                case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                case KeyEvent.KEYCODE_MEDIA_REWIND:
                    play((playingIndex - 1 + channels.size()) % channels.size());
                    return true;
                case KeyEvent.KEYCODE_MEDIA_STOP:
                    stopPlayer();
                    return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onDestroy() {
        if (player != null) player.release();
        super.onDestroy();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (player != null) player.pause();
    }

    // ---------- lista de canais ----------

    private void loadChannels() {
        new Thread(() -> {
            String text = null;
            try {
                text = fetch(PLAYLIST_URL);
                File cache = new File(getFilesDir(), "br.m3u");
                FileOutputStream fos = new FileOutputStream(cache);
                fos.write(text.getBytes("UTF-8"));
                fos.close();
            } catch (Exception e) {
                try {
                    File cache = new File(getFilesDir(), "br.m3u");
                    if (cache.exists()) text = readAll(new FileInputStream(cache));
                } catch (Exception ignored) {}
            }
            final String playlist = text;
            ui.post(() -> {
                if (playlist == null) {
                    status.setText("Sem internet pra carregar os canais. Confere o Wi-Fi e abre de novo.");
                    return;
                }
                channels.clear();
                channels.addAll(parse(playlist));
                adapter.notifyDataSetChanged();
                status.setText(channels.size() + " canais  ·  OK pra assistir  ·  VOLTAR pra sair do canal");
                list.requestFocus();
                list.setSelection(0);
            });
        }).start();
    }

    private String fetch(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(20000);
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android TV)");
        try (InputStream in = conn.getInputStream()) {
            return readAll(in);
        } finally {
            conn.disconnect();
        }
    }

    private String readAll(InputStream in) throws Exception {
        StringBuilder sb = new StringBuilder();
        BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
        String line;
        while ((line = br.readLine()) != null) sb.append(line).append('\n');
        return sb.toString();
    }

    private List<Channel> parse(String playlist) {
        List<Channel> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Pattern groupPat = Pattern.compile("group-title=\"([^\"]*)\"");
        String name = null, group = "";
        for (String raw : playlist.split("\n")) {
            String line = raw.trim();
            if (line.startsWith("#EXTINF")) {
                int comma = line.lastIndexOf(',');
                name = comma >= 0 ? line.substring(comma + 1).trim() : null;
                Matcher m = groupPat.matcher(line);
                group = m.find() ? m.group(1).split(";")[0].trim() : "";
                if ("Undefined".equals(group)) group = "";
            } else if (name != null && (line.startsWith("http://") || line.startsWith("https://"))) {
                String clean = name.replaceAll("\\s*\\(\\d+p\\)", "")
                        .replaceAll("\\s*\\[[^]]*]", "").trim();
                if (clean.equals("TV Globo Brasilia")) clean = "Globo";
                if (!clean.isEmpty() && seen.add(clean.toLowerCase(Locale.ROOT))) {
                    Channel c = new Channel();
                    c.name = clean;
                    c.group = group;
                    c.url = line.replace("cdn.live.br1.jmvstream.com/w/LVW-10801/LVW10801_Xvg4R0u57n/chunklist.m3u8",
                            "cdn.jmvstream.com/w/LVW-10801/LVW10801_Xvg4R0u57n/playlist.m3u8");
                    out.add(c);
                }
                name = null;
            }
        }
        Collections.sort(out, (a, b) -> {
            int pa = priority(a.name), pb = priority(b.name);
            if (pa != pb) return pa - pb;
            return a.name.compareToIgnoreCase(b.name);
        });
        return out;
    }

    /** Canais abertos mais conhecidos primeiro (Globo no topo). */
    private int priority(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        String[] top = {"globo", "globonews", "sbt nacional", "record", "band",
                "tv cultura", "cultura fast", "tv brasil", "canal futura", "tv gazeta",
                "rede vida", "novo tempo", "aparecida", "canção nova", "cancao nova",
                "tv justiça", "tv justica", "tv câmara", "tv camara", "tv senado", "rit tv"};
        for (int i = 0; i < top.length; i++) {
            if (n.equals(top[i])) return i;
        }
        return 100;
    }
}
