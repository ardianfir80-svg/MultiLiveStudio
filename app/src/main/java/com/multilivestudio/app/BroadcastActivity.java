package com.multilivestudio.app;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.ComponentActivity;
import androidx.core.content.ContextCompat;

public class BroadcastActivity extends ComponentActivity {
    public static final String EXTRA_ENDPOINT = "tiktok_endpoint";
    public static final String EXTRA_VIDEO_URI = "video_uri";
    public static final String EXTRA_MUSIC_URI = "music_uri";
    public static final String EXTRA_VIDEO_VOLUME = "video_volume";
    public static final String EXTRA_MUSIC_VOLUME = "music_volume";
    private static final int REQUEST_NOTIFICATIONS = 902;
    private String endpoint;
    private String videoUri;
    private String musicUri;
    private TextView status;
    private boolean streamingStarted = false;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        endpoint = getIntent().getStringExtra(EXTRA_ENDPOINT);
        videoUri = getIntent().getStringExtra(EXTRA_VIDEO_URI);
        musicUri = getIntent().getStringExtra(EXTRA_MUSIC_URI);
        if (endpoint == null || videoUri == null || musicUri == null || !RtmpEndpoint.isValidEndpoint(endpoint)) {
            Toast.makeText(this, "Data siaran tidak lengkap. Pilih video, musik, dan atur TikTok RTMP.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        buildUi();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 28, 24, 28);
        root.setBackgroundColor(0xFF050D1D);
        TextView title = new TextView(this);
        title.setText("TIKTOK VIDEO + MUSIC LIVE");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(20);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);
        TextView info = new TextView(this);
        info.setText("Kamera dan mikrofon tidak digunakan.\nVideo dan musik diputar berulang dan dikirim ke TikTok LIVE.");
        info.setTextColor(0xFFB8CBE0);
        info.setTextSize(13);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(-1, -2);
        infoLp.topMargin = 16;
        root.addView(info, infoLp);
        status = new TextView(this);
        status.setText("Siap memulai siaran TikTok.");
        status.setTextColor(0xFFFFC477);
        status.setTextSize(14);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(-1, -2);
        statusLp.topMargin = 18;
        root.addView(status, statusLp);
        addVolumeControl(root, "VOLUME SUARA VIDEO", EXTRA_VIDEO_VOLUME, 100);
        addVolumeControl(root, "VOLUME MUSIK LATAR", EXTRA_MUSIC_VOLUME, 80);
        addEqualizerControls(root);
        Button start = new Button(this);
        start.setText("MULAI TIKTOK LIVE");
        start.setOnClickListener(v -> confirmStart());
        LinearLayout.LayoutParams actionLp = new LinearLayout.LayoutParams(-1, -2);
        actionLp.topMargin = 22;
        root.addView(start, actionLp);
        Button stop = new Button(this);
        stop.setText("HENTIKAN LIVE");
        stop.setOnClickListener(v -> {
            startService(new Intent(this, RtmpBroadcastService.class).setAction(RtmpBroadcastService.ACTION_STOP));
            streamingStarted = false;
            status.setText("Perintah berhenti dikirim.");
        });
        root.addView(stop, new LinearLayout.LayoutParams(-1, -2));
        TextView note = new TextView(this);
        note.setText("Audio LIVE menggabungkan suara asli video dan musik latar. Volume keduanya dapat diatur terpisah saat LIVE. Aplikasi mencoba menyesuaikan sample rate dan audio mono/stereo secara otomatis; beberapa codec atau file yang rusak mungkin tetap tidak didukung.");
        note.setTextColor(0xFFFFC477);
        note.setTextSize(11);
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(-1, -2);
        noteLp.topMargin = 16;
        root.addView(note, noteLp);
        setContentView(root);
    }

    private SeekBar videoVolumeSeek;
    private SeekBar musicVolumeSeek;
    private final int[] eqGains = new int[]{0, 0, 0, 0, 0};

    private void addVolumeControl(LinearLayout root, String title, String extra, int fallback) {
        TextView label = new TextView(this);
        label.setText(title + "  " + getIntent().getIntExtra(extra, fallback) + "%");
        label.setTextColor(0xFFFFFFFF);
        label.setTextSize(13);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(-1, -2);
        labelLp.topMargin = 14;
        root.addView(label, labelLp);
        SeekBar seek = new SeekBar(this);
        seek.setMax(100);
        seek.setProgress(getIntent().getIntExtra(extra, fallback));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                label.setText(title + "  " + value + "%");
                if (fromUser) updateLiveMix();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        root.addView(seek, new LinearLayout.LayoutParams(-1, -2));
        if (EXTRA_VIDEO_VOLUME.equals(extra)) videoVolumeSeek = seek;
        else musicVolumeSeek = seek;
    }

    private void addEqualizerControls(LinearLayout root) {
        TextView heading = new TextView(this);
        heading.setText("EQUALIZER 5-BAND");
        heading.setTextColor(0xFFFFFFFF);
        heading.setTextSize(14);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams headingLp = new LinearLayout.LayoutParams(-1, -2);
        headingLp.topMargin = 18;
        root.addView(heading, headingLp);
        String[] names = new String[]{"Bass 60 Hz", "Low 250 Hz", "Mid 1 kHz", "High 4 kHz", "Treble 10 kHz"};
        for (int i = 0; i < names.length; i++) {
            final int band = i;
            TextView label = new TextView(this);
            label.setText(names[i] + "  0 dB");
            label.setTextColor(0xFFB8CBE0);
            label.setTextSize(12);
            LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(-1, -2);
            labelLp.topMargin = 5;
            root.addView(label, labelLp);
            SeekBar seek = new SeekBar(this);
            seek.setMax(24);
            seek.setProgress(12);
            seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                    eqGains[band] = value - 12;
                    label.setText(names[band] + "  " + (eqGains[band] > 0 ? "+" : "") + eqGains[band] + " dB");
                    if (fromUser) updateLiveEq();
                }
                @Override public void onStartTrackingTouch(SeekBar bar) {}
                @Override public void onStopTrackingTouch(SeekBar bar) {}
            });
            root.addView(seek, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private void updateLiveEq() {
        if (!streamingStarted) return;
        Intent update = new Intent(this, RtmpBroadcastService.class).setAction(RtmpBroadcastService.ACTION_UPDATE_EQ);
        update.putExtra(RtmpBroadcastService.EXTRA_EQ_GAINS, eqGains);
        startService(update);
    }

    private void updateLiveMix() {
        if (!streamingStarted) return;
        Intent update = new Intent(this, RtmpBroadcastService.class).setAction(RtmpBroadcastService.ACTION_UPDATE_MIX);
        update.putExtra(RtmpBroadcastService.EXTRA_VIDEO_VOLUME, videoVolumeSeek == null ? 100 : videoVolumeSeek.getProgress());
        update.putExtra(RtmpBroadcastService.EXTRA_MUSIC_VOLUME, musicVolumeSeek == null ? 80 : musicVolumeSeek.getProgress());
        startService(update);
    }

    private void confirmStart() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
            return;
        }
        new AlertDialog.Builder(this).setTitle("MULAI TIKTOK LIVE?")
            .setMessage("Video dan musik yang dipilih akan dikirim ke server TikTok. Pastikan akun memiliki akses LIVE RTMP dan Stream Key masih berlaku.")
            .setNegativeButton("BATAL", null)
            .setPositiveButton("MULAI", (d, w) -> startStreamService()).show();
    }

    private void startStreamService() {
        Intent intent = new Intent(this, RtmpBroadcastService.class).setAction(RtmpBroadcastService.ACTION_START);
        intent.putExtra(RtmpBroadcastService.EXTRA_ENDPOINT, endpoint);
        intent.putExtra(RtmpBroadcastService.EXTRA_VIDEO_URI, videoUri);
        intent.putExtra(RtmpBroadcastService.EXTRA_MUSIC_URI, musicUri);
        intent.putExtra(RtmpBroadcastService.EXTRA_VIDEO_VOLUME, videoVolumeSeek == null ? 100 : videoVolumeSeek.getProgress());
        intent.putExtra(RtmpBroadcastService.EXTRA_MUSIC_VOLUME, musicVolumeSeek == null ? 80 : musicVolumeSeek.getProgress());
        intent.putExtra(RtmpBroadcastService.EXTRA_EQ_GAINS, eqGains);
        if (Build.VERSION.SDK_INT >= 26) ContextCompat.startForegroundService(this, intent);
        else startService(intent);
        streamingStarted = true;
        status.setText("Memulai encoder video dan musik. Pantau notifikasi untuk status koneksi.");
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATIONS) {
            boolean granted = Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            if (granted) confirmStart();
            else status.setText("Izin notifikasi ditolak. Aktifkan notifikasi untuk kontrol siaran.");
        }
    }
}
