package com.multilivestudio.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.IBinder;
import com.pedro.common.ConnectChecker;
import com.pedro.encoder.input.sources.audio.AudioSource;
import com.pedro.encoder.input.sources.audio.InternalAudioSource;
import com.pedro.encoder.input.sources.audio.MicrophoneSource;
import com.pedro.encoder.input.sources.audio.MixAudioSource;
import com.pedro.encoder.input.sources.video.NoVideoSource;
import com.pedro.encoder.input.sources.video.ScreenSource;
import com.pedro.library.multiple.MultiStream;
import com.pedro.library.multiple.MultiType;
import java.util.ArrayList;

public class ScreenBroadcastService extends Service {
    public static final String ACTION_START = "com.multilivestudio.app.SCREEN_START";
    public static final String ACTION_STOP = "com.multilivestudio.app.SCREEN_STOP";
    public static final String EXTRA_RESULT_CODE = "projection_result_code";
    public static final String EXTRA_RESULT_DATA = "projection_result_data";
    public static final String EXTRA_URLS = "screen_rtmp_urls";
    public static final String EXTRA_LABELS = "screen_rtmp_labels";
    public static final String EXTRA_AUDIO_MODE = "screen_audio_mode";
    private static final String CHANNEL = "mls_screen_broadcast";
    private static final int NOTIFICATION_ID = 7210;
    private MultiStream streamer;
    private MediaProjection projection;
    private ArrayList<String> urls = new ArrayList<>();
    private ArrayList<String> labels = new ArrayList<>();
    private boolean stopped = false;

    @Override public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Siaran layar dan game", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Status dan kontrol siaran layar/game");
            nm.createNotificationChannel(channel);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) { stopSelf(); return START_NOT_STICKY; }
        if (ACTION_STOP.equals(intent.getAction())) { stopBroadcast(); return START_NOT_STICKY; }
        if (ACTION_START.equals(intent.getAction())) startBroadcast(intent);
        return START_NOT_STICKY;
    }

    private void startBroadcast(Intent intent) {
        // A service instance can receive another START before Android destroys it.
        // Suppress the old projection's onStop callback while replacing its resources.
        if (streamer != null || projection != null) {
            stopped = true;
            releaseCurrentStream();
            try { if (projection != null) projection.stop(); } catch (Exception ignored) { }
            projection = null;
        }
        stopped = false;
        urls = intent.getStringArrayListExtra(EXTRA_URLS);
        labels = intent.getStringArrayListExtra(EXTRA_LABELS);
        int resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0);
        Intent resultData = intent.getParcelableExtra(EXTRA_RESULT_DATA);
        int audioMode = intent.getIntExtra(EXTRA_AUDIO_MODE, 0);
        if (urls == null || urls.isEmpty() || labels == null || labels.size() != urls.size()
                || resultData == null || resultCode == 0) {
            stopSelf(); return;
        }
        for (String url : urls) if (!RtmpEndpoint.isValidEndpoint(url)) { stopSelf(); return; }

        Notification notification = buildNotification("Menyiapkan siaran layar/game...");
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    | (audioMode == 0 || audioMode == 2 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE : 0));
        } else startForeground(NOTIFICATION_ID, notification);

        try {
            MediaProjectionManager manager = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            projection = manager.getMediaProjection(resultCode, resultData);
            if (projection == null) throw new IllegalStateException("Izin tangkap layar tidak tersedia");
            projection.registerCallback(new MediaProjection.Callback() {
                @Override public void onStop() { stopBroadcast(); }
            }, new android.os.Handler(getMainLooper()));

            AudioSource audioSource;
            if (audioMode == 1 && Build.VERSION.SDK_INT >= 29) audioSource = new InternalAudioSource(projection, null);
            else if (audioMode == 2 && Build.VERSION.SDK_INT >= 29) audioSource = new MixAudioSource(projection, null, MediaRecorder.AudioSource.DEFAULT);
            else audioSource = new MicrophoneSource();

            ConnectChecker[] checkers = new ConnectChecker[urls.size()];
            for (int i = 0; i < checkers.length; i++) checkers[i] = createChecker(i);
            streamer = new MultiStream(this, checkers, null, null, null, new NoVideoSource(), audioSource);
            streamer.getGlInterface().setForceRender(true, 15);
            streamer.getGlInterface().setCameraOrientation(0);
            boolean videoOk = streamer.prepareVideo(1280, 720, 1800 * 1024, 30, 2, 0);
            boolean audioOk = streamer.prepareAudio(44100, true, 128 * 1024, false, false);
            if (!videoOk || !audioOk) throw new IllegalStateException("Encoder layar/audio tidak didukung perangkat");
            ScreenSource screenSource = new ScreenSource(getApplicationContext(), projection);
            streamer.changeVideoSource(screenSource);
            for (int i = 0; i < urls.size(); i++) streamer.startStream(MultiType.RTMP, i, urls.get(i));
            notifyStatus("LIVE GAME/APP — menghubungkan ke " + urls.size() + " tujuan");
        } catch (Exception e) {
            notifyStatus("Gagal memulai siaran layar. Periksa izin dan konfigurasi encoder.");
            stopBroadcast();
        }
    }

    private ConnectChecker createChecker(final int index) {
        return new ConnectChecker() {
            @Override public void onConnectionStarted(String url) { notifyStatus(label(index) + ": menghubungkan..."); }
            @Override public void onConnectionSuccess() { notifyStatus(label(index) + ": TERHUBUNG"); }
            @Override public void onNewBitrate(long bitrate) { }
            @Override public void onConnectionFailed(String reason) { notifyStatus(label(index) + ": koneksi gagal. Periksa jaringan/server."); }
            @Override public void onDisconnect() { if (!stopped) notifyStatus(label(index) + ": koneksi terputus"); }
            @Override public void onAuthError() { notifyStatus(label(index) + ": Stream Key ditolak"); }
            @Override public void onAuthSuccess() { notifyStatus(label(index) + ": autentikasi berhasil"); }
        };
    }

    private String label(int index) {
        return index >= 0 && index < labels.size() ? labels.get(index).toUpperCase() : "RTMP";
    }

    private void releaseCurrentStream() {
        try {
            if (streamer != null) {
                for (int i = 0; i < urls.size(); i++) {
                    try { streamer.stopStream(MultiType.RTMP, i); } catch (Exception ignored) { }
                }
                try { streamer.release(); } catch (Exception ignored) { }
                streamer = null;
            }
        } catch (Exception ignored) { }
    }

    private void stopBroadcast() {
        if (stopped) return;
        stopped = true;
        releaseCurrentStream();
        try { if (projection != null) { projection.stop(); projection = null; } } catch (Exception ignored) { }
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE); else stopForeground(true);
        stopSelf();
    }

    private Notification buildNotification(String message) {
        Intent stopIntent = new Intent(this, ScreenBroadcastService.class).setAction(ACTION_STOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent stop = PendingIntent.getService(this, 721, stopIntent, flags);
        Intent openIntent = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent open = PendingIntent.getActivity(this, 722, openIntent, flags);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return builder.setSmallIcon(android.R.drawable.ic_menu_view).setContentTitle("MULTI LIVE STUDIO")
                .setContentText(message).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Hentikan LIVE", stop).build())
                .build();
    }

    private void notifyStatus(String message) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.notify(NOTIFICATION_ID, buildNotification(message));
    }

    @Override public void onDestroy() {
        if (!stopped) {
            stopped = true;
            try { if (streamer != null) streamer.release(); } catch (Exception ignored) { }
            streamer = null;
            try { if (projection != null) projection.stop(); } catch (Exception ignored) { }
            projection = null;
        }
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
