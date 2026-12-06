package com.multilivestudio.app;

import android.app.*;
import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

public class PlaybackService extends Service {
    private static final String CHANNEL = "mls_media_playback";
    private static final int NOTIFICATION_ID = 7101;
    public static final String ACTION_PLAY = "com.multilivestudio.app.PLAY";
    public static final String ACTION_PAUSE = "com.multilivestudio.app.PAUSE";
    public static final String ACTION_STOP = "com.multilivestudio.app.STOP";
    public static final String ACTION_SET_VOLUME = "com.multilivestudio.app.SET_VOLUME";
    public static final String EXTRA_VOLUME = "media_volume";
    private float volume = 0.8f;
    public static final String EXTRA_URI = "media_uri";
    private MediaPlayer player;
    private String currentTitle = "Musik MULTI LIVE STUDIO";

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) { stopSelf(); return START_NOT_STICKY; }
        String action = intent.getAction();
        if (ACTION_PLAY.equals(action)) {
            String raw = intent.getStringExtra(EXTRA_URI);
            if (intent.hasExtra(EXTRA_VOLUME)) volume = clampVolume(intent.getFloatExtra(EXTRA_VOLUME, volume));
            if (raw != null) startPlayback(Uri.parse(raw));
            else if (player != null && !player.isPlaying()) { player.start(); updateNotification(); }
        } else if (ACTION_SET_VOLUME.equals(action)) {
            volume = clampVolume(intent.getFloatExtra(EXTRA_VOLUME, volume));
            applyVolume();
        } else if (ACTION_PAUSE.equals(action)) {
            if (player != null && player.isPlaying()) player.pause();
            updateNotification();
        } else if (ACTION_STOP.equals(action)) {
            stopPlayback();
            stopForeground(true);
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private void startPlayback(Uri uri) {
        stopPlayback();
        try {
            player = new MediaPlayer();
            player.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
            player.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            player.setDataSource(this, uri);
            player.setOnPreparedListener(mp -> {
                applyVolume();
                mp.start();
                startForeground(NOTIFICATION_ID, buildNotification());
            });
            player.setOnCompletionListener(mp -> {
                mp.seekTo(0);
                mp.start();
                updateNotification();
            });
            player.setOnErrorListener((mp, what, extra) -> {
                stopPlayback();
                stopForeground(true);
                stopSelf();
                return true;
            });
            currentTitle = "Musik sedang diputar";
            if (Build.VERSION.SDK_INT >= 26) startForeground(NOTIFICATION_ID, buildNotification());
            player.prepareAsync();
        } catch (Exception e) {
            stopPlayback();
            stopForeground(true);
            stopSelf();
        }
    }

    private float clampVolume(float value) { return Math.max(0f, Math.min(1f, value)); }

    private void applyVolume() {
        if (player != null) {
            try { player.setVolume(volume, volume); } catch (IllegalStateException ignored) { }
        }
    }

    private void stopPlayback() {
        if (player != null) {
            try { player.setOnCompletionListener(null); player.stop(); } catch (Exception ignored) {}
            try { player.release(); } catch (Exception ignored) {}
            player = null;
        }
    }

    private void updateNotification() {
        if (player == null) return;
        Notification notification = buildNotification();
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        nm.notify(NOTIFICATION_ID, notification);
    }

    private Notification buildNotification() {
        boolean playing = player != null && player.isPlaying();
        PendingIntent pause = serviceAction(ACTION_PAUSE, 1);
        PendingIntent play = serviceAction(ACTION_PLAY, 2);
        PendingIntent stop = serviceAction(ACTION_STOP, 3);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("MULTI LIVE STUDIO")
            .setContentText(currentTitle + (playing ? " • Diputar" : " • Dijeda"))
            .setOngoing(playing)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(new Notification.Action.Builder(
                playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                playing ? "Jeda" : "Lanjutkan", playing ? pause : play).build())
            .addAction(new Notification.Action.Builder(
                android.R.drawable.ic_menu_close_clear_cancel, "Stop", stop).build());
        return b.build();
    }

    private PendingIntent serviceAction(String action, int requestCode) {
        Intent i = new Intent(this, PlaybackService.class).setAction(action);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getService(this, requestCode, i, flags);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL,
                "Pemutaran media", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Kontrol musik ketika aplikasi berjalan di latar belakang");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    @Override public void onDestroy() {
        stopPlayback();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
