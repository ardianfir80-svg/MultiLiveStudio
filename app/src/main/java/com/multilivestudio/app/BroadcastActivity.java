package com.multilivestudio.app;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.widget.Button;
import android.app.AlertDialog;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.ComponentActivity;
import androidx.core.content.ContextCompat;
import com.pedro.library.view.OpenGlView;
import java.util.ArrayList;

public class BroadcastActivity extends ComponentActivity {
    public static final String EXTRA_URLS = RtmpBroadcastService.EXTRA_URLS;
    public static final String EXTRA_LABELS = RtmpBroadcastService.EXTRA_LABELS;
    private static final int REQUEST_STREAM_PERMISSIONS = 901;
    private OpenGlView preview;
    private RtmpBroadcastService service;
    private TextView status;
    private ArrayList<String> urls;
    private ArrayList<String> labels;
    private String videoUri;
    private String musicUri;
    private boolean bound = false;
    private boolean notificationPermissionRequested = false;

    private final ServiceConnection connection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            RtmpBroadcastService.LocalBinder local = (RtmpBroadcastService.LocalBinder) binder;
            service = local.getService();
            service.setStatusListener((message, good) -> updateStatus(message, good));
            service.attachPreview(preview);
            if (service.isStreaming()) updateStatus("Siaran tetap berjalan di latar belakang.", true);
        }
        @Override public void onServiceDisconnected(ComponentName name) {
            service = null;
            updateStatus("Koneksi ke layanan siaran terputus.", false);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        urls = getIntent().getStringArrayListExtra(EXTRA_URLS);
        labels = getIntent().getStringArrayListExtra(EXTRA_LABELS);
        videoUri = getIntent().getStringExtra(RtmpBroadcastService.EXTRA_VIDEO_URI);
        musicUri = getIntent().getStringExtra(RtmpBroadcastService.EXTRA_MUSIC_URI);
        if (urls == null || urls.isEmpty() || labels == null || labels.size() != urls.size()) {
            Toast.makeText(this, "Pilih dan atur minimal satu tujuan RTMP terlebih dahulu.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        for (String endpoint : urls) {
            if (!RtmpEndpoint.isValidEndpoint(endpoint)) {
                Toast.makeText(this, "Alamat tujuan RTMP/RTMPS tidak valid. Periksa pengaturan.", Toast.LENGTH_LONG).show();
                finish();
                return;
            }
        }
        buildUi();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 20, 24, 24);
        root.setBackgroundColor(0xFF050D1D);

        TextView title = new TextView(this);
        title.setText("MULTI DESTINATION RTMP");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(19);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        TextView destinations = new TextView(this);
        StringBuilder names = new StringBuilder("Tujuan: ");
        for (int i = 0; i < labels.size(); i++) {
            if (i > 0) names.append(" • ");
            names.append(labels.get(i).toUpperCase());
        }
        destinations.setText(names.toString());
        destinations.setTextColor(0xFF9BB8D7);
        destinations.setTextSize(12);
        root.addView(destinations);

        status = new TextView(this);
        status.setText("Siap. Tekan MULAI untuk menjalankan siaran.");
        status.setTextColor(0xFFFFC477);
        status.setTextSize(13);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(-1, -2);
        statusLp.topMargin = 8;
        root.addView(status, statusLp);

        preview = new OpenGlView(this);
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(-1, 0, 1);
        previewLp.topMargin = 14;
        previewLp.bottomMargin = 14;
        root.addView(preview, previewLp);

        Button start = new Button(this);
        start.setText("MULAI SIARAN KE SEMUA TUJUAN");
        start.setOnClickListener(v -> startBroadcast());
        root.addView(start, new LinearLayout.LayoutParams(-1, -2));

        Button switchCamera = new Button(this);
        switchCamera.setText("GANTI KAMERA DEPAN / BELAKANG");
        switchCamera.setOnClickListener(v -> switchCamera());
        switchCamera.setVisibility(videoUri != null ? android.view.View.GONE : android.view.View.VISIBLE);
        root.addView(switchCamera, new LinearLayout.LayoutParams(-1, -2));

        Button stop = new Button(this);
        stop.setText("HENTIKAN SEMUA SIARAN");
        stop.setOnClickListener(v -> stopBroadcast());
        root.addView(stop, new LinearLayout.LayoutParams(-1, -2));

        TextView note = new TextView(this);
        note.setText(videoUri != null
            ? "SUMBER: VIDEO DARI FILE" + (musicUri != null ? " + AUDIO DARI FILE MUSIK" : " + AUDIO VIDEO") + ". File dikirim langsung ke encoder tanpa screen capture. Siaran tetap berjalan saat aplikasi diminimalkan."
            : "SUMBER: KAMERA + MIKROFON. Video kamera dan audio mikrofon dikirim ke semua server yang dipilih. Satu encoder digunakan untuk semua tujuan. Gunakan RTMPS bila tersedia.");
        note.setTextColor(0xFF9BB8D7);
        note.setTextSize(11);
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(-1, -2);
        noteLp.topMargin = 10;
        root.addView(note, noteLp);
        setContentView(root);
    }

    @Override protected void onStart() {
        super.onStart();
        Intent serviceIntent = new Intent(this, RtmpBroadcastService.class);
        bound = bindService(serviceIntent, connection, Context.BIND_AUTO_CREATE);
    }

    @Override protected void onStop() {
        if (service != null) {
            service.setStatusListener(null);
            service.detachPreview();
        }
        if (bound) {
            unbindService(connection);
            bound = false;
        }
        service = null;
        super.onStop();
    }

    private boolean hasStreamPermissions() {
        return videoUri != null ||
            (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            && ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED);
    }

    private void startBroadcast() {
        if (!hasStreamPermissions()) {
            requestPermissions(new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, REQUEST_STREAM_PERMISSIONS);
            return;
        }
        if (Build.VERSION.SDK_INT >= 33 && !notificationPermissionRequested &&
                checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionRequested = true;
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQUEST_STREAM_PERMISSIONS);
            return;
        }
        String confirmation = videoUri != null
            ? "File video" + (musicUri != null ? " dan file musik" : "") + " akan dikirim ke semua server RTMP yang Anda pilih. Tidak ada screen capture. Lanjutkan?"
            : "Video kamera dan audio mikrofon akan dikirim ke semua server RTMP yang Anda pilih. Lanjutkan?";
        boolean hasUnencryptedRtmp = false;
        for (String endpoint : urls) {
            if (endpoint.regionMatches(true, 0, "rtmp://", 0, 7)) {
                hasUnencryptedRtmp = true;
                break;
            }
        }
        if (hasUnencryptedRtmp) {
            confirmation += "\n\nPERINGATAN KEAMANAN: RTMP biasa tidak mengenkripsi video, audio, dan Stream Key selama transmisi. Gunakan RTMPS jika server mendukungnya.";
        }
        new AlertDialog.Builder(this)
            .setTitle("KONFIRMASI SIARAN")
            .setMessage(confirmation)
            .setNegativeButton("BATAL", null)
            .setPositiveButton("MULAI SIARAN", (dialog, which) -> {
                Intent intent = new Intent(this, RtmpBroadcastService.class);
                intent.setAction(RtmpBroadcastService.ACTION_START);
                intent.putStringArrayListExtra(RtmpBroadcastService.EXTRA_URLS, urls);
                intent.putStringArrayListExtra(RtmpBroadcastService.EXTRA_LABELS, labels);
                if (videoUri != null) intent.putExtra(RtmpBroadcastService.EXTRA_VIDEO_URI, videoUri);
                if (musicUri != null) intent.putExtra(RtmpBroadcastService.EXTRA_MUSIC_URI, musicUri);
                if (Build.VERSION.SDK_INT >= 26) ContextCompat.startForegroundService(this, intent);
                else startService(intent);
                updateStatus("Menyiapkan encoder dan menghubungkan semua tujuan...", false);
            }).show();
    }

    private void switchCamera() {
        if (service != null && service.isStreaming()) service.switchCamera();
        else updateStatus("Mulai siaran terlebih dahulu untuk mengganti kamera.", false);
    }

    private void stopBroadcast() {
        Intent intent = new Intent(this, RtmpBroadcastService.class).setAction(RtmpBroadcastService.ACTION_STOP);
        startService(intent);
        updateStatus("Perintah menghentikan semua siaran dikirim.", true);
    }

    private void updateStatus(String message, boolean good) {
        runOnUiThread(() -> {
            if (status != null && !isFinishing() && !isDestroyed()) {
                status.setText(message);
                status.setTextColor(good ? 0xFF65E6B2 : 0xFFFFB36B);
            }
        });
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_STREAM_PERMISSIONS) {
            if (hasStreamPermissions()) startBroadcast();
            else updateStatus("Izin kamera dan mikrofon wajib diberikan untuk siaran.", false);
        }
    }
}
