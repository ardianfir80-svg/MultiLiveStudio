package com.multilivestudio.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import com.pedro.common.ConnectChecker;
import com.pedro.encoder.input.sources.video.VideoFileSource;
import com.pedro.library.generic.GenericStream;

public class RtmpBroadcastService extends Service {
    public static final String ACTION_START = "com.multilivestudio.app.RTMP_START";
    public static final String ACTION_STOP = "com.multilivestudio.app.RTMP_STOP";
    public static final String ACTION_UPDATE_MIX = "com.multilivestudio.app.RTMP_UPDATE_MIX";
    public static final String ACTION_UPDATE_EQ = "com.multilivestudio.app.RTMP_UPDATE_EQ";
    public static final String EXTRA_EQ_GAINS = "eq_gains";
    public static final String EXTRA_ENDPOINT = "tiktok_endpoint";
    public static final String EXTRA_VIDEO_URI = "video_uri";
    public static final String EXTRA_MUSIC_URI = "music_uri";
    public static final String EXTRA_VIDEO_VOLUME = "video_volume";
    public static final String EXTRA_MUSIC_VOLUME = "music_volume";
    private static final String CHANNEL = "mls_tiktok_file_broadcast";
    private static final int NOTIFICATION_ID = 7201;
    private GenericStream streamer;
    private DualFileMixAudioSource mixedAudio;
    private boolean stopping = false;
    private PowerManager.WakeLock streamingWakeLock;

    @Override public void onCreate() {
        super.onCreate();
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26 && manager != null) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "TikTok Video + Musik LIVE", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Status dan kontrol siaran video dan musik TikTok");
            manager.createNotificationChannel(channel);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) { stopSelf(); return START_NOT_STICKY; }
        if (ACTION_STOP.equals(intent.getAction())) stopStreaming();
        else if (ACTION_UPDATE_MIX.equals(intent.getAction())) {
            if (mixedAudio != null) mixedAudio.setVolumes(intent.getIntExtra(EXTRA_VIDEO_VOLUME, 100), intent.getIntExtra(EXTRA_MUSIC_VOLUME, 80));
        } else if (ACTION_UPDATE_EQ.equals(intent.getAction())) {
            if (mixedAudio != null) mixedAudio.setEqualizer(intent.getIntArrayExtra(EXTRA_EQ_GAINS));
        } else if (ACTION_START.equals(intent.getAction())) startStreaming(intent);
        return START_NOT_STICKY;
    }

    private void startStreaming(Intent intent) {
        stopEncoder();
        stopping = false;
        String endpoint = intent.getStringExtra(EXTRA_ENDPOINT);
        String video = intent.getStringExtra(EXTRA_VIDEO_URI);
        String music = intent.getStringExtra(EXTRA_MUSIC_URI);
        if (!RtmpEndpoint.isValidEndpoint(endpoint) || video == null || music == null) {
            stopSelf();
            return;
        }
        startForegroundCompat(buildNotification("Menyiapkan video dan musik..."));
        acquireStreamingWakeLock();
        try {
            ConnectChecker checker = new ConnectChecker() {
                @Override public void onConnectionStarted(String url) { updateStatus("Menghubungkan ke TikTok..."); }
                @Override public void onConnectionSuccess() { updateStatus("TERHUBUNG — TikTok LIVE menerima video dan musik"); }
                @Override public void onNewBitrate(long bitrate) { }
                @Override public void onConnectionFailed(String reason) {
                    updateStatus("Koneksi gagal. Periksa jaringan, Server URL, dan Stream Key.");
                    stopStreaming();
                }
                @Override public void onDisconnect() { if (!stopping) updateStatus("Koneksi LIVE terputus"); }
                @Override public void onAuthError() { updateStatus("Stream Key TikTok ditolak"); stopStreaming(); }
                @Override public void onAuthSuccess() { updateStatus("Autentikasi RTMP berhasil"); }
            };
            VideoFileSource videoSource = new VideoFileSource(this, Uri.parse(video), true, isLoop -> kotlin.Unit.INSTANCE);
            int[] musicFormat = readAudioFormat(Uri.parse(music));
            int[] videoFormat = readAudioFormat(Uri.parse(video));
            if (musicFormat == null) throw new IllegalArgumentException("File musik tidak memiliki track audio.");
            mixedAudio = new DualFileMixAudioSource(this, Uri.parse(video), Uri.parse(music), videoFormat, musicFormat);
            mixedAudio.setVolumes(intent.getIntExtra(EXTRA_VIDEO_VOLUME, 100), intent.getIntExtra(EXTRA_MUSIC_VOLUME, 80));
            mixedAudio.setEqualizer(intent.getIntArrayExtra(EXTRA_EQ_GAINS));
            streamer = new GenericStream(this, checker, videoSource, mixedAudio);
            boolean videoReady = streamer.prepareVideo(1280, 720, 2200 * 1024, 30, 2, 90);
            boolean audioReady = streamer.prepareAudio(44100, true, 128 * 1024, false, false);
            if (!videoReady || !audioReady) throw new IllegalStateException("Encoder video/audio tidak didukung perangkat");
            streamer.startStream(endpoint);
            updateStatus("Encoder berjalan — menghubungkan ke TikTok");
        } catch (Exception e) {
            updateStatus("Gagal menyiapkan file atau encoder. Periksa format media dan dukungan perangkat.");
            stopStreaming();
        }
    }

    private int[] readAudioFormat(Uri uri) throws Exception {
        MediaExtractor extractor = new MediaExtractor();
        try {
            extractor.setDataSource(this, uri, null);
            for (int i = 0; i < extractor.getTrackCount(); i++) {
                MediaFormat format = extractor.getTrackFormat(i);
                String mime = format.containsKey(MediaFormat.KEY_MIME) ? format.getString(MediaFormat.KEY_MIME) : null;
                if (mime != null && mime.startsWith("audio/")) {
                    int rate = format.containsKey(MediaFormat.KEY_SAMPLE_RATE) ? format.getInteger(MediaFormat.KEY_SAMPLE_RATE) : 44100;
                    int channels = format.containsKey(MediaFormat.KEY_CHANNEL_COUNT) ? format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : 2;
                    return new int[]{rate, channels};
                }
            }
            return null;
        } finally {
            extractor.release();
        }
    }

    private void startForegroundCompat(Notification notification) {
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        else startForeground(NOTIFICATION_ID, notification);
    }

    private void updateStatus(String message) {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) manager.notify(NOTIFICATION_ID, buildNotification(message));
    }

    private Notification buildNotification(String message) {
        Intent stopIntent = new Intent(this, RtmpBroadcastService.class).setAction(ACTION_STOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent stop = PendingIntent.getService(this, 72, stopIntent, flags);
        Intent openIntent = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent open = PendingIntent.getActivity(this, 71, openIntent, flags);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return builder.setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("TIKTOK VIDEO LIVE STUDIO")
            .setContentText(message).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Hentikan LIVE", stop).build())
            .build();
    }

    private void stopStreaming() {
        stopping = true;
        stopEncoder();
        releaseStreamingWakeLock();
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE); else stopForeground(true);
        stopSelf();
    }

    private void stopEncoder() {
        if (streamer != null) {
            try { if (streamer.isStreaming()) streamer.stopStream(); } catch (Exception ignored) { }
            try { streamer.release(); } catch (Exception ignored) { }
            streamer = null;
        }
        mixedAudio = null;
    }

    private void acquireStreamingWakeLock() {
        if (streamingWakeLock != null && streamingWakeLock.isHeld()) return;
        PowerManager powerManager = (PowerManager) getSystemService(POWER_SERVICE);
        if (powerManager == null) return;
        streamingWakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,
            "MultiLiveStudio:TikTokStreaming");
        streamingWakeLock.setReferenceCounted(false);
        streamingWakeLock.acquire();
    }

    private void releaseStreamingWakeLock() {
        if (streamingWakeLock != null) {
            if (streamingWakeLock.isHeld()) streamingWakeLock.release();
            streamingWakeLock = null;
        }
    }

    @Override public void onDestroy() {
        stopping = true;
        stopEncoder();
        releaseStreamingWakeLock();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
