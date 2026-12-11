package com.multilivestudio.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.util.Size;
import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.media.MediaPlayer;
import android.database.Cursor;
import android.provider.MediaStore;
import android.content.pm.PackageManager;
import androidx.activity.ComponentActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.tiktok.open.sdk.auth.AuthApi;
import com.tiktok.open.sdk.auth.AuthRequest;
import com.tiktok.open.sdk.auth.AuthResponse;
import com.tiktok.open.sdk.auth.utils.PKCEUtils;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.security.SecureRandom;
import java.util.ArrayList;
import android.view.*;
import android.widget.*;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class MainActivity extends ComponentActivity {
    private static final int REQ_MEDIA = 301;
    private static final int REQ_CAMERA = 302;
    private static final int REQ_NOTIFICATIONS = 303;
    private static final int MEDIA_VIDEO = 1;
    private static final int MEDIA_AUDIO = 2;
    private static final int MEDIA_IMAGE = 3;
    private final int BG = Color.rgb(5, 13, 29);
    private final int PANEL = Color.rgb(13, 27, 51);
    private final int BLUE = Color.rgb(0, 184, 255);
    private final int WHITE = Color.WHITE;
    private VideoView video;
    private ImageView imagePreview;
    private PreviewView cameraPreview;
    private Uri musicUri;
    private android.media.MediaPlayer videoPlayer;
    private int videoVolume = 100, musicVolume = 80;
    private boolean videoMuted = false, musicMuted = false;
    private TextView videoVolumeValue, musicVolumeValue;
    private SeekBar videoVolumeBar, musicVolumeBar;
    private Button videoMuteButton, musicMuteButton;
    private TextView status, previewPlaceholder;
    private LinearLayout quickVideoItems;
    private TextView quickVideoHint;
    private Uri videoUri;
    private int pendingMediaType = 0;
    private ProcessCameraProvider cameraProvider;
    private boolean frontCamera = false;
    private final ExecutorService thumbnailExecutor = Executors.newFixedThreadPool(3);
    private final Handler thumbnailHandler = new Handler(Looper.getMainLooper());
    private boolean unlockPromptShowing = false;
    private boolean authenticatedThisForeground = false;
    private boolean pendingMusicStart = false;
    private CheckBox youtube, tiktok, facebook;
    private boolean youtubeSelected, tiktokSelected, facebookSelected, instagramSelected;
    private final ExecutorService oauthExecutor = Executors.newSingleThreadExecutor();
    private AuthApi tiktokAuthApi;
    private static final String TIKTOK_VERIFIER_KEY = "tiktok_pkce_verifier";
    private static final String TIKTOK_STATE_KEY = "tiktok_oauth_state";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(4, 10, 22));
        getWindow().setNavigationBarColor(Color.rgb(4, 10, 22));
        android.content.SharedPreferences prefs = getSharedPreferences("studio_settings", MODE_PRIVATE);
        videoVolume = prefs.getInt("video_volume", 100);
        musicVolume = prefs.getInt("music_volume", 80);
        videoMuted = prefs.getBoolean("video_muted", false);
        musicMuted = prefs.getBoolean("music_muted", false);
        youtubeSelected = prefs.getBoolean("youtube_selected", false);
        tiktokSelected = prefs.getBoolean("tiktok_selected", false);
        facebookSelected = prefs.getBoolean("facebook_selected", false);
        instagramSelected = prefs.getBoolean("instagram_selected", false);
        if (!requestDeviceUnlockIfEnabled()) {
            buildScreen();
            handleTikTokCallback(getIntent());
        }
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(14), dp(16), dp(26));
        scroll.addView(root);

        // Header
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo = text("ML", 17, WHITE, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(round(0xFF007FC4, 12, 0xFF38C7FF, 1));
        topBar.addView(logo, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout brandBlock = new LinearLayout(this);
        brandBlock.setOrientation(LinearLayout.VERTICAL);
        TextView brand = text("MULTI LIVE STUDIO", 18, WHITE, true);
        TextView tagline = text("LIVE VIDEO CONTROL", 10, 0xFF91B8D8, true);
        brandBlock.addView(brand);
        brandBlock.addView(tagline);
        LinearLayout.LayoutParams brandLp = new LinearLayout.LayoutParams(0, -2, 1);
        brandLp.leftMargin = dp(11);
        topBar.addView(brandBlock, brandLp);

        Button gear = new Button(this);
        gear.setText("⚙");
        gear.setTextSize(21);
        gear.setTextColor(WHITE);
        gear.setAllCaps(false);
        gear.setPadding(0, 0, 0, 0);
        gear.setBackground(round(0xFF12365A, 12, 0xFF2878A8, 1));
        gear.setOnClickListener(v -> openSettings());
        topBar.addView(gear, new LinearLayout.LayoutParams(dp(46), dp(46)));
        root.addView(topBar, matchWrap());

        // Clear studio status
        LinearLayout statusPanel = panel();
        statusPanel.setOrientation(LinearLayout.HORIZONTAL);
        statusPanel.setGravity(Gravity.CENTER_VERTICAL);
        statusPanel.setPadding(dp(13), dp(11), dp(13), dp(11));
        TextView dot = text("●", 13, 0xFF65E6B2, true);
        statusPanel.addView(dot);
        status = text("  STUDIO SIAP DIGUNAKAN", 12, WHITE, true);
        statusPanel.addView(status);
        LinearLayout.LayoutParams statusLp = matchWrap();
        statusLp.topMargin = dp(15);
        root.addView(statusPanel, statusLp);

        TextView liveNotice = text("SIARAN RTMP/RTMPS MANUAL  •  LOGIN TIKTOK RESMI  •  LIVE API BELUM AKTIF", 11, 0xFFFFC477, true);
        LinearLayout.LayoutParams liveNoticeLp = matchWrap();
        liveNoticeLp.topMargin = dp(7);
        root.addView(liveNotice, liveNoticeLp);

        // Main video stage
        TextView videoTitle = text("PRATINJAU VIDEO", 14, WHITE, true);
        LinearLayout.LayoutParams titleLp = matchWrap();
        titleLp.topMargin = dp(20);
        root.addView(videoTitle, titleLp);
        TextView videoHint = text("Pilih video dari galeri untuk ditampilkan di sini", 11, 0xFF91A9C8, false);
        LinearLayout.LayoutParams hintLp = matchWrap();
        hintLp.topMargin = dp(3);
        root.addView(videoHint, hintLp);

        FrameLayout preview = new FrameLayout(this);
        preview.setBackground(round(Color.BLACK, 18, 0xFF2878A8, 1));
        preview.setClipToOutline(true);
        video = new VideoView(this);
        video.setOnCompletionListener(mp -> video.start());
        preview.addView(video, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        imagePreview = new ImageView(this);
        imagePreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imagePreview.setVisibility(View.GONE);
        preview.addView(imagePreview, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        cameraPreview = new PreviewView(this);
        cameraPreview.setVisibility(View.GONE);
        preview.addView(cameraPreview, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        previewPlaceholder = text("PILIH GAMBAR ATAU PEMUTAR", 12, 0xFF9BB8D7, true);
        previewPlaceholder.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams previewLabelLp = new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER);
        preview.addView(previewPlaceholder, previewLabelLp);
        LinearLayout.LayoutParams previewLp = matchWrap();
        previewLp.height = dp(220);
        previewLp.topMargin = dp(10);
        root.addView(preview, previewLp);

        // Quick video library for switching clips without reopening the full picker
        LinearLayout quickLibrary = panel();
        quickLibrary.setPadding(dp(12), dp(11), dp(12), dp(11));
        LinearLayout libraryHeader = new LinearLayout(this);
        libraryHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView libraryTitle = text("LIBRARY VIDEO", 13, WHITE, true);
        libraryHeader.addView(libraryTitle, new LinearLayout.LayoutParams(0, -2, 1));
        Button refreshLibrary = smallButton("↻ MUAT ULANG");
        refreshLibrary.setOnClickListener(v -> browseMedia(MEDIA_VIDEO));
        libraryHeader.addView(refreshLibrary);
        quickLibrary.addView(libraryHeader, matchWrap());
        quickVideoHint = text("Video terbaru akan tampil di sini untuk pergantian cepat.", 10, 0xFF91A9C8, false);
        LinearLayout.LayoutParams quickHintLp = matchWrap();
        quickHintLp.topMargin = dp(4);
        quickLibrary.addView(quickVideoHint, quickHintLp);
        HorizontalScrollView quickScroll = new HorizontalScrollView(this);
        quickScroll.setHorizontalScrollBarEnabled(false);
        quickVideoItems = new LinearLayout(this);
        quickVideoItems.setOrientation(LinearLayout.HORIZONTAL);
        quickVideoItems.setPadding(0, dp(8), 0, dp(3));
        quickScroll.addView(quickVideoItems, new HorizontalScrollView.LayoutParams(-2, -2));
        LinearLayout.LayoutParams quickScrollLp = matchWrap();
        quickScrollLp.topMargin = dp(3);
        quickLibrary.addView(quickScroll, quickScrollLp);
        LinearLayout.LayoutParams quickLibraryLp = matchWrap();
        quickLibraryLp.topMargin = dp(10);
        root.addView(quickLibrary, quickLibraryLp);

        // Compact two-column studio menu with recognizable symbols
        LinearLayout playerChoices = new LinearLayout(this);
        playerChoices.setOrientation(LinearLayout.VERTICAL);
        playerChoices.setPadding(dp(12), dp(12), dp(12), dp(12));
        playerChoices.setBackground(round(PANEL, 16, 0xFF1C4269, 1));
        playerChoices.addView(text("MENU STUDIO", 13, WHITE, true), matchWrap());

        GridLayout menuGrid = new GridLayout(this);
        menuGrid.setColumnCount(2);
        menuGrid.setUseDefaultMargins(false);

        Button imageButton = smallButton("▧  GAMBAR");
        imageButton.setOnClickListener(v -> browseMedia(MEDIA_IMAGE));
        Button videoButton = smallButton("▶  VIDEO");
        videoButton.setOnClickListener(v -> browseMedia(MEDIA_VIDEO));
        Button audioButton = smallButton("♫  MUSIK");
        audioButton.setOnClickListener(v -> browseMedia(MEDIA_AUDIO));
        Button cameraButton = smallButton("◉  KAMERA");
        cameraButton.setOnClickListener(v -> startCameraMode());
        Button switchCameraButton = smallButton("↻  GANTI KAMERA");
        switchCameraButton.setOnClickListener(v -> {
            frontCamera = !frontCamera;
            if (cameraPreview.getVisibility() == View.VISIBLE) bindCamera();
        });
        Button broadcastButton = smallButton("●  LIVE RTMP");
        broadcastButton.setOnClickListener(v -> launchBroadcast());
        Button gameLiveButton = smallButton("🎮  LIVE GAME");
        gameLiveButton.setOnClickListener(v -> launchScreenBroadcast());

        Button[] menuButtons = {imageButton, videoButton, audioButton, cameraButton,
            switchCameraButton, broadcastButton, gameLiveButton};
        for (int i = 0; i < menuButtons.length; i++) {
            Button item = menuButtons[i];
            item.setTextSize(12);
            item.setAllCaps(false);
            item.setMinHeight(dp(54));
            item.setPadding(dp(5), dp(5), dp(5), dp(5));
            GridLayout.LayoutParams tileLp = new GridLayout.LayoutParams(
                GridLayout.spec(i / 2), GridLayout.spec(i % 2, 1f));
            tileLp.width = 0;
            tileLp.height = dp(58);
            tileLp.setMargins(dp(3), dp(4), dp(3), dp(4));
            menuGrid.addView(item, tileLp);
        }
        LinearLayout.LayoutParams menuGridLp = matchWrap();
        menuGridLp.topMargin = dp(5);
        playerChoices.addView(menuGrid, menuGridLp);
        LinearLayout.LayoutParams choicesLp = matchWrap();
        choicesLp.topMargin = dp(10);
        root.addView(playerChoices, choicesLp);

        LinearLayout playback = new LinearLayout(this);
        playback.setOrientation(LinearLayout.HORIZONTAL);
        playback.setGravity(Gravity.CENTER);
        Button playVideo = smallButton("▶  PUTAR");
        playVideo.setOnClickListener(v -> {
            if (videoUri != null) video.start(); else setStatus("Pilih video terlebih dahulu", false);
        });
        Button pauseVideo = smallButton("Ⅱ  JEDA");
        pauseVideo.setOnClickListener(v -> video.pause());
        playback.addView(playVideo, weightParams());
        playback.addView(pauseVideo, weightParams());
        LinearLayout.LayoutParams playbackLp = matchWrap();
        playbackLp.topMargin = dp(7);
        root.addView(playback, playbackLp);

        LinearLayout videoAudioPanel = panel();
        videoAudioPanel.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout videoAudioHeader = new LinearLayout(this);
        videoAudioHeader.setGravity(Gravity.CENTER_VERTICAL);
        videoAudioHeader.addView(text("VOLUME VIDEO", 12, WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        videoVolumeValue = text(videoMuted ? "MUTE" : videoVolume + "%", 12, 0xFF91DFFF, true);
        videoAudioHeader.addView(videoVolumeValue);
        videoAudioPanel.addView(videoAudioHeader, matchWrap());
        LinearLayout videoAudioControls = new LinearLayout(this);
        videoAudioControls.setGravity(Gravity.CENTER_VERTICAL);
        videoMuteButton = smallButton(videoMuted ? "UNMUTE" : "MUTE");
        videoMuteButton.setOnClickListener(v -> {
            videoMuted = !videoMuted; saveAudioPreferences(); applyVideoVolume(); updateVideoVolumeUi();
        });
        videoVolumeBar = new SeekBar(this);
        videoVolumeBar.setMax(100); videoVolumeBar.setProgress(videoVolume); videoVolumeBar.setEnabled(!videoMuted);
        videoVolumeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                if (!fromUser) return;
                videoVolume = value; videoMuted = false; saveAudioPreferences(); applyVideoVolume(); updateVideoVolumeUi();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        videoAudioControls.addView(videoMuteButton, new LinearLayout.LayoutParams(dp(88), dp(44)));
        LinearLayout.LayoutParams videoSeekLp = new LinearLayout.LayoutParams(0, -2, 1);
        videoSeekLp.leftMargin = dp(8); videoAudioControls.addView(videoVolumeBar, videoSeekLp);
        videoAudioPanel.addView(videoAudioControls, matchWrap());
        LinearLayout.LayoutParams videoAudioLp = matchWrap(); videoAudioLp.topMargin = dp(6);
        root.addView(videoAudioPanel, videoAudioLp);

        // Separate music controls
        LinearLayout musicPanel = panel();
        musicPanel.setPadding(dp(14), dp(14), dp(14), dp(14));
        TextView musicTitle = text("MUSIK LATAR", 14, WHITE, true);
        musicPanel.addView(musicTitle, matchWrap());
        TextView musicHint = text("Musik dikontrol terpisah dari video.", 11, 0xFF91A9C8, false);
        LinearLayout.LayoutParams musicHintLp = matchWrap();
        musicHintLp.topMargin = dp(3);
        musicPanel.addView(musicHint, musicHintLp);
        Button chooseMusic = smallButton("♫  PILIH MUSIK DARI PENYIMPANAN");
        chooseMusic.setOnClickListener(v -> browseMedia(MEDIA_AUDIO));
        LinearLayout.LayoutParams chooseMusicLp = matchWrap();
        chooseMusicLp.topMargin = dp(9);
        musicPanel.addView(chooseMusic, chooseMusicLp);
        LinearLayout musicActions = new LinearLayout(this);
        musicActions.setOrientation(LinearLayout.HORIZONTAL);
        Button playMusic = smallButton("▶  PUTAR");
        playMusic.setOnClickListener(v -> playMusic());
        Button pauseMusic = smallButton("Ⅱ  JEDA");
        pauseMusic.setOnClickListener(v -> pauseMusic());
        Button stopMusic = smallButton("■  STOP");
        stopMusic.setOnClickListener(v -> stopMusic());
        musicActions.addView(playMusic, weightParams());
        musicActions.addView(pauseMusic, weightParams());
        musicActions.addView(stopMusic, weightParams());
        LinearLayout.LayoutParams musicActionsLp = matchWrap();
        musicActionsLp.topMargin = dp(7);
        musicPanel.addView(musicActions, musicActionsLp);

        LinearLayout musicVolumeHeader = new LinearLayout(this);
        musicVolumeHeader.setGravity(Gravity.CENTER_VERTICAL);
        musicVolumeHeader.addView(text("VOLUME MUSIK", 12, WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        musicVolumeValue = text(musicMuted ? "MUTE" : musicVolume + "%", 12, 0xFF91DFFF, true);
        musicVolumeHeader.addView(musicVolumeValue);
        LinearLayout.LayoutParams musicHeaderLp = matchWrap(); musicHeaderLp.topMargin = dp(12);
        musicPanel.addView(musicVolumeHeader, musicHeaderLp);
        LinearLayout musicVolumeControls = new LinearLayout(this);
        musicVolumeControls.setGravity(Gravity.CENTER_VERTICAL);
        musicMuteButton = smallButton(musicMuted ? "UNMUTE" : "MUTE");
        musicMuteButton.setOnClickListener(v -> {
            musicMuted = !musicMuted; saveAudioPreferences(); applyMusicVolume(); updateMusicVolumeUi();
        });
        musicVolumeBar = new SeekBar(this);
        musicVolumeBar.setMax(100); musicVolumeBar.setProgress(musicVolume); musicVolumeBar.setEnabled(!musicMuted);
        musicVolumeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                if (!fromUser) return;
                musicVolume = value; musicMuted = false; saveAudioPreferences(); applyMusicVolume(); updateMusicVolumeUi();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        musicVolumeControls.addView(musicMuteButton, new LinearLayout.LayoutParams(dp(88), dp(44)));
        LinearLayout.LayoutParams musicSeekLp = new LinearLayout.LayoutParams(0, -2, 1);
        musicSeekLp.leftMargin = dp(8); musicVolumeControls.addView(musicVolumeBar, musicSeekLp);
        LinearLayout.LayoutParams musicControlsLp = matchWrap(); musicControlsLp.topMargin = dp(3);
        musicPanel.addView(musicVolumeControls, musicControlsLp);

        LinearLayout.LayoutParams musicPanelLp = matchWrap();
        musicPanelLp.topMargin = dp(12);
        root.addView(musicPanel, musicPanelLp);

        TextView footer = text("MULTI LIVE STUDIO  •  PERSONAL EDITION", 10, 0xFF6F8AAE, true);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerLp = matchWrap();
        footerLp.topMargin = dp(20);
        root.addView(footer, footerLp);
        setContentView(scroll);
        refreshQuickVideoLibrary();
    }

    private void launchBroadcast() {
        ArrayList<String> platforms = new ArrayList<>();
        if (youtubeSelected) platforms.add("youtube");
        if (tiktokSelected) platforms.add("tiktok");
        if (facebookSelected) platforms.add("facebook");
        if (instagramSelected) platforms.add("instagram");
        if (platforms.isEmpty()) {
            new AlertDialog.Builder(this)
                .setMessage("Pilih platform dan simpan URL RTMP serta Stream Key melalui Pengaturan terlebih dahulu.")
                .setPositiveButton("BUKA PENGATURAN", (d, w) -> openSettings())
                .setNegativeButton("BATAL", null).show();
            return;
        }
        ArrayList<String> urls = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();
        for (String platform : platforms) {
            String server = readSecure(platform + "_server");
            String key = readSecure(platform + "_key");
            if (server.isEmpty() || key.isEmpty()) {
                new AlertDialog.Builder(this)
                    .setMessage("URL RTMP atau Stream Key untuk " + platform.toUpperCase() + " belum diatur. Lengkapi semua tujuan yang dipilih.")
                    .setPositiveButton("ATUR SEKARANG", (d, w) -> openRtmpConfigDialog(platform))
                    .setNegativeButton("BATAL", null).show();
                return;
            }
            String endpoint = RtmpEndpoint.buildEndpoint(server, key);
            if (endpoint == null) {
                new AlertDialog.Builder(this)
                    .setMessage("Alamat server atau Stream Key " + platform.toUpperCase() + " tidak valid. Periksa kembali pengaturannya.")
                    .setPositiveButton("ATUR ULANG", (d, w) -> openRtmpConfigDialog(platform))
                    .setNegativeButton("BATAL", null).show();
                return;
            }
            urls.add(endpoint);
            labels.add(platform);
        }
        Intent intent = new Intent(this, BroadcastActivity.class);
        intent.putStringArrayListExtra(BroadcastActivity.EXTRA_URLS, urls);
        intent.putStringArrayListExtra(BroadcastActivity.EXTRA_LABELS, labels);
        startActivity(intent);
    }

    private void launchScreenBroadcast() {
        ArrayList<String> platforms = new ArrayList<>();
        if (youtubeSelected) platforms.add("youtube");
        if (tiktokSelected) platforms.add("tiktok");
        if (facebookSelected) platforms.add("facebook");
        if (instagramSelected) platforms.add("instagram");
        if (platforms.isEmpty()) {
            new AlertDialog.Builder(this)
                .setMessage("Pilih platform dan simpan URL RTMP serta Stream Key melalui Pengaturan terlebih dahulu.")
                .setPositiveButton("BUKA PENGATURAN", (d, w) -> openSettings())
                .setNegativeButton("BATAL", null).show();
            return;
        }
        ArrayList<String> urls = new ArrayList<>();
        ArrayList<String> labels = new ArrayList<>();
        for (String platform : platforms) {
            String server = readSecure(platform + "_server");
            String key = readSecure(platform + "_key");
            String endpoint = server.isEmpty() || key.isEmpty() ? null : RtmpEndpoint.buildEndpoint(server, key);
            if (endpoint == null) {
                new AlertDialog.Builder(this)
                    .setMessage("Konfigurasi RTMP " + platform.toUpperCase() + " belum lengkap atau tidak valid.")
                    .setPositiveButton("ATUR SEKARANG", (d, w) -> openRtmpConfigDialog(platform))
                    .setNegativeButton("BATAL", null).show();
                return;
            }
            urls.add(endpoint);
            labels.add(platform);
        }
        Intent intent = new Intent(this, ScreenBroadcastActivity.class);
        intent.putStringArrayListExtra(ScreenBroadcastActivity.EXTRA_URLS, urls);
        intent.putStringArrayListExtra(ScreenBroadcastActivity.EXTRA_LABELS, labels);
        startActivity(intent);
    }

    private void openSettings() {
        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setPadding(dp(8), dp(4), dp(8), dp(4));
        GridLayout settingsGrid = new GridLayout(this);
        settingsGrid.setColumnCount(2);
        Button integrations = actionButton("🔗\\nPLATFORM & RTMP", true);
        integrations.setOnClickListener(v -> openIntegrationSettings());
        Button security = actionButton("🛡\\nKEAMANAN", false);
        security.setOnClickListener(v -> openSecuritySettings());
        Button[] settingsButtons = {integrations, security};
        for (int i = 0; i < settingsButtons.length; i++) {
            Button item = settingsButtons[i];
            item.setTextSize(12);
            item.setAllCaps(false);
            item.setMinHeight(dp(68));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                GridLayout.spec(0), GridLayout.spec(i, 1f));
            lp.width = 0;
            lp.height = dp(68);
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            settingsGrid.addView(item, lp);
        }
        menu.addView(settingsGrid, matchWrap());
        TextView hint = text("Pilih tujuan siaran manual atau atur keamanan perangkat.", 11, 0xFF9BB8D7, false);
        LinearLayout.LayoutParams hintLp = matchWrap(); hintLp.topMargin = dp(8);
        menu.addView(hint, hintLp);
        new AlertDialog.Builder(this)
            .setTitle("PENGATURAN  ⚙")
            .setView(menu)
            .setNegativeButton("TUTUP", (d, w) -> d.dismiss())
            .show();
    }

    private void openSecuritySettings() {
        android.app.KeyguardManager km = (android.app.KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        boolean secureDevice = km != null && km.isDeviceSecure();
        android.content.SharedPreferences prefs = getSharedPreferences("studio_settings", MODE_PRIVATE);
        CheckBox lock = new CheckBox(this);
        lock.setText("Kunci aplikasi dengan PIN, pola, atau biometrik perangkat");
        lock.setTextColor(WHITE);
        lock.setChecked(prefs.getBoolean("app_lock_enabled", false));
        TextView details = text("Stream Key disimpan terenkripsi dengan Android Keystore dan backup aplikasi dinonaktifkan. Gunakan RTMPS untuk mengenkripsi transmisi; RTMP biasa tidak mengenkripsi aliran data.", 12, 0xFFB8CBE0, false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(8), dp(4), dp(8), dp(4));
        box.addView(details, matchWrap());
        LinearLayout.LayoutParams lp = matchWrap(); lp.topMargin = dp(12);
        box.addView(lock, lp);
        new AlertDialog.Builder(this).setTitle("KEAMANAN & PRIVASI").setView(box)
            .setPositiveButton("SIMPAN", (dialog, which) -> {
                if (lock.isChecked() && !secureDevice) {
                    new AlertDialog.Builder(this).setMessage("Aktifkan kunci layar PIN, pola, atau biometrik di pengaturan Android terlebih dahulu.")
                        .setPositiveButton("OK", null).show();
                    return;
                }
                prefs.edit().putBoolean("app_lock_enabled", lock.isChecked()).apply();
                setStatus(lock.isChecked() ? "Kunci aplikasi aktif untuk pembukaan berikutnya" : "Kunci aplikasi nonaktif", true);
            })
            .setNeutralButton("HAPUS STREAM KEY", (dialog, which) -> {
                new AlertDialog.Builder(this).setTitle("Hapus kredensial?")
                    .setMessage("Semua alamat RTMP dan Stream Key yang tersimpan akan dihapus.")
                    .setNegativeButton("BATAL", null)
                    .setPositiveButton("HAPUS", (d, w) -> {
                        getSharedPreferences("studio_rtmp_secure", MODE_PRIVATE).edit().clear().apply();
                        setStatus("Semua kredensial RTMP dihapus", true);
                    }).show();
            })
            .setNegativeButton("TUTUP", null).show();
    }

    private boolean requestDeviceUnlockIfEnabled() {
        if (!getSharedPreferences("studio_settings", MODE_PRIVATE).getBoolean("app_lock_enabled", false)) return false;
        android.app.KeyguardManager km = (android.app.KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (km == null || !km.isDeviceSecure()) {
            getSharedPreferences("studio_settings", MODE_PRIVATE).edit().putBoolean("app_lock_enabled", false).apply();
            return false;
        }
        Intent intent = km.createConfirmDeviceCredentialIntent("Buka MULTI LIVE STUDIO", "Verifikasi identitas untuk melanjutkan");
        if (intent == null) return false;
        unlockPromptShowing = true;
        startActivityForResult(intent, 404);
        return true;
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 404) {
            unlockPromptShowing = false;
            if (resultCode == RESULT_OK) {
                authenticatedThisForeground = true;
                if (status == null) buildScreen();
            } else finish();
        }
    }

    @Override protected void onStop() {
        super.onStop();
        if (!unlockPromptShowing && getSharedPreferences("studio_settings", MODE_PRIVATE).getBoolean("app_lock_enabled", false)) {
            authenticatedThisForeground = false;
        }
    }

    @Override protected void onStart() {
        super.onStart();
        if (getSharedPreferences("studio_settings", MODE_PRIVATE).getBoolean("app_lock_enabled", false)
                && !authenticatedThisForeground && !unlockPromptShowing) {
            if (!requestDeviceUnlockIfEnabled()) buildScreen();
        }
    }

    private void openIntegrationSettings() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(8), dp(4), dp(8), dp(4));

        TextView intro = text("Pilih tujuan siaran. TikTok dapat dihubungkan melalui Login Kit resmi jika konfigurasi aplikasi dan backend sudah lengkap. YouTube, Facebook, dan Instagram masih menggunakan dashboard serta RTMP manual.", 12, 0xFFB8CBE0, false);
        content.addView(intro, matchWrap());

        CheckBox yt = platformCheck("▶", "YouTube", "Pilih tujuan siaran");
        CheckBox tt = platformCheck("♪", "TikTok", "Pilih tujuan siaran");
        CheckBox fb = platformCheck("f", "Facebook", "Pilih tujuan siaran");
        CheckBox ig = platformCheck("◎", "Instagram", "Pilih tujuan siaran");
        yt.setChecked(youtubeSelected);
        tt.setChecked(tiktokSelected);
        fb.setChecked(facebookSelected);
        ig.setChecked(instagramSelected);
        GridLayout platformGrid = new GridLayout(this);
        platformGrid.setColumnCount(2);
        CheckBox[] platformChecks = {yt, tt, fb, ig};
        for (int i = 0; i < platformChecks.length; i++) {
            CheckBox item = platformChecks[i];
            GridLayout.LayoutParams platformLp = new GridLayout.LayoutParams(
                GridLayout.spec(i / 2), GridLayout.spec(i % 2, 1f));
            platformLp.width = 0;
            platformLp.height = dp(54);
            platformLp.setMargins(dp(3), dp(2), dp(3), dp(2));
            platformGrid.addView(item, platformLp);
        }
        LinearLayout.LayoutParams platformGridLp = matchWrap();
        platformGridLp.topMargin = dp(8);
        content.addView(platformGrid, platformGridLp);

        Button savePlatforms = actionButton("SIMPAN PILIHAN PLATFORM", true);
        LinearLayout.LayoutParams savePlatformsLp = matchWrap();
        savePlatformsLp.topMargin = dp(8);
        content.addView(savePlatforms, savePlatformsLp);
        savePlatforms.setOnClickListener(v -> {
            youtubeSelected = yt.isChecked();
            tiktokSelected = tt.isChecked();
            facebookSelected = fb.isChecked();
            instagramSelected = ig.isChecked();
            getSharedPreferences("studio_settings", MODE_PRIVATE).edit()
                .putBoolean("youtube_selected", youtubeSelected)
                .putBoolean("tiktok_selected", tiktokSelected)
                 .putBoolean("facebook_selected", facebookSelected)
                .putBoolean("instagram_selected", instagramSelected)
                .apply();
            StringBuilder selected = new StringBuilder();
            if (youtubeSelected) selected.append("YouTube, ");
            if (tiktokSelected) selected.append("TikTok, ");
            if (facebookSelected) selected.append("Facebook, ");
            if (instagramSelected) selected.append("Instagram, ");
            if (selected.length() > 0) selected.setLength(selected.length() - 2);
            setStatus(selected.length() == 0 ? "Belum ada platform dipilih" : "Platform tersimpan: " + selected, selected.length() > 0);
            new AlertDialog.Builder(this)
                .setMessage(selected.length() == 0 ? "Belum ada platform yang dipilih." : "Pilihan platform berhasil disimpan: " + selected)
                .setPositiveButton("OK", null).show();
        });

        addPlatformLoginButton(content, "▶", "BUKA YOUTUBE STUDIO", "https://studio.youtube.com/");
        addTikTokConnectButton(content);
        addPlatformLoginButton(content, "♪", "BUKA TIKTOK LIVE CENTER", "https://www.tiktok.com/live/creator-center");
        addPlatformLoginButton(content, "f", "BUKA FACEBOOK LIVE PRODUCER", "https://www.facebook.com/live/producer/");
        addPlatformLoginButton(content, "◎", "BUKA INSTAGRAM LIVE PRODUCER", "https://www.instagram.com/");

        TextView divider = text("SETELAH LOGIN", 12, BLUE, true);
        LinearLayout.LayoutParams dividerLp = matchWrap();
        dividerLp.topMargin = dp(14);
        content.addView(divider, dividerLp);
        TextView guide = text("Untuk TikTok, gunakan tombol HUBUNGKAN TIKTOK agar login resmi diproses oleh aplikasi. Login dashboard YouTube/Facebook/Instagram di browser tidak otomatis menghubungkan akun. Siaran RTMP manual tetap memerlukan Server URL dan Stream Key dari platform.", 11, 0xFFFFC477, false);
        LinearLayout.LayoutParams guideLp = matchWrap();
        guideLp.topMargin = dp(6);
        content.addView(guide, guideLp);

        addRtmpConfigButton(content, "ATUR RTMP YOUTUBE", "youtube");
        addRtmpConfigButton(content, "ATUR RTMP TIKTOK", "tiktok");
        addRtmpConfigButton(content, "ATUR RTMP FACEBOOK", "facebook");
        addRtmpConfigButton(content, "ATUR RTMP INSTAGRAM", "instagram");

        new AlertDialog.Builder(this)
            .setTitle("PENGATURAN PLATFORM")
            .setView(content)
            .setNegativeButton("TUTUP", (d, w) -> d.dismiss())
            .show();
    }

    private void addTikTokConnectButton(LinearLayout parent) {
        boolean connected = getSharedPreferences("studio_settings", MODE_PRIVATE)
            .getBoolean("tiktok_connected", false);
        Button button = actionButton(connected ? "✓   AKUN TIKTOK TERHUBUNG — HUBUNGKAN ULANG" : "♪   HUBUNGKAN TIKTOK (LOGIN RESMI)", true);
        button.setOnClickListener(v -> startTikTokLogin());
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = dp(9);
        parent.addView(button, lp);
        TextView statusText = text(connected ? "Status akun: terhubung melalui TikTok Login Kit" :
            "Status akun: belum terhubung. Login browser biasa tidak dihitung sebagai koneksi.",
            10, connected ? 0xFF65E6B2 : 0xFFFFC477, false);
        LinearLayout.LayoutParams statusLp = matchWrap();
        statusLp.topMargin = dp(4);
        parent.addView(statusText, statusLp);
    }

    private void startTikTokLogin() {
        if (!BuildConfig.TIKTOK_LOGIN_CONFIGURED) {
            new AlertDialog.Builder(this)
                .setTitle("INTEGRASI TIKTOK BELUM DIKONFIGURASI")
                .setMessage("Build ini memerlukan TIKTOK_CLIENT_KEY, TIKTOK_REDIRECT_URI, dan TIKTOK_BACKEND_URL. Redirect URI harus sama persis dengan yang terdaftar pada TikTok Developer Portal. Client Secret hanya boleh disimpan sebagai secret di backend.")
                .setPositiveButton("MENGERTI", null).show();
            return;
        }
        try {
            String verifier = PKCEUtils.INSTANCE.generateCodeVerifier();
            byte[] stateBytes = new byte[32];
            new SecureRandom().nextBytes(stateBytes);
            String stateValue = Base64.encodeToString(stateBytes,
                Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
            if (!writeSecure(TIKTOK_VERIFIER_KEY, verifier) ||
                    !writeSecure(TIKTOK_STATE_KEY, stateValue)) {
                setStatus("Tidak dapat menyiapkan keamanan login TikTok", false);
                return;
            }
            tiktokAuthApi = new AuthApi(this);
            AuthRequest request = new AuthRequest(
                BuildConfig.TIKTOK_CLIENT_KEY,
                "user.info.basic",
                BuildConfig.TIKTOK_REDIRECT_URI,
                verifier,
                false,
                stateValue,
                null
            );
            boolean launched = tiktokAuthApi.authorize(request, AuthApi.AuthMethod.TikTokApp);
            if (!launched) {
                setStatus("TikTok tidak dapat membuka proses login. Coba lagi.", false);
            } else {
                setStatus("Menunggu persetujuan login dari TikTok…", true);
            }
        } catch (Exception e) {
            setStatus("Gagal memulai login TikTok. Periksa konfigurasi aplikasi.", false);
        }
    }

    private void handleTikTokCallback(Intent intent) {
        if (intent == null || !BuildConfig.TIKTOK_LOGIN_CONFIGURED) return;
        try {
            if (tiktokAuthApi == null) tiktokAuthApi = new AuthApi(this);
            AuthResponse response = tiktokAuthApi.getAuthResponseFromIntent(
                intent, BuildConfig.TIKTOK_REDIRECT_URI);
            if (response == null) return;

            String expectedState = readSecure(TIKTOK_STATE_KEY);
            String verifier = readSecure(TIKTOK_VERIFIER_KEY);
            String returnedState = response.getState();
            if (expectedState.isEmpty() || returnedState == null ||
                    !expectedState.equals(returnedState) || verifier.isEmpty()) {
                setStatus("Callback TikTok ditolak: pemeriksaan keamanan tidak cocok", false);
                return;
            }
            getSharedPreferences("studio_rtmp_secure", MODE_PRIVATE).edit()
                .remove(TIKTOK_STATE_KEY).apply();

            String code = response.getAuthCode();
            if (code == null || code.isEmpty()) {
                String error = response.getAuthErrorDescription();
                setStatus(error == null || error.isEmpty()
                    ? "Login TikTok dibatalkan atau gagal" : "Login TikTok gagal: " + error, false);
                getSharedPreferences("studio_rtmp_secure", MODE_PRIVATE).edit()
                    .remove(TIKTOK_VERIFIER_KEY).apply();
                return;
            }
            setStatus("Login TikTok disetujui. Mengamankan koneksi akun…", true);
            exchangeTikTokCode(code, verifier);
            getSharedPreferences("studio_rtmp_secure", MODE_PRIVATE).edit()
                .remove(TIKTOK_VERIFIER_KEY).apply();
            intent.setData(null);
        } catch (Exception e) {
            setStatus("Tidak dapat membaca respons login TikTok", false);
        }
    }

    private void exchangeTikTokCode(String code, String verifier) {
        oauthExecutor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL endpoint = new URL(BuildConfig.TIKTOK_BACKEND_URL +
                    "/api/v1/oauth/tiktok/exchange");
                connection = (HttpURLConnection) endpoint.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                JSONObject payload = new JSONObject();
                payload.put("code", code);
                payload.put("code_verifier", verifier);
                payload.put("redirect_uri", BuildConfig.TIKTOK_REDIRECT_URI);
                byte[] body = payload.toString().getBytes("UTF-8");
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body);
                }
                int responseCode = connection.getResponseCode();
                java.io.InputStream stream = responseCode >= 200 && responseCode < 300
                    ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder responseBody = new StringBuilder();
                if (stream != null) {
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"))) {
                        String line;
                        while ((line = reader.readLine()) != null) responseBody.append(line);
                    }
                }
                JSONObject result = new JSONObject(responseBody.toString());
                String openId = result.optString("open_id", "");
                boolean connected = responseCode >= 200 && responseCode < 300 &&
                    result.optBoolean("connected", false) && !openId.isEmpty();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (connected) {
                        getSharedPreferences("studio_settings", MODE_PRIVATE).edit()
                            .putBoolean("tiktok_connected", true)
                            .putString("tiktok_open_id", openId)
                            .putString("tiktok_scopes", result.optString("scope", ""))
                            .apply();
                        setStatus("Akun TikTok berhasil terhubung dan token diamankan di server", true);
                        new AlertDialog.Builder(this)
                            .setTitle("TIKTOK TERHUBUNG")
                            .setMessage("Login resmi berhasil. Token tidak disimpan di perangkat.")
                            .setPositiveButton("OK", null).show();
                    } else {
                        setStatus("Login disetujui, tetapi backend belum mengonfirmasi penyimpanan token", false);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed())
                        setStatus("Login berhasil, tetapi server integrasi belum dapat dihubungi", false);
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleTikTokCallback(intent);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (data != null) handleTikTokCallback(data);
    }

    private void addPlatformLoginButton(LinearLayout parent, String symbol, String label, String url) {
        Button button = actionButton(symbol + "   " + label + "  ↗", true);
        button.setOnClickListener(v -> {
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                startActivity(intent);
            } catch (Exception e) {
                setStatus("Tidak dapat membuka halaman login", false);
            }
        });
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = dp(9);
        parent.addView(button, lp);
    }

    private void addRtmpConfigButton(LinearLayout parent, String label, String platform) {
        Button button = smallButton("⚙  " + label);
        button.setOnClickListener(v -> openRtmpConfigDialog(platform));
        LinearLayout.LayoutParams lp = matchWrap();
        lp.topMargin = dp(7);
        parent.addView(button, lp);
    }

    private void openRtmpConfigDialog(String platform) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(8), dp(4), dp(8), dp(4));
        TextView info = text("instagram".equals(platform) ? "Buka instagram.com melalui browser desktop → Buat → Live video. Salin Server URL dan Stream Key yang ditampilkan Live Producer. Akses bergantung pada kelayakan akun; Stream Key dapat berubah atau kedaluwarsa. Jangan bagikan Stream Key." : "Masukkan alamat RTMP dan Stream Key dari menu Live platform. Jangan bagikan Stream Key kepada siapa pun.", 11, 0xFF9BB8D7, false);
        form.addView(info, matchWrap());
        EditText server = new EditText(this);
        server.setSingleLine(true);
        server.setHint("RTMP Server URL (rtmp:// atau rtmps://)");
        server.setTextColor(WHITE);
        server.setHintTextColor(0xFF8CA5C4);
        server.setText(readSecure(platform + "_server"));
        form.addView(server, matchWrap());
        EditText key = new EditText(this);
        key.setSingleLine(true);
        key.setHint("Stream Key");
        key.setTextColor(WHITE);
        key.setHintTextColor(0xFF8CA5C4);
        key.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        key.setText(readSecure(platform + "_key"));
        form.addView(key, matchWrap());
        new AlertDialog.Builder(this)
            .setTitle("RTMP " + platform.toUpperCase())
            .setView(form)
            .setPositiveButton("SIMPAN", (d, w) -> {
                String url = server.getText().toString().trim();
                String streamKey = key.getText().toString().trim();
                if (!isValidRtmpUrl(url) || streamKey.isEmpty()) {
                    new AlertDialog.Builder(this)
                        .setMessage("Masukkan URL RTMP/RTMPS yang valid (termasuk nama host) dan Stream Key yang tidak kosong.")
                        .setPositiveButton("OK", null).show();
                    return;
                }
                if (writeSecure(platform + "_server", url) && writeSecure(platform + "_key", streamKey)) {
                    setStatus("Konfigurasi RTMP " + platform.toUpperCase() + " tersimpan aman", true);
                    new AlertDialog.Builder(this)
                        .setMessage("Konfigurasi RTMP tersimpan terenkripsi di perangkat. Anda dapat memulai siaran manual dari layar utama setelah memilih tujuan yang sudah dikonfigurasi.")
                        .setPositiveButton("MENGERTI", null).show();
                } else {
                    setStatus("Gagal menyimpan konfigurasi RTMP", false);
                }
            })
            .setNegativeButton("BATAL", null)
            .show();
    }

    private boolean isValidRtmpUrl(String value) {
        return RtmpEndpoint.isValidServerUrl(value);
    }

    private SecretKey getOrCreateStorageKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        String alias = "MultiLiveStudioRtmpKey";
        if (ks.containsAlias(alias)) {
            return ((KeyStore.SecretKeyEntry) ks.getEntry(alias, null)).getSecretKey();
        }
        KeyGenerator generator = KeyGenerator.getInstance("AES", "AndroidKeyStore");
        android.security.keystore.KeyGenParameterSpec spec =
            new android.security.keystore.KeyGenParameterSpec.Builder(alias,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT |
                android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build();
        generator.init(spec);
        return generator.generateKey();
    }

    private boolean writeSecure(String name, String value) {
        try {
            byte[] iv = new byte[12];
            new java.security.SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateStorageKey(), new GCMParameterSpec(128, iv));
            byte[] encrypted = cipher.doFinal(value.getBytes("UTF-8"));
            String stored = Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
                Base64.encodeToString(encrypted, Base64.NO_WRAP);
            getSharedPreferences("studio_rtmp_secure", MODE_PRIVATE).edit().putString(name, stored).apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String readSecure(String name) {
        try {
            String stored = getSharedPreferences("studio_rtmp_secure", MODE_PRIVATE).getString(name, "");
            if (stored.isEmpty()) return "";
            String[] parts = stored.split(":", 2);
            if (parts.length != 2) return "";
            byte[] iv = Base64.decode(parts[0], Base64.NO_WRAP);
            byte[] encrypted = Base64.decode(parts[1], Base64.NO_WRAP);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateStorageKey(), new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(encrypted), "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    private void prepareLive() {
        StringBuilder chosen = new StringBuilder();
        if (youtubeSelected) chosen.append("YouTube, ");
        if (tiktokSelected) chosen.append("TikTok, ");
        if (facebookSelected) chosen.append("Facebook, ");
        if (instagramSelected) chosen.append("Instagram, ");
        if (chosen.length() == 0) {
            setStatus("Pilih platform melalui Pengaturan ⚙", false);
            return;
        }
        chosen.setLength(chosen.length() - 2);
        setStatus("Platform dipilih: " + chosen, true);
        new AlertDialog.Builder(this)
            .setTitle("PERSIAPAN LIVE")
            .setMessage("Platform yang dipilih: " + chosen + "\n\nPengaturan platform tersimpan. Siaran langsung belum dimulai.")
            .setPositiveButton("MENGERTI", (d, w) -> d.dismiss())
            .show();
    }

    private CheckBox platformCheck(String symbol, String name, String detail) {
        CheckBox c = new CheckBox(this);
        c.setText(symbol + "   " + name + "     •     " + detail);
        c.setTextColor(WHITE);
        c.setTextSize(15);
        c.setTypeface(null, Typeface.BOLD);
        c.setButtonTintList(new ColorStateList(
            new int[][] { new int[] { android.R.attr.state_checked }, new int[] {} },
            new int[] { BLUE, 0xFF7186A5 }));
        c.setPadding(dp(6), dp(8), dp(6), dp(8));
        return c;
    }

    private void section(LinearLayout root, String number, String title, String subtitle) {
        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        TextView badge = text(number, 12, BLUE, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(round(0xFF102F50, 9, 0xFF17618B, 1));
        line.addView(badge, new LinearLayout.LayoutParams(dp(38), dp(32)));
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView t = text(title, 16, WHITE, true);
        TextView s = text(subtitle, 10, 0xFF91A9C8, false);
        labels.addView(t); labels.addView(s);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(0, -2, 1);
        ll.leftMargin = dp(10);
        line.addView(labels, ll);
        LinearLayout.LayoutParams lp = matchWrap(); lp.topMargin = dp(20);
        root.addView(line, lp);
    }

    private LinearLayout panel() {
        LinearLayout p = new LinearLayout(this);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setBackground(round(PANEL, 16, 0xFF1C4269, 1));
        return p;
    }

    private Button actionButton(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(WHITE);
        b.setBackground(round(primary ? 0xFF007FC4 : 0xFF173657, 14, primary ? 0xFF38C7FF : 0xFF315477, 1));
        b.setPadding(dp(12), dp(7), dp(12), dp(7));
        return b;
    }

    private Button smallButton(String label) {
        Button b = actionButton(label, false);
        b.setTextSize(11);
        b.setPadding(dp(2), dp(5), dp(2), dp(5));
        return b;
    }

    private void browseMedia(int type) {
        if (Build.VERSION.SDK_INT >= 34 && (type == MEDIA_VIDEO || type == MEDIA_IMAGE)) {
            String mediaPermission = type == MEDIA_VIDEO ? "android.permission.READ_MEDIA_VIDEO" : "android.permission.READ_MEDIA_IMAGES";
            String selectedPermission = "android.permission.READ_MEDIA_VISUAL_USER_SELECTED";
            boolean hasFull = checkSelfPermission(mediaPermission) == PackageManager.PERMISSION_GRANTED;
            boolean hasSelected = checkSelfPermission(selectedPermission) == PackageManager.PERMISSION_GRANTED;
            if (!hasFull && !hasSelected) {
                pendingMediaType = type;
                requestPermissions(new String[]{mediaPermission, selectedPermission}, REQ_MEDIA);
                return;
            }
        } else if (Build.VERSION.SDK_INT >= 33) {
            String permission = type == MEDIA_AUDIO ? "android.permission.READ_MEDIA_AUDIO" :
                type == MEDIA_VIDEO ? "android.permission.READ_MEDIA_VIDEO" : "android.permission.READ_MEDIA_IMAGES";
            if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                pendingMediaType = type; requestPermissions(new String[]{permission}, REQ_MEDIA); return;
            }
        } else if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") != PackageManager.PERMISSION_GRANTED) {
            pendingMediaType = type; requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE"}, REQ_MEDIA); return;
        }
        showMediaLibrary(type);
    }

    private void refreshQuickVideoLibrary() {
        if (quickVideoItems == null || isFinishing()) return;
        quickVideoItems.removeAllViews();
        boolean allowed;
        if (Build.VERSION.SDK_INT >= 34) {
            allowed = checkSelfPermission("android.permission.READ_MEDIA_VIDEO") == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission("android.permission.READ_MEDIA_VISUAL_USER_SELECTED") == PackageManager.PERMISSION_GRANTED;
        } else if (Build.VERSION.SDK_INT >= 33) {
            allowed = checkSelfPermission("android.permission.READ_MEDIA_VIDEO") == PackageManager.PERMISSION_GRANTED;
        } else {
            allowed = Build.VERSION.SDK_INT < 23
                || checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") == PackageManager.PERMISSION_GRANTED;
        }
        if (!allowed) {
            quickVideoHint.setText("Tekan MUAT ULANG untuk memberi izin dan menampilkan koleksi video.");
            return;
        }

        thumbnailExecutor.execute(() -> {
            ArrayList<MediaItem> videos = new ArrayList<>();
            Cursor cursor = null;
            try {
                Uri collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
                cursor = getContentResolver().query(collection,
                    new String[]{MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME},
                    null, null, MediaStore.MediaColumns.DATE_ADDED + " DESC");
                if (cursor != null) {
                    while (cursor.moveToNext() && videos.size() < 30) {
                        long id = cursor.getLong(0);
                        String name = cursor.getString(1);
                        videos.add(new MediaItem(Uri.withAppendedPath(collection, String.valueOf(id)),
                            name == null ? "Video" : name, id));
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (cursor != null) cursor.close();
            }
            thumbnailHandler.post(() -> {
                if (isFinishing() || isDestroyed() || quickVideoItems == null) return;
                quickVideoItems.removeAllViews();
                quickVideoHint.setText(videos.isEmpty()
                    ? "Belum ada video di penyimpanan perangkat."
                    : "Geser ke samping • Ketuk video untuk langsung mengganti pemutaran");
                for (MediaItem item : videos) addQuickVideoCard(item);
            });
        });
    }

    private void addQuickVideoCard(MediaItem item) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(4), dp(4), dp(4), dp(4));
        card.setBackground(round(0xFF10243D, 9, 0xFF244D70, 1));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(dp(112), -2);
        cardLp.rightMargin = dp(7);

        FrameLayout frame = new FrameLayout(this);
        frame.setBackground(round(0xFF071426, 7, 0xFF315477, 1));
        ImageView thumb = new ImageView(this);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frame.addView(thumb, new FrameLayout.LayoutParams(-1, dp(70)));
        TextView play = text("▶", 20, WHITE, true);
        play.setGravity(Gravity.CENTER);
        frame.addView(play, new FrameLayout.LayoutParams(-1, dp(70)));
        card.addView(frame, new LinearLayout.LayoutParams(-1, dp(70)));

        TextView name = text(item.name, 9, WHITE, false);
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nameLp = matchWrap();
        nameLp.topMargin = dp(4);
        card.addView(name, nameLp);
        card.setOnClickListener(v -> openMedia(MEDIA_VIDEO, item.uri));
        quickVideoItems.addView(card, cardLp);

        thumbnailExecutor.execute(() -> {
            Bitmap bitmap = null;
            try {
                if (Build.VERSION.SDK_INT >= 29) {
                    bitmap = getContentResolver().loadThumbnail(item.uri, new Size(dp(220), dp(140)), null);
                } else {
                    bitmap = MediaStore.Video.Thumbnails.getThumbnail(
                        getContentResolver(), item.id, MediaStore.Video.Thumbnails.MINI_KIND, null);
                }
            } catch (Exception ignored) { }
            Bitmap result = bitmap;
            thumbnailHandler.post(() -> {
                if (!isFinishing() && !isDestroyed() && result != null && thumb.getParent() != null) {
                    thumb.setImageBitmap(result);
                    play.setBackgroundColor(0x33000000);
                }
            });
        });
    }

    private static class MediaItem {
        final Uri uri;
        final String name;
        final long id;
        MediaItem(Uri uri, String name, long id) {
            this.uri = uri;
            this.name = name;
            this.id = id;
        }
    }

    private void showMediaLibrary(int type) {
        Uri collection = type == MEDIA_VIDEO ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI :
            type == MEDIA_AUDIO ? MediaStore.Audio.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        String[] columns = {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME};
        Cursor cursor = null;
        ArrayList<MediaItem> items = new ArrayList<>();
        try {
            cursor = getContentResolver().query(collection, columns, null, null,
                MediaStore.MediaColumns.DATE_ADDED + " DESC");
            if (cursor != null) while (cursor.moveToNext()) {
                long id = cursor.getLong(0);
                String name = cursor.getString(1);
                Uri uri = Uri.withAppendedPath(collection, String.valueOf(id));
                items.add(new MediaItem(uri, name == null ? "File media" : name, id));
            }
        } catch (Exception e) {
            setStatus("Tidak dapat membaca penyimpanan perangkat", false);
        } finally {
            if (cursor != null) cursor.close();
        }
        if (items.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("PENYIMPANAN PERANGKAT")
                .setMessage("Belum ada file yang ditemukan atau izin penyimpanan belum diberikan.")
                .setPositiveButton("OK", null).show();
            return;
        }

        String title = type == MEDIA_VIDEO ? "PILIH VIDEO" :
            type == MEDIA_AUDIO ? "PILIH MUSIK" : "PILIH GAMBAR";
        if (type == MEDIA_AUDIO) {
            String[] names = new String[items.size()];
            for (int i = 0; i < items.size(); i++) names[i] = "♫   " + items.get(i).name;
            new AlertDialog.Builder(this).setTitle(title)
                .setItems(names, (dialog, which) -> openMedia(type, items.get(which).uri))
                .setNegativeButton("TUTUP", null).show();
            return;
        }

        GridView grid = new GridView(this);
        grid.setNumColumns(3);
        grid.setHorizontalSpacing(dp(7));
        grid.setVerticalSpacing(dp(9));
        grid.setPadding(dp(10), dp(10), dp(10), dp(10));
        grid.setClipToPadding(false);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setSelector(android.R.color.transparent);
        grid.setAdapter(new MediaThumbnailAdapter(items, type));
        grid.setOnItemClickListener((parent, view, position, id) ->
            openMedia(type, items.get(position).uri));

        TextView hint = text("Ketuk thumbnail untuk membuka " +
            (type == MEDIA_VIDEO ? "video" : "gambar") + ".", 11, 0xFF9BB8D7, false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.addView(hint, matchWrap());
        content.addView(grid, new LinearLayout.LayoutParams(-1, dp(430)));

        new AlertDialog.Builder(this).setTitle(title + "  •  " + items.size() + " FILE")
            .setView(content)
            .setNegativeButton("TUTUP", null)
            .show();
    }

    private class MediaThumbnailAdapter extends android.widget.BaseAdapter {
        private final ArrayList<MediaItem> items;
        private final int mediaType;

        MediaThumbnailAdapter(ArrayList<MediaItem> items, int mediaType) {
            this.items = items;
            this.mediaType = mediaType;
        }

        @Override public int getCount() { return items.size(); }
        @Override public Object getItem(int position) { return items.get(position); }
        @Override public long getItemId(int position) { return items.get(position).id; }

        @Override public View getView(int position, View convertView, android.view.ViewGroup parent) {
            LinearLayout cell;
            ImageView thumbnail;
            TextView placeholder;
            TextView filename;
            if (convertView == null) {
                cell = new LinearLayout(MainActivity.this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setPadding(dp(3), dp(3), dp(3), dp(5));
                cell.setBackground(round(0xFF10243D, 10, 0xFF244D70, 1));

                FrameLayout imageFrame = new FrameLayout(MainActivity.this);
                imageFrame.setBackground(round(0xFF071426, 8, 0xFF315477, 1));
                thumbnail = new ImageView(MainActivity.this);
                thumbnail.setScaleType(ImageView.ScaleType.CENTER_CROP);
                imageFrame.addView(thumbnail, new FrameLayout.LayoutParams(-1, -1));
                placeholder = text(mediaType == MEDIA_VIDEO ? "▶" : "▧", 28, 0xFF9CC8E8, true);
                placeholder.setGravity(Gravity.CENTER);
                imageFrame.addView(placeholder, new FrameLayout.LayoutParams(-1, -1));
                cell.addView(imageFrame, new LinearLayout.LayoutParams(-1, dp(94)));
                filename = text("", 10, WHITE, false);
                filename.setMaxLines(2);
                filename.setEllipsize(android.text.TextUtils.TruncateAt.END);
                filename.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams nameLp = matchWrap();
                nameLp.topMargin = dp(4);
                cell.addView(filename, nameLp);
                cell.setTag(new Object[]{thumbnail, placeholder, filename});
            } else {
                cell = (LinearLayout) convertView;
                Object[] views = (Object[]) cell.getTag();
                thumbnail = (ImageView) views[0];
                placeholder = (TextView) views[1];
                filename = (TextView) views[2];
            }

            MediaItem item = items.get(position);
            thumbnail.setImageDrawable(null);
            thumbnail.setTag(item.uri.toString());
            placeholder.setVisibility(View.VISIBLE);
            filename.setText(item.name);

            thumbnailExecutor.execute(() -> {
                Bitmap bitmap = null;
                try {
                    if (Build.VERSION.SDK_INT >= 29) {
                        bitmap = getContentResolver().loadThumbnail(item.uri, new Size(dp(240), dp(180)), null);
                    } else if (mediaType == MEDIA_VIDEO) {
                        bitmap = MediaStore.Video.Thumbnails.getThumbnail(
                            getContentResolver(), item.id, MediaStore.Video.Thumbnails.MINI_KIND, null);
                    } else {
                        bitmap = MediaStore.Images.Thumbnails.getThumbnail(
                            getContentResolver(), item.id, MediaStore.Images.Thumbnails.MINI_KIND, null);
                    }
                } catch (Exception ignored) { }
                final Bitmap result = bitmap;
                thumbnailHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (result != null && item.uri.toString().equals(thumbnail.getTag())) {
                        thumbnail.setImageBitmap(result);
                        placeholder.setVisibility(View.GONE);
                    }
                });
            });
            return cell;
        }
    }

    private void openMedia(int type, Uri uri) {
        cameraPreview.setVisibility(View.GONE);
        if (cameraProvider != null) cameraProvider.unbindAll();
        if (type == MEDIA_VIDEO) {
            videoUri = uri; videoPlayer = null;
            imagePreview.setVisibility(View.GONE); video.setVisibility(View.VISIBLE);
            previewPlaceholder.setVisibility(View.GONE);
            video.setOnPreparedListener(mp -> {
                videoPlayer = mp;
                mp.setLooping(true);
                applyVideoVolume();
                video.start();
            });
            video.setVideoURI(uri);
            setStatus("Video dipilih dari library perangkat", true);
        } else if (type == MEDIA_IMAGE) {
            video.pause(); videoPlayer = null; video.setVisibility(View.GONE); imagePreview.setVisibility(View.VISIBLE);
            imagePreview.setImageURI(uri); previewPlaceholder.setVisibility(View.GONE);
            setStatus("Gambar dibuka dari penyimpanan perangkat", true);
        } else {
            musicUri = uri;
            playMusic();
        }
    }

    private void showVideo() {
        cameraPreview.setVisibility(View.GONE); imagePreview.setVisibility(View.GONE);
        video.setVisibility(View.VISIBLE); previewPlaceholder.setVisibility(View.GONE);
    }

    private void startCameraMode() {
        if (checkSelfPermission("android.permission.CAMERA") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.CAMERA"}, REQ_CAMERA); return;
        }
        video.pause(); videoPlayer = null; video.setVisibility(View.GONE); imagePreview.setVisibility(View.GONE);
        cameraPreview.setVisibility(View.VISIBLE); previewPlaceholder.setVisibility(View.GONE);
        bindCamera();
    }

    private void bindCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                cameraProvider = future.get();
                Preview previewUseCase = new Preview.Builder().build();
                previewUseCase.setSurfaceProvider(cameraPreview.getSurfaceProvider());
                CameraSelector selector = new CameraSelector.Builder()
                    .requireLensFacing(frontCamera ? CameraSelector.LENS_FACING_FRONT : CameraSelector.LENS_FACING_BACK).build();
                cameraProvider.unbindAll(); cameraProvider.bindToLifecycle(this, selector, previewUseCase);
                setStatus("Kamera perangkat aktif — pratinjau lokal", true);
            } catch (Exception e) { setStatus("Kamera tidak dapat diaktifkan", false); }
        }, ContextCompat.getMainExecutor(this));
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_MEDIA) {
            int type = pendingMediaType;
            pendingMediaType = 0;
            boolean allowed = false;
            if (type == MEDIA_AUDIO) allowed = Build.VERSION.SDK_INT >= 33
                ? checkSelfPermission("android.permission.READ_MEDIA_AUDIO") == PackageManager.PERMISSION_GRANTED
                : checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") == PackageManager.PERMISSION_GRANTED;
            else if (Build.VERSION.SDK_INT >= 34) {
                String mediaPermission = type == MEDIA_VIDEO ? "android.permission.READ_MEDIA_VIDEO" : "android.permission.READ_MEDIA_IMAGES";
                allowed = checkSelfPermission(mediaPermission) == PackageManager.PERMISSION_GRANTED ||
                    checkSelfPermission("android.permission.READ_MEDIA_VISUAL_USER_SELECTED") == PackageManager.PERMISSION_GRANTED;
            } else if (Build.VERSION.SDK_INT >= 33) {
                String mediaPermission = type == MEDIA_VIDEO ? "android.permission.READ_MEDIA_VIDEO" : "android.permission.READ_MEDIA_IMAGES";
                allowed = checkSelfPermission(mediaPermission) == PackageManager.PERMISSION_GRANTED;
            } else allowed = checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") == PackageManager.PERMISSION_GRANTED;
            if (allowed) { showMediaLibrary(type); if (type == MEDIA_VIDEO) refreshQuickVideoLibrary(); } else setStatus("Izin media tidak diberikan", false);
        } else if (requestCode == REQ_CAMERA && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            startCameraMode();
        } else if (requestCode == REQ_CAMERA) setStatus("Izin kamera tidak diberikan", false);
        else if (requestCode == REQ_NOTIFICATIONS) {
            boolean granted = Build.VERSION.SDK_INT < 33 ||
                checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
            if (!granted) setStatus("Izin notifikasi ditolak — musik tetap dapat diputar, tetapi kontrol notifikasi mungkin tidak terlihat", false);
            if (pendingMusicStart) {
                pendingMusicStart = false;
                startMusicPlayback();
            }
        }
    }

    private void saveAudioPreferences() {
        getSharedPreferences("studio_settings", MODE_PRIVATE).edit()
            .putInt("video_volume", videoVolume).putInt("music_volume", musicVolume)
            .putBoolean("video_muted", videoMuted).putBoolean("music_muted", musicMuted).apply();
    }

    private void applyVideoVolume() {
        if (videoPlayer != null) {
            float value = videoMuted ? 0f : videoVolume / 100f;
            try { videoPlayer.setVolume(value, value); } catch (IllegalStateException ignored) { }
        }
    }

    private void updateVideoVolumeUi() {
        if (videoVolumeValue != null) videoVolumeValue.setText(videoMuted ? "MUTE" : videoVolume + "%");
        if (videoMuteButton != null) videoMuteButton.setText(videoMuted ? "UNMUTE" : "MUTE");
        if (videoVolumeBar != null) {
            videoVolumeBar.setEnabled(!videoMuted);
            if (videoVolumeBar.getProgress() != videoVolume) videoVolumeBar.setProgress(videoVolume);
        }
    }

    private void applyMusicVolume() {
        Intent command = new Intent(this, PlaybackService.class).setAction(PlaybackService.ACTION_SET_VOLUME);
        command.putExtra(PlaybackService.EXTRA_VOLUME, musicMuted ? 0f : musicVolume / 100f);
        startService(command);
    }

    private void updateMusicVolumeUi() {
        if (musicVolumeValue != null) musicVolumeValue.setText(musicMuted ? "MUTE" : musicVolume + "%");
        if (musicMuteButton != null) musicMuteButton.setText(musicMuted ? "UNMUTE" : "MUTE");
        if (musicVolumeBar != null) {
            musicVolumeBar.setEnabled(!musicMuted);
            if (musicVolumeBar.getProgress() != musicVolume) musicVolumeBar.setProgress(musicVolume);
        }
    }

    private void playMusic() {
        if (musicUri == null) { setStatus("Pilih musik terlebih dahulu", false); return; }
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            pendingMusicStart = true;
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTIFICATIONS);
            return;
        }
        startMusicPlayback();
    }

    private void startMusicPlayback() {
        if (musicUri == null) return;
        Intent playback = new Intent(this, PlaybackService.class);
        playback.setAction(PlaybackService.ACTION_PLAY);
        playback.putExtra(PlaybackService.EXTRA_URI, musicUri.toString());
        playback.putExtra(PlaybackService.EXTRA_VOLUME, musicMuted ? 0f : musicVolume / 100f);
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(playback); else startService(playback);
        setStatus("Musik berjalan di latar belakang", true);
    }

    private void pauseMusic() {
        Intent playback = new Intent(this, PlaybackService.class).setAction(PlaybackService.ACTION_PAUSE);
        startService(playback);
    }

    private void stopMusic() {
        Intent playback = new Intent(this, PlaybackService.class).setAction(PlaybackService.ACTION_STOP);
        startService(playback);
        musicUri = null;
    }

    private void setStatus(String message, boolean good) {
        status.setText("●  " + message);
        status.setTextColor(good ? 0xFF65E6B2 : 0xFFFFB36B);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }

    private GradientDrawable round(int color, int radius, int stroke, int strokeWidth) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        d.setStroke(dp(strokeWidth), stroke);
        return d;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private LinearLayout.LayoutParams weightParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(48), 1);
        p.setMargins(dp(2), 0, dp(2), 0);
        return p;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override protected void onDestroy() {
        if (cameraProvider != null) cameraProvider.unbindAll();
        thumbnailExecutor.shutdownNow();
        oauthExecutor.shutdownNow();
        super.onDestroy();
    }
}
