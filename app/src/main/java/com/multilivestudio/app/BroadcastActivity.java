package com.multilivestudio.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.ComponentActivity;
import androidx.core.content.ContextCompat;
import com.pedro.common.ConnectChecker;
import com.pedro.encoder.input.video.CameraHelper;
import com.pedro.library.multiple.MultiCamera2;
import com.pedro.library.multiple.MultiType;
import com.pedro.library.view.OpenGlView;
import java.net.URI;
import java.util.ArrayList;

public class BroadcastActivity extends ComponentActivity {
    public static final String EXTRA_URLS = "rtmp_urls";
    public static final String EXTRA_LABELS = "rtmp_labels";
    private static final int REQUEST_STREAM_PERMISSIONS = 901;
    private OpenGlView preview;
    private MultiCamera2 streamer;
    private TextView status;
    private ArrayList<String> urls;
    private ArrayList<String> labels;
    private boolean prepared = false;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        urls = getIntent().getStringArrayListExtra(EXTRA_URLS);
        labels = getIntent().getStringArrayListExtra(EXTRA_LABELS);
        if (urls == null || urls.isEmpty() || labels == null || labels.size() != urls.size()) {
            Toast.makeText(this, "Pilih dan atur minimal satu tujuan RTMP terlebih dahulu.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        for (String url : urls) {
            if (!validServer(url)) {
                Toast.makeText(this, "Ada alamat RTMP/RTMPS yang tidak valid. Periksa pengaturan platform.", Toast.LENGTH_LONG).show();
                finish();
                return;
            }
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
        start.setText("MULAI SIARAN KE SEMUA TUJUAN");
        start.setOnClickListener(v -> startBroadcast());
        root.addView(start, new LinearLayout.LayoutParams(-1, -2));

        Button switchCamera = new Button(this);
        switchCamera.setText("GANTI KAMERA DEPAN / BELAKANG");
        switchCamera.setOnClickListener(v -> switchCamera());
        root.addView(switchCamera, new LinearLayout.LayoutParams(-1, -2));

        Button stop = new Button(this);
        stop.setText("HENTIKAN SEMUA SIARAN");
        stop.setOnClickListener(v -> stopBroadcast());
        root.addView(stop, new LinearLayout.LayoutParams(-1, -2));

        TextView note = new TextView(this);
        note.setText("Satu encoder mengirim ke semua tujuan yang dipilih. Pastikan koneksi internet memiliki kapasitas upload memadai untuk seluruh tujuan. Layar siaran harus tetap aktif pada versi ini; API platform dan siaran latar belakang belum diaktifkan. Gunakan RTMPS bila tersedia.");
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
            ConnectChecker[] checkers = new ConnectChecker[urls.size()];
            for (int i = 0; i < checkers.length; i++) checkers[i] = createChecker(i);
            streamer = new MultiCamera2(preview, checkers, null, null, null);
            int rotation = CameraHelper.getCameraOrientation(this);
            boolean videoOk = streamer.prepareVideo(1280, 720, 30, 1800 * 1024, 2, rotation);
            boolean audioOk = streamer.prepareAudio(128 * 1024, 44100, true, false, false);
            if (!videoOk || !audioOk) {
                updateStatus("Perangkat tidak mendukung konfigurasi encoder video/audio ini.", false);
                return;
            }
            streamer.startPreview(CameraHelper.Facing.BACK, 1280, 720, 30, rotation);
            prepared = true;
            updateStatus("Pratinjau siap. Siaran akan dikirim ke " + urls.size() + " tujuan.", true);
        } catch (Exception e) {
            updateStatus("Gagal menyiapkan kamera/encoder: " + safeMessage(e), false);
        }
    }

    private ConnectChecker createChecker(int index) {
        return new ConnectChecker() {
            @Override public void onConnectionStarted(String url) { updateStatus(labels.get(index).toUpperCase() + ": menghubungkan...", false); }
            @Override public void onConnectionSuccess() { updateStatus(labels.get(index).toUpperCase() + ": TERHUBUNG", true); }
            @Override public void onConnectionFailed(String reason) { updateStatus(labels.get(index).toUpperCase() + ": gagal — " + reason, false); }
            @Override public void onDisconnect() { updateStatus(labels.get(index).toUpperCase() + ": terputus", false); }
            @Override public void onAuthError() { updateStatus(labels.get(index).toUpperCase() + ": Stream Key ditolak", false); }
            @Override public void onAuthSuccess() { updateStatus(labels.get(index).toUpperCase() + ": autentikasi berhasil", true); }
        };
    }

    private void startBroadcast() {
        if (!prepared || streamer == null) {
            updateStatus("Kamera dan encoder belum siap. Periksa izin perangkat.", false);
            return;
        }
        if (streamer.isStreaming()) {
            updateStatus("Encoder siaran sedang berjalan.", true);
            return;
        }
        updateStatus("Menghubungkan ke semua server RTMP...", false);
        try {
            for (int i = 0; i < urls.size(); i++) streamer.startStream(MultiType.RTMP, i, urls.get(i));
        } catch (Exception e) {
            updateStatus("Tidak dapat memulai siaran: " + safeMessage(e), false);
        }
    }

    private void stopBroadcast() {
        if (streamer != null) {
            try {
                for (int i = 0; i < urls.size(); i++) streamer.stopStream(MultiType.RTMP, i);
                if (streamer.isStreaming()) streamer.stopStream();
                updateStatus("Semua siaran dihentikan.", true);
            } catch (Exception e) {
                updateStatus("Gagal menghentikan siaran: " + safeMessage(e), false);
            }
        }
    }

    private void switchCamera() {
        if (streamer == null || !prepared) return;
        try { streamer.switchCamera(); }
        catch (Exception e) { updateStatus("Tidak dapat mengganti kamera: " + safeMessage(e), false); }
    }

    private boolean validServer(String value) {
        try {
            URI parsed = new URI(value.trim());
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

    @Override protected void onDestroy() {
        if (streamer != null) {
            try {
                for (int i = 0; i < urls.size(); i++) streamer.stopStream(MultiType.RTMP, i);
                if (streamer.isStreaming()) streamer.stopStream();
                streamer.stopPreview();
            } catch (Exception ignored) { }
            streamer = null;
        }
        super.onDestroy();
    }
}
