package com.multilivestudio.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.ComponentActivity;
import androidx.core.content.ContextCompat;
import com.pedro.common.ConnectChecker;
import com.pedro.encoder.input.video.CameraHelper;
import com.pedro.library.rtmp.RtmpCamera2;
import com.pedro.library.view.OpenGlView;

public class BroadcastActivity extends ComponentActivity implements ConnectChecker {
    public static final String EXTRA_SERVER = "rtmp_server";
    public static final String EXTRA_KEY = "rtmp_key";
    private static final int REQUEST_STREAM_PERMISSIONS = 901;
    private OpenGlView preview;
    private RtmpCamera2 streamer;
    private TextView status;
    private String server;
    private String streamKey;
    private boolean prepared = false;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        server = getIntent().getStringExtra(EXTRA_SERVER);
        streamKey = getIntent().getStringExtra(EXTRA_KEY);
        if (server == null || streamKey == null || streamKey.trim().isEmpty() || !validServer(server)) {
            Toast.makeText(this, "Atur URL RTMP dan Stream Key di Pengaturan Platform terlebih dahulu.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        buildUi();
        if (hasStreamPermissions()) initializeCamera();
        else requestPermissions(new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, REQUEST_STREAM_PERMISSIONS);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 20, 24, 24);
        root.setBackgroundColor(0xFF050D1D);

        TextView title = new TextView(this);
        title.setText("SIARAN RTMP MANUAL");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(19);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        status = new TextView(this);
        status.setText("Memeriksa izin kamera dan mikrofon...");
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
        start.setText("MULAI SIARAN");
        start.setOnClickListener(v -> startBroadcast());
        root.addView(start, new LinearLayout.LayoutParams(-1, -2));

        Button switchCamera = new Button(this);
        switchCamera.setText("GANTI KAMERA DEPAN / BELAKANG");
        switchCamera.setOnClickListener(v -> switchCamera());
        root.addView(switchCamera, new LinearLayout.LayoutParams(-1, -2));

        Button stop = new Button(this);
        stop.setText("HENTIKAN SIARAN");
        stop.setOnClickListener(v -> stopBroadcast());
        root.addView(stop, new LinearLayout.LayoutParams(-1, -2));

        TextView note = new TextView(this);
        note.setText("Gunakan RTMPS bila tersedia. Untuk build ini, layar siaran harus tetap aktif; dukungan siaran latar belakang akan ditambahkan terpisah. Stream Key tidak ditampilkan.");
        note.setTextColor(0xFF9BB8D7);
        note.setTextSize(11);
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(-1, -2);
        noteLp.topMargin = 10;
        root.addView(note, noteLp);
        setContentView(root);
    }

    private boolean hasStreamPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            && ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private void initializeCamera() {
        try {
            streamer = new RtmpCamera2(preview, this);
            int rotation = CameraHelper.getCameraOrientation(this);
            boolean videoOk = streamer.prepareVideo(1280, 720, 30, 1800 * 1024, 2, rotation);
            boolean audioOk = streamer.prepareAudio(128 * 1024, 44100, true, false, false);
            if (!videoOk || !audioOk) {
                updateStatus("Perangkat tidak mendukung konfigurasi encoder video/audio ini.", false);
                return;
            }
            streamer.startPreview(CameraHelper.Facing.BACK, 1280, 720, 30, rotation);
            prepared = true;
            updateStatus("Pratinjau siap. Tekan MULAI SIARAN untuk terhubung.", true);
        } catch (Exception e) {
            updateStatus("Gagal menyiapkan kamera/encoder: " + safeMessage(e), false);
        }
    }

    private void startBroadcast() {
        if (!prepared || streamer == null) {
            updateStatus("Kamera dan encoder belum siap. Periksa izin perangkat.", false);
            return;
        }
        if (streamer.isStreaming()) {
            updateStatus("Siaran sedang berjalan.", true);
            return;
        }
        String url = server.trim();
        while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
        url = url + "/" + streamKey.trim();
        updateStatus("Menghubungkan ke server RTMP...", false);
        try {
            streamer.startStream(url);
        } catch (Exception e) {
            updateStatus("Tidak dapat memulai siaran: " + safeMessage(e), false);
        }
    }

    private void stopBroadcast() {
        if (streamer != null && streamer.isStreaming()) {
            try { streamer.stopStream(); } catch (Exception ignored) { }
            updateStatus("Siaran dihentikan.", true);
        } else updateStatus("Tidak ada siaran yang sedang berjalan.", false);
    }

    private void switchCamera() {
        if (streamer == null || !prepared) return;
        try {
            streamer.switchCamera();
        } catch (Exception e) {
            updateStatus("Tidak dapat mengganti kamera: " + safeMessage(e), false);
        }
    }

    private boolean validServer(String value) {
        try {
            java.net.URI parsed = new java.net.URI(value.trim());
            String scheme = parsed.getScheme();
            return ("rtmp".equalsIgnoreCase(scheme) || "rtmps".equalsIgnoreCase(scheme))
                && parsed.getHost() != null && !parsed.getHost().isEmpty();
        } catch (Exception e) { return false; }
    }

    private String safeMessage(Exception e) {
        String message = e.getMessage();
        return message == null ? e.getClass().getSimpleName() : message;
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
            if (hasStreamPermissions()) initializeCamera();
            else updateStatus("Izin kamera dan mikrofon wajib diberikan untuk siaran.", false);
        }
    }

    @Override public void onConnectionStarted(String url) { updateStatus("Permintaan koneksi dikirim.", false); }
    @Override public void onConnectionSuccess() { updateStatus("TERHUBUNG — SIARAN LANGSUNG AKTIF", true); }
    @Override public void onConnectionFailed(String reason) { updateStatus("Koneksi gagal: " + reason, false); }
    @Override public void onDisconnect() { updateStatus("Koneksi siaran terputus.", false); }
    @Override public void onAuthError() { updateStatus("Server menolak autentikasi. Periksa Stream Key.", false); }
    @Override public void onAuthSuccess() { updateStatus("Autentikasi server berhasil.", true); }

    @Override protected void onDestroy() {
        if (streamer != null) {
            try {
                if (streamer.isStreaming()) streamer.stopStream();
                streamer.stopPreview();
            } catch (Exception ignored) { }
            streamer = null;
        }
        super.onDestroy();
    }
}
