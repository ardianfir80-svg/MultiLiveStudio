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
            status.setText("Perintah berhenti dikirim.");
        });
        root.addView(stop, new LinearLayout.LayoutParams(-1, -2));
        TextView note = new TextView(this);
        note.setText("Audio LIVE menggabungkan suara asli video dan musik latar. Volume keduanya mengikuti pengaturan terpisah pada layar studio. Untuk versi ini, format audio pada video dan musik harus sama agar pencampuran stabil.");
        note.setTextColor(0xFFFFC477);
        note.setTextSize(11);
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(-1, -2);
        noteLp.topMargin = 16;
        root.addView(note, noteLp);
        setContentView(root);
    }

    private SeekBar videoVolumeSeek;
    private SeekBar musicVolumeSeek;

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

    private void updateLiveMix() {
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
        if (Build.VERSION.SDK_INT >= 26) ContextCompat.startForegroundService(this, intent);
        else startService(intent);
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
