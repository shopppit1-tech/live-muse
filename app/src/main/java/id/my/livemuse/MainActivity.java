package id.my.livemuse;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.pedro.common.ConnectChecker;
import com.pedro.encoder.input.gl.render.filters.object.ImageObjectFilterRender;
import com.pedro.library.multiple.MultiCamera2;
import com.pedro.library.multiple.MultiType;
import com.pedro.library.view.OpenGlView;

import org.json.JSONObject;

/**
 * Live Muse 2.0.0 — dibuat ulang sederhana dan jelas.
 * Alur: 1) Masuk Muse  2) Pasang Kunci Live  3) Mulai Live.
 * Kamera/OpenGL TIDAK jalan saat aplikasi dibuka (penyebab crash
 * "terus berhenti" versi lama). Kamera hanya dibuat saat Mulai Live.
 */
public class MainActivity extends Activity {
    SharedPreferences p;
    EdgeVoice voice;
    Bitmap avatarBmp;
    WebView web;
    FrameLayout root, preview;
    LinearLayout chatBox;
    TextView status, museStatus, liveBadge;
    Button liveBtn, musicBtn;
    EditText chatInput;
    OpenGlView gl;
    MultiCamera2 cam;
    boolean streaming = false;
    MediaPlayer music;
    float musicVol = 0.35f;
    long lastTalk = System.currentTimeMillis();
    int talkIdx = 0;
    final Handler h = new Handler(Looper.getMainLooper());

    final String[] names = {"YouTube", "TikTok", "Facebook"};
    final String[] icons = {"▶", "♪", "f"};
    final String[] defs = {"rtmp://a.rtmp.youtube.com/live2/", "", "rtmps://live-api-s.facebook.com:443/rtmp/"};
    final boolean[] active = {true, true, true};
    final TextView[] badges = new TextView[3];
    final Button[] toggles = new Button[3];

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    GradientDrawable bg(int c, int r, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(c);
        d.setCornerRadius(dp(r));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    TextView tv(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    LinearLayout col() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    Button bigBtn(String text, int color, int size) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(size);
        b.setAllCaps(false);
        b.setBackground(bg(color, 18, Color.rgb(255, 80, 100)));
        return b;
    }

    void say(String m) {
        try { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
        if (status != null) status.setText(m);
    }

    boolean hasKey(int i) {
        String u = p.getString("url" + i, "").trim();
        return u.length() > defs[i].length() && !u.endsWith("/");
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = getSharedPreferences("live_muse", MODE_PRIVATE);
        voice = new EdgeVoice(this);
        try {
            byte[] ab = android.util.Base64.decode(AvatarData.JPG, 0);
            avatarBmp = BitmapFactory.decodeByteArray(ab, 0, ab.length);
        } catch (Throwable ignored) {}

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);

        ScrollView sv = new ScrollView(this);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout home = col();
        home.setPadding(dp(16), dp(14), dp(16), dp(28));
        sv.addView(home);

        // Header
        LinearLayout head = row();
        ImageView logo = new ImageView(this);
        if (avatarBmp != null) logo.setImageBitmap(avatarBmp);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        head.addView(logo, new LinearLayout.LayoutParams(dp(52), dp(52)));
        LinearLayout title = col();
        title.setPadding(dp(10), 0, 0, 0);
        title.addView(tv("Live Muse", 27, Color.WHITE, true));
        museStatus = tv(p.getBoolean("muse_logged", false) ? "● Sudah masuk Muse" : "○ Belum masuk Muse",
                13, Color.rgb(80, 255, 140), false);
        title.addView(museStatus);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        home.addView(head);

        // Pratinjau: gambar Muse saja. Kamera TIDAK jalan di sini.
        preview = new FrameLayout(this);
        preview.setBackground(bg(Color.rgb(30, 0, 5), 20, Color.rgb(220, 0, 35)));
        LinearLayout avBox = col();
        avBox.setGravity(Gravity.CENTER);
        ImageView av = new ImageView(this);
        if (avatarBmp != null) av.setImageBitmap(avatarBmp);
        av.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avBox.addView(av, new LinearLayout.LayoutParams(dp(190), dp(190)));
        TextView avLabel = tv("Muse • Telepon Live", 14, Color.WHITE, true);
        avLabel.setGravity(Gravity.CENTER);
        avLabel.setPadding(dp(12), dp(5), dp(12), dp(5));
        avLabel.setBackground(bg(Color.argb(200, 120, 0, 20), 12, Color.rgb(255, 80, 100)));
        avBox.addView(avLabel);
        preview.addView(avBox, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        liveBadge = tv("● LIVE", 15, Color.WHITE, true);
        liveBadge.setPadding(dp(12), dp(6), dp(12), dp(6));
        liveBadge.setBackground(bg(Color.rgb(235, 0, 35), 10, 0));
        liveBadge.setVisibility(View.GONE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2);
        lp.setMargins(dp(12), dp(12), 0, 0);
        preview.addView(liveBadge, lp);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, dp(280));
        pp.setMargins(0, dp(14), 0, dp(14));
        home.addView(preview, pp);

        // Alur jelas 1-2-3
        TextView steps = tv("Caranya gampang:\n1. Masuk Muse   2. Pasang Kunci Live   3. Mulai Live",
                16, Color.WHITE, true);
        steps.setPadding(dp(14), dp(12), dp(14), dp(12));
        steps.setBackground(bg(Color.rgb(28, 3, 7), 16, Color.rgb(220, 0, 40)));
        home.addView(steps);

        Button masuk = bigBtn("1  •  Masuk Muse AI", Color.rgb(45, 0, 10), 19);
        masuk.setOnClickListener(v -> showMuse(false));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(64));
        mp.setMargins(0, dp(14), 0, dp(10));
        home.addView(masuk, mp);

        home.addView(tv("2  •  Kunci Live", 20, Color.WHITE, true));
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout r = row();
            r.setPadding(dp(12), dp(10), dp(12), dp(10));
            r.setBackground(bg(Color.rgb(22, 22, 26), 14, Color.rgb(70, 70, 80)));
            LinearLayout ci = col();
            ci.addView(tv(icons[i] + "  " + names[i], 18, Color.WHITE, true));
            badges[i] = tv(hasKey(i) ? "🔑 Kunci siap" : "Belum ada kunci", 13,
                    hasKey(i) ? Color.rgb(80, 255, 140) : Color.rgb(255, 120, 130), true);
            ci.addView(badges[i]);
            r.addView(ci, new LinearLayout.LayoutParams(0, -2, 1));
            toggles[i] = new Button(this);
            toggles[i].setText("Aktif");
            toggles[i].setAllCaps(false);
            toggles[i].setTextColor(Color.WHITE);
            toggles[i].setBackground(bg(Color.rgb(0, 120, 60), 12, 0));
            toggles[i].setOnClickListener(v -> {
                active[idx] = !active[idx];
                toggles[idx].setText(active[idx] ? "Aktif" : "Mati");
                toggles[idx].setBackground(bg(active[idx] ? Color.rgb(0, 120, 60) : Color.rgb(70, 70, 75), 12, 0));
                say(names[idx] + (active[idx] ? " aktif" : " mati"));
            });
            r.addView(toggles[i], new LinearLayout.LayoutParams(dp(84), dp(50)));
            Button atur = new Button(this);
            atur.setText("🔑 Atur");
            atur.setAllCaps(false);
            atur.setTextColor(Color.WHITE);
            atur.setBackground(bg(Color.rgb(150, 0, 25), 12, 0));
            atur.setOnClickListener(v -> settings(idx));
            LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(dp(96), dp(50));
            ap.setMargins(dp(8), 0, 0, 0);
            r.addView(atur, ap);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.setMargins(0, dp(8), 0, 0);
            home.addView(r, rp);
        }

        liveBtn = bigBtn("3  •  ◉  Mulai Live", Color.rgb(235, 0, 35), 24);
        liveBtn.setOnClickListener(v -> toggleLive());
        LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(-1, dp(84));
        lbp.setMargins(0, dp(18), 0, dp(10));
        home.addView(liveBtn, lbp);

        Button phone = bigBtn("☎  Telepon Muse (suara langsung)", Color.rgb(22, 3, 7), 18);
        phone.setOnClickListener(v -> showMuse(true));
        home.addView(phone, new LinearLayout.LayoutParams(-1, dp(64)));

        // Musik MP3 + volume
        LinearLayout musicRow = row();
        musicBtn = bigBtn("♪ Musik MP3", Color.rgb(28, 3, 7), 16);
        musicBtn.setOnClickListener(v -> {
            try {
                if (music != null && music.isPlaying()) {
                    music.pause();
                    musicBtn.setText("▶ Musik MP3");
                    say("Musik dijeda");
                } else if (music != null) {
                    music.start();
                    musicBtn.setText("❚❚ Musik MP3");
                    say("Musik jalan");
                } else {
                    pickMusic();
                }
            } catch (Throwable e) { pickMusic(); }
        });
        musicBtn.setOnLongClickListener(v -> { pickMusic(); return true; });
        musicRow.addView(musicBtn, new LinearLayout.LayoutParams(dp(150), dp(56)));
        musicRow.addView(tv(" Volume", 13, Color.WHITE, true));
        SeekBar vol = new SeekBar(this);
        vol.setMax(100);
        vol.setProgress(35);
        vol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int pr, boolean u) {
                musicVol = pr / 100f;
                try { if (music != null) music.setVolume(musicVol, musicVol); } catch (Throwable ignored) {}
            }
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) {}
        });
        musicRow.addView(vol, new LinearLayout.LayoutParams(0, dp(56), 1));
        LinearLayout.LayoutParams mrp = new LinearLayout.LayoutParams(-1, dp(60));
        mrp.setMargins(0, dp(12), 0, dp(6));
        home.addView(musicRow, mrp);

        // Chat
        home.addView(tv("Chat Penonton", 20, Color.WHITE, true));
        chatBox = col();
        home.addView(chatBox);
        addChat("Muse AI", "Halo! Ikuti langkah 1-2-3 di atas. Chat penonton masuk ke sini, aku jawab tulisan dan suara.");
        LinearLayout chatRow = row();
        chatInput = new EditText(this);
        chatInput.setHint("Tulis pesan ke Muse…");
        chatInput.setTextColor(Color.WHITE);
        chatInput.setHintTextColor(Color.GRAY);
        chatInput.setBackground(bg(Color.rgb(30, 30, 35), 14, Color.rgb(90, 90, 100)));
        chatInput.setPadding(dp(12), dp(8), dp(12), dp(8));
        chatRow.addView(chatInput, new LinearLayout.LayoutParams(0, dp(52), 1));
        Button send = new Button(this);
        send.setText("Kirim");
        send.setAllCaps(false);
        send.setTextColor(Color.WHITE);
        send.setBackground(bg(Color.rgb(150, 0, 25), 14, 0));
        send.setOnClickListener(v -> {
            String m = chatInput.getText().toString().trim();
            if (m.isEmpty()) { say("Tulis pesan dulu."); return; }
            chatInput.setText("");
            askMuse("Mas Irwan", m);
        });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(86), dp(52));
        sp.setMargins(dp(8), 0, 0, 0);
        chatRow.addView(send, sp);
        LinearLayout.LayoutParams crp = new LinearLayout.LayoutParams(-1, dp(56));
        crp.setMargins(0, dp(8), 0, dp(4));
        home.addView(chatRow, crp);

        status = tv("Siap. Mulai dari langkah 1: Masuk Muse.", 13, Color.LTGRAY, false);
        status.setPadding(0, dp(12), 0, 0);
        home.addView(status);

        autoTalk();
    }

    void pickMusic() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("audio/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i, 9);
        } catch (Throwable e) { say("Pemilih musik tidak tersedia."); }
    }

    // ---------- Kunci live ----------
    void settings(int idx) {
        LinearLayout box = col();
        box.setPadding(dp(20), dp(10), dp(20), 0);
        String cur = p.getString("url" + idx, defs[idx]);
        String server = defs[idx], key = "";
        if (cur.length() > defs[idx].length() && cur.startsWith(defs[idx])) {
            key = cur.substring(defs[idx].length());
        } else if (!cur.isEmpty() && !cur.equals(defs[idx])) {
            int sl = cur.lastIndexOf('/');
            if (sl > 8) { server = cur.substring(0, sl + 1); key = cur.substring(sl + 1); }
        }
        box.addView(tv("Server RTMP", 13, Color.DKGRAY, true));
        EditText url = new EditText(this);
        url.setHint(idx == 1 ? "rtmp://server-tiktok/live/" : "Server RTMP");
        url.setText(server);
        box.addView(url);
        box.addView(tv("Kunci Live (tempel di sini)", 13, Color.DKGRAY, true));
        EditText keyEt = new EditText(this);
        keyEt.setHint("Tempel kunci live " + names[idx]);
        keyEt.setText(key);
        box.addView(keyEt);
        new AlertDialog.Builder(this)
                .setTitle("🔑 Kunci Live " + names[idx])
                .setMessage("Kunci disimpan hanya di HP ini.")
                .setView(box)
                .setPositiveButton("Simpan Kunci", (d, w) -> {
                    String sv = url.getText().toString().trim();
                    String k = keyEt.getText().toString().trim();
                    if (k.isEmpty()) { say("Kunci live masih kosong."); return; }
                    if (sv.isEmpty()) { say("Server RTMP masih kosong."); return; }
                    if (!sv.endsWith("/")) sv += "/";
                    p.edit().putString("url" + idx, sv + k).apply();
                    active[idx] = true;
                    toggles[idx].setText("Aktif");
                    toggles[idx].setBackground(bg(Color.rgb(0, 120, 60), 12, 0));
                    badges[idx].setText("🔑 Kunci siap");
                    badges[idx].setTextColor(Color.rgb(80, 255, 140));
                    say(names[idx] + " tersimpan, kunci live siap. Lanjut langkah 3: Mulai Live.");
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    // ---------- Live (kamera hanya dibuat di sini) ----------
    void toggleLive() {
        if (streaming) { stopLive(); return; }
        boolean any = false;
        for (int i = 0; i < 3; i++) if (active[i] && hasKey(i)) any = true;
        if (!any) {
            say("Pasang kunci live dulu (langkah 2).");
            new AlertDialog.Builder(this).setTitle("Pasang Kunci Live dulu")
                    .setItems(new String[]{"▶ YouTube", "♪ TikTok", "f Facebook"}, (d, w) -> settings(w))
                    .show();
            return;
        }
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, 1);
            say("Izinkan kamera dan mikrofon dulu, lalu tekan Mulai Live lagi.");
            return;
        }
        say("Menyiapkan kamera…");
        try {
            if (gl == null) {
                gl = new OpenGlView(this);
                preview.addView(gl, 0, new FrameLayout.LayoutParams(-1, -1));
            }
        } catch (Throwable e) {
            say("Kamera HP tidak bisa dibuka: " + e.getMessage());
            cleanupCamera();
            return;
        }
        // Tunggu permukaan GL siap, baru encoder. Semua dibungkus Throwable.
        h.postDelayed(this::startStreams, 700);
    }

    void startStreams() {
        if (streaming) return;
        try {
            if (gl == null || gl.getSurfaceTexture() == null) {
                say("Kamera belum siap, tekan Mulai Live lagi.");
                cleanupCamera();
                return;
            }
            ConnectChecker[] checks = new ConnectChecker[3];
            for (int i = 0; i < 3; i++) {
                final int idx = i;
                checks[i] = new ConnectChecker() {
                    public void onConnectionStarted(String u) { runOnUiThread(() -> say(names[idx] + " menyambung…")); }
                    public void onConnectionSuccess() {
                        runOnUiThread(() -> {
                            say(names[idx] + " LIVE");
                            badges[idx].setText("● LIVE");
                            badges[idx].setTextColor(Color.rgb(255, 80, 100));
                        });
                    }
                    public void onConnectionFailed(String r) { runOnUiThread(() -> say(names[idx] + " gagal: " + r)); }
                    public void onNewBitrate(long b) {}
                    public void onDisconnect() {
                        runOnUiThread(() -> {
                            badges[idx].setText(hasKey(idx) ? "🔑 Kunci siap" : "Belum ada kunci");
                            badges[idx].setTextColor(Color.rgb(80, 255, 140));
                        });
                    }
                    public void onAuthError() { runOnUiThread(() -> say(names[idx] + " kunci live ditolak")); }
                    public void onAuthSuccess() {}
                };
            }
            cam = new MultiCamera2(gl, checks, new ConnectChecker[0], new ConnectChecker[0], new ConnectChecker[0]);
            boolean ok = cam.prepareVideo(720, 1280, 30, 2500 * 1024, 0, 0)
                    && cam.prepareAudio(128 * 1024, 44100, true, true, true);
            if (!ok) {
                say("Encoder HP tidak siap, coba tekan Mulai Live lagi.");
                cleanupCamera();
                return;
            }
            try {
                if (avatarBmp != null) {
                    ImageObjectFilterRender f = new ImageObjectFilterRender();
                    f.setImage(avatarBmp);
                    f.setScale(72, 42);
                    f.setPosition(com.pedro.encoder.utils.gl.TranslateTo.CENTER);
                    cam.getGlInterface().setFilter(f);
                }
            } catch (Throwable ignored) {}
            StringBuilder tujuan = new StringBuilder();
            int jumlah = 0;
            for (int i = 0; i < 3; i++) {
                if (active[i] && hasKey(i)) {
                    cam.startStream(MultiType.RTMP, i, p.getString("url" + i, "").trim());
                    if (jumlah++ > 0) tujuan.append(" + ");
                    tujuan.append(names[i]);
                }
            }
            streaming = true;
            lastTalk = System.currentTimeMillis();
            liveBadge.setVisibility(View.VISIBLE);
            liveBtn.setText("■  Berhenti Live");
            say("LIVE ke " + jumlah + " platform: " + tujuan + ". Gambar Muse tampil di siaran.");
            addChat("Muse AI", "Live dimulai ke " + tujuan + ". Halo penonton!");
        } catch (Throwable e) {
            streaming = false;
            say("Live gagal: " + e.getMessage() + " — aplikasi tetap jalan, coba lagi.");
            cleanupCamera();
        }
    }

    void stopLive() {
        try {
            if (cam != null) for (int i = 0; i < 3; i++) {
                try { cam.stopStream(MultiType.RTMP, i); } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        streaming = false;
        liveBadge.setVisibility(View.GONE);
        liveBtn.setText("3  •  ◉  Mulai Live");
        say("Live berhenti.");
        cleanupCamera();
    }

    void cleanupCamera() {
        try { if (cam != null) cam.stopPreview(); } catch (Throwable ignored) {}
        cam = null;
        try {
            if (gl != null && gl.getParent() != null) ((ViewGroup) gl.getParent()).removeView(gl);
        } catch (Throwable ignored) {}
        gl = null;
    }

    // ---------- Muse (WebView hanya dibuka saat tombol ditekan) ----------
    void setupWeb() {
        if (web != null) return;
        try { web = new WebView(this); }
        catch (Throwable e) { web = null; say("WebView HP tidak tersedia."); return; }
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);
        web.addJavascriptInterface(new Object() {
            @JavascriptInterface public void answer(String text) {
                if (text != null && text.trim().length() > 2) {
                    runOnUiThread(() -> { addChat("Muse AI", text.trim()); speak(text.trim()); });
                }
            }
            @JavascriptInterface public void loggedIn() {
                p.edit().putBoolean("muse_logged", true).apply();
                runOnUiThread(() -> museStatus.setText("● Sudah masuk Muse"));
            }
        }, "LiveMuse");
        web.setWebViewClient(new WebViewClient() {
            public void onPageFinished(WebView v, String u) {
                try {
                    CookieManager.getInstance().flush();
                    v.evaluateJavascript(
                        "if(!/sign in|log in|masuk/i.test(document.body.innerText.slice(0,500)))LiveMuse.loggedIn();"
                        + "(function(){if(window.__lm)return;window.__lm=1;let last='';setInterval(()=>{"
                        + "let els=[...document.querySelectorAll('[data-testid*=message],.prose,article')];"
                        + "let t=els.length?els[els.length-1].innerText:'';"
                        + "if(t&&t!==last&&t.length>10){last=t;LiveMuse.answer(t);}},2500);})()", null);
                } catch (Throwable ignored) {}
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            public void onPermissionRequest(PermissionRequest r) {
                try { r.grant(r.getResources()); } catch (Throwable ignored) {}
            }
        });
    }

    void showMuse(boolean voiceCall) {
        setupWeb();
        if (web == null) return;
        try { web.loadUrl("https://muse.ai/"); } catch (Throwable ignored) {}
        if (web.getParent() != null) ((ViewGroup) web.getParent()).removeView(web);
        FrameLayout page = new FrameLayout(this);
        page.setBackgroundColor(Color.BLACK);
        LinearLayout wrap = col();
        LinearLayout top = row();
        Button back = new Button(this);
        back.setText("‹ Kembali");
        back.setOnClickListener(v -> root.removeView(page));
        top.addView(back);
        ImageView hav = new ImageView(this);
        if (avatarBmp != null) hav.setImageBitmap(avatarBmp);
        hav.setScaleType(ImageView.ScaleType.CENTER_CROP);
        top.addView(hav, new LinearLayout.LayoutParams(dp(40), dp(40)));
        top.addView(tv("  Muse AI — sesi tersimpan", 17, Color.WHITE, true));
        wrap.addView(top);
        wrap.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        page.addView(wrap);
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));
        if (voiceCall) {
            say("Menyambungkan telepon Muse…");
            String js = "(function(){let n=0;let iv=setInterval(()=>{n++;"
                    + "let b=[...document.querySelectorAll('button')].find(x=>/voice|call|telepon|suara/i.test((x.getAttribute('aria-label')||'')+' '+(x.title||'')));"
                    + "if(b){b.click();clearInterval(iv);}if(n>20)clearInterval(iv);},1000);})()";
            h.postDelayed(() -> {
                try { if (web != null) web.evaluateJavascript(js, null); } catch (Throwable ignored) {}
            }, 1500);
        }
    }

    void askMuse(String who, String msg) {
        addChat(who, msg);
        if (web == null) {
            say("Masuk Muse dulu (langkah 1), baru chat dibalas Muse.");
            return;
        }
        String prompt = "Penonton live " + who + " bertanya: " + msg
                + " Jawab singkat ramah Bahasa Indonesia untuk dibacakan saat live.";
        String js = "(function(){let e=document.querySelector('textarea,[contenteditable=true]');if(!e)return;"
                + "e.focus();document.execCommand('insertText',false," + JSONObject.quote(prompt) + ");"
                + "e.dispatchEvent(new InputEvent('input',{bubbles:true}));"
                + "setTimeout(()=>{let b=[...document.querySelectorAll('button')].find(x=>/send|kirim/i.test(x.getAttribute('aria-label')||x.innerText));"
                + "if(b)b.click();else e.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',bubbles:true}));},500);})()";
        try { web.evaluateJavascript(js, null); } catch (Throwable ignored) {}
    }

    void addChat(String who, String msg) {
        lastTalk = System.currentTimeMillis();
        LinearLayout bubble = col();
        bubble.setPadding(dp(14), dp(10), dp(14), dp(10));
        boolean muse = who.contains("Muse");
        bubble.setBackground(bg(muse ? Color.rgb(45, 0, 10) : Color.rgb(28, 28, 30), 18,
                muse ? Color.rgb(230, 0, 40) : Color.DKGRAY));
        bubble.addView(tv(who, 14, muse ? Color.rgb(255, 80, 100) : Color.WHITE, true));
        bubble.addView(tv(msg, 16, Color.WHITE, false));
        if (muse) {
            TextView sp = tv("🔊 Dengarkan Suara  ▶", 14, Color.WHITE, true);
            sp.setOnClickListener(v -> speak(msg));
            bubble.addView(sp);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(muse ? dp(40) : dp(20), dp(6), muse ? 0 : dp(20), dp(6));
        chatBox.addView(bubble, lp);
        while (chatBox.getChildCount() > 30) chatBox.removeViewAt(0);
    }

    void speak(String t) {
        try {
            voice.speak(t, ok -> {
                if (!ok) runOnUiThread(() -> say("Suara Muse gagal, cek internet HP."));
            });
        } catch (Throwable ignored) {}
    }

    // Sapaan otomatis penonton tiap 15–30 detik bila live dan sepi.
    void autoTalk() {
        h.postDelayed(new Runnable() {
            public void run() {
                try {
                    int jeda = Math.max(15, Math.min(30, p.getInt("auto_seconds", 20)));
                    if (streaming && System.currentTimeMillis() - lastTalk >= jeda * 1000L) {
                        String[] sapa = {
                            "Halo penonton! Selamat datang di live Muse. Yang baru masuk, tulis halo di chat ya, nanti langsung aku balas.",
                            "Halo semuanya! Jangan cuma nonton, ayo komentar. Tanya apa saja, Muse siap menjawab dengan suara.",
                            "Selamat datang yang baru bergabung! Absen dulu di chat, dari kota mana saja nih?",
                            "Halo halo! Live masih jalan bareng Muse. Kirim pertanyaan kalian, biar obrolannya makin seru.",
                            "Terima kasih sudah mampir! Tulis komentar ya, aku bacakan dan jawab langsung.",
                            "Halo penonton setia! Mau bahas apa hari ini? Tulis di chat, jangan malu-malu."};
                        String kata = sapa[talkIdx++ % sapa.length];
                        addChat("Muse AI", kata);
                        speak(kata);
                    }
                } catch (Throwable ignored) {}
                h.postDelayed(this, 1000);
            }
        }, 1000);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 9 && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                Uri u = data.getData();
                try {
                    getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Throwable ignored) {}
                if (music != null) music.release();
                music = MediaPlayer.create(this, u);
                music.setLooping(true);
                music.setVolume(musicVol, musicVol);
                music.start();
                musicBtn.setText("❚❚ Musik MP3");
                say("Musik latar jalan, Muse tetap jawab chat.");
            } catch (Throwable e) { say("Musik gagal: " + e.getMessage()); }
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        boolean ok = res.length > 0;
        for (int r : res) if (r != PackageManager.PERMISSION_GRANTED) ok = false;
        say(ok ? "Izin aktif. Tekan Mulai Live lagi." : "Izin belum lengkap, tekan Mulai Live untuk meminta lagi.");
    }

    @Override
    protected void onPause() {
        try { CookieManager.getInstance().flush(); } catch (Throwable ignored) {}
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        try { CookieManager.getInstance().flush(); } catch (Throwable ignored) {}
        try { if (streaming) stopLive(); } catch (Throwable ignored) {}
        try { if (music != null) music.release(); } catch (Throwable ignored) {}
        super.onDestroy();
    }
}
