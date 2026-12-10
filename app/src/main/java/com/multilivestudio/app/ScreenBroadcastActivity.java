package com.multilivestudio.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.ComponentActivity;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;

public class ScreenBroadcastActivity extends ComponentActivity {
    public static final String EXTRA_URLS = ScreenBroadcastService.EXTRA_URLS;
    public static final String EXTRA_LABELS = ScreenBroadcastService.EXTRA_LABELS;
    private static final int REQUEST_CAPTURE = 8101;
    private static final int REQUEST_MIC = 8102;
    private static final int AUDIO_MIC = 0, AUDIO_INTERNAL = 1, AUDIO_MIX = 2;
    private ArrayList<String> urls;
    private ArrayList<String> labels;
    private int audioMode = AUDIO_MIC;
    private TextView status;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        urls = getIntent().getStringArrayListExtra(EXTRA_URLS);
        labels = getIntent().getStringArrayListExtra(EXTRA_LABELS);
        if (urls == null || urls.isEmpty() || labels == null || labels.size() != urls.size()) { finish(); return; }
        buildUi();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 24, 28, 24);
        root.setBackgroundColor(0xFF050D1D);
        TextView title = new TextView(this);
        title.setText("LIVE GAME & APLIKASI");
        title.setTextColor(0xFFFFFFFF); title.setTextSize(21); title.setTypeface(null, Typeface.BOLD);
        root.addView(title);
        TextView desc = new TextView(this);
        desc.setText("Pilih mode audio, lalu tekan MULAI. Android akan menampilkan izin berbagi layar. Pada perangkat yang mendukung, Anda dapat memilih seluruh layar atau satu aplikasi.");
        desc.setTextColor(0xFFB8CBE0); desc.setTextSize(14);
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-1, -2); dp.topMargin = 14;
        root.addView(desc, dp);
        status = new TextView(this);
        status.setText("Tujuan: " + joinLabels());
        status.setTextColor(0xFF65E6B2); status.setTextSize(13);
        dp = new LinearLayout.LayoutParams(-1, -2); dp.topMargin = 18; root.addView(status, dp);
        Button audio = new Button(this);
        audio.setText("PILIH AUDIO GAME / MIKROFON");
        audio.setOnClickListener(v -> chooseAudio());
        dp = new LinearLayout.LayoutParams(-1, -2); dp.topMargin = 18; root.addView(audio, dp);
        Button start = new Button(this);
        start.setText("MULAI LIVE GAME / APLIKASI");
        start.setOnClickListener(v -> beginCapture());
        dp = new LinearLayout.LayoutParams(-1, -2); dp.topMargin = 12; root.addView(start, dp);
        Button stop = new Button(this);
        stop.setText("HENTIKAN LIVE GAME");
        stop.setOnClickListener(v -> stopScreenStream());
        dp = new LinearLayout.LayoutParams(-1, -2); dp.topMargin = 8; root.addView(stop, dp);
        TextView note = new TextView(this);
        note.setText("Catatan: audio internal hanya tersedia mulai Android 10 dan dapat diblokir oleh game/aplikasi. Jika audio internal tidak bisa ditangkap, gunakan mikrofon. Siaran berjalan di latar belakang dengan notifikasi kontrol.");
        note.setTextColor(0xFF91A9C8); note.setTextSize(12);
        dp = new LinearLayout.LayoutParams(-1, -2); dp.topMargin = 16; root.addView(note, dp);
        setContentView(root);
    }

    private String joinLabels() {
        StringBuilder b = new StringBuilder();
        for (String label : labels) { if (b.length() > 0) b.append(" • "); b.append(label.toUpperCase()); }
        return b.toString();
    }

    private void chooseAudio() {
        String[] options = Build.VERSION.SDK_INT >= 29
                ? new String[]{"Mikrofon saja", "Audio internal game", "Audio game + mikrofon"}
                : new String[]{"Mikrofon saja (audio internal perlu Android 10+)"};
        new AlertDialog.Builder(this).setTitle("SUMBER AUDIO").setSingleChoiceItems(options, audioMode, (d, which) -> {
            audioMode = which; d.dismiss();
        }).setNegativeButton("BATAL", null).show();
    }

    private void beginCapture() {
        if ((audioMode == AUDIO_MIC || audioMode == AUDIO_MIX)
                && ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_MIC);
            return;
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_MIC);
            return;
        }
        MediaProjectionManager manager = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CAPTURE) {
            if (resultCode != Activity.RESULT_OK || data == null) {
                status.setText("Izin berbagi layar dibatalkan. LIVE belum dimulai.");
                return;
            }
            Intent service = new Intent(this, ScreenBroadcastService.class).setAction(ScreenBroadcastService.ACTION_START);
            service.putExtra(ScreenBroadcastService.EXTRA_RESULT_CODE, resultCode);
            service.putExtra(ScreenBroadcastService.EXTRA_RESULT_DATA, data);
            service.putExtra(ScreenBroadcastService.EXTRA_AUDIO_MODE, audioMode);
            service.putStringArrayListExtra(ScreenBroadcastService.EXTRA_URLS, urls);
            service.putStringArrayListExtra(ScreenBroadcastService.EXTRA_LABELS, labels);
            if (Build.VERSION.SDK_INT >= 26) ContextCompat.startForegroundService(this, service); else startService(service);
            status.setText("Permintaan LIVE dikirim. Periksa notifikasi untuk status siaran.");
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_MIC) {
            boolean ok = true;
            for (int result : grantResults) if (result != PackageManager.PERMISSION_GRANTED) ok = false;
            if (ok) beginCapture();
            else status.setText("Izin mikrofon/notifikasi belum diberikan. Ubah pilihan audio atau izinkan akses.");
        }
    }

    private void stopScreenStream() {
        startService(new Intent(this, ScreenBroadcastService.class).setAction(ScreenBroadcastService.ACTION_STOP));
        status.setText("Perintah menghentikan LIVE dikirim.");
    }
}
