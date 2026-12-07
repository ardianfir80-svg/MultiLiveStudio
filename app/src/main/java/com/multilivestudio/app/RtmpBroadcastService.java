package com.multilivestudio.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.content.pm.ServiceInfo;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import com.pedro.common.ConnectChecker;
import com.pedro.encoder.input.video.CameraHelper;
import com.pedro.library.multiple.MultiCamera2;
import com.pedro.library.multiple.MultiFromFile;
import com.pedro.encoder.input.decoder.VideoDecoderInterface;
import com.pedro.encoder.input.decoder.AudioDecoderInterface;
import com.pedro.library.multiple.MultiType;
import com.pedro.library.view.OpenGlView;
import java.util.ArrayList;

public class RtmpBroadcastService extends Service {
    public static final String ACTION_START = "com.multilivestudio.app.RTMP_START";
    public static final String ACTION_STOP = "com.multilivestudio.app.RTMP_STOP";
    public static final String EXTRA_URLS = "rtmp_urls";
    public static final String EXTRA_LABELS = "rtmp_labels";
    public static final String EXTRA_VIDEO_URI = "broadcast_video_uri";
    public static final String EXTRA_MUSIC_URI = "broadcast_music_uri";
    private static final String CHANNEL = "mls_rtmp_broadcast";
    private static final int NOTIFICATION_ID = 7201;

    public interface StatusListener {
        void onStatus(String message, boolean good);
    }

    public class LocalBinder extends Binder {
        public RtmpBroadcastService getService() { return RtmpBroadcastService.this; }
    }

    private final IBinder binder = new LocalBinder();
    private MultiCamera2 streamer;
    private MultiFromFile fileStreamer;
    private String videoUri;
    private String musicUri;
    private ArrayList<String> urls = new ArrayList<>();
    private ArrayList<String> labels = new ArrayList<>();
    private final ArrayList<String> destinationStates = new ArrayList<>();
    private OpenGlView previewView;
    private StatusListener listener;
    private String lastStatus = "Siaran belum dimulai";
    private boolean lastStatusGood = false;

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;
        if (ACTION_STOP.equals(intent.getAction())) {
            stopStreaming();
        } else if (ACTION_START.equals(intent.getAction())) {
            ArrayList<String> newUrls = intent.getStringArrayListExtra(EXTRA_URLS);
            ArrayList<String> newLabels = intent.getStringArrayListExtra(EXTRA_LABELS);
            videoUri = intent.getStringExtra(EXTRA_VIDEO_URI);
            musicUri = intent.getStringExtra(EXTRA_MUSIC_URI);
            startStreaming(newUrls, newLabels);
        }
        return START_NOT_STICKY;
    }

    public void startStreaming(ArrayList<String> newUrls, ArrayList<String> newLabels) {
        if (newUrls == null || newUrls.isEmpty() || newLabels == null || newLabels.size() != newUrls.size()) {
            publishStatus("Tujuan siaran tidak valid.", false);
            stopForeground(true);
            stopSelf();
            return;
        }
        for (String endpoint : newUrls) {
            if (!RtmpEndpoint.isValidEndpoint(endpoint)) {
                publishStatus("Alamat tujuan RTMP/RTMPS tidak valid. Siaran dibatalkan.", false);
                stopForeground(true);
                stopSelf();
                return;
            }
        }
        stopEncoderOnly();
        urls = new ArrayList<>(newUrls);
        labels = new ArrayList<>(newLabels);
        synchronized (destinationStates) {
            destinationStates.clear();
            for (int i = 0; i < urls.size(); i++) destinationStates.add("menunggu koneksi");
        }
        startForegroundNotification();
        try {
            if (videoUri != null && !videoUri.isEmpty()) {
                startFileStreaming();
                return;
            }
            ConnectChecker[] checkers = new ConnectChecker[urls.size()];
            for (int i = 0; i < checkers.length; i++) checkers[i] = createChecker(i);
            streamer = new MultiCamera2(this, checkers, null, null, null);
            int rotation = CameraHelper.getCameraOrientation(this);
            boolean videoOk = streamer.prepareVideo(1280, 720, 30, 1800 * 1024, 2, rotation);
            boolean audioOk = streamer.prepareAudio(128 * 1024, 44100, true, false, false);
            if (videoOk && audioOk) {
                streamer.startPreview(CameraHelper.Facing.BACK, 1280, 720, 30, rotation);
            }
            if (!videoOk || !audioOk) {
                publishStatus("Perangkat tidak mendukung encoder video/audio.", false);
                stopStreaming();
                return;
            }
            for (int i = 0; i < urls.size(); i++) {
                streamer.startStream(MultiType.RTMP, i, urls.get(i));
            }
            if (previewView != null) streamer.replaceView(previewView);
            publishStatus("Siaran aktif — menghubungkan ke " + urls.size() + " tujuan.", true);
        } catch (Exception e) {
            publishStatus("Gagal memulai siaran: " + safeMessage(e), false);
            stopStreaming();
        }
    }


    /**
     * Streams a local video file to every configured RTMP destination. A selected
     * music URI replaces the video's audio track in the outgoing stream.
     */
    private void startFileStreaming() {
        try {
            ConnectChecker[] checkers = new ConnectChecker[urls.size()];
            for (int i = 0; i < checkers.length; i++) checkers[i] = createChecker(i);
            fileStreamer = new MultiFromFile(
                this,
                new VideoDecoderInterface() {
                    @Override public void onVideoDecoderFinished() {
                        publishStatus("Pemutaran video selesai.", true);
                    }
                },
                new AudioDecoderInterface() {
                    @Override public void onAudioDecoderFinished() {
                        publishStatus("Pemutaran audio selesai.", true);
                    }
                },
                checkers, null, null, null
            );
            fileStreamer.setLoopMode(true);
            Uri video = Uri.parse(videoUri);
            if (!fileStreamer.prepareVideo(this, video)) {
                throw new IllegalStateException("Video tidak dapat disiapkan untuk encoder");
            }
            Uri audio = musicUri != null && !musicUri.isEmpty() ? Uri.parse(musicUri) : video;
            boolean audioOk = fileStreamer.prepareAudio(this, audio);
            if (!audioOk && musicUri != null && !musicUri.isEmpty()) {
                throw new IllegalStateException("File musik tidak dapat disiapkan untuk encoder");
            }
            if (previewView != null) fileStreamer.replaceView(previewView);
            for (int i = 0; i < urls.size(); i++) {
                fileStreamer.startStream(MultiType.RTMP, i, urls.get(i));
            }
            publishStatus(musicUri != null && !musicUri.isEmpty()
                ? "Siaran video + musik aktif. Audio keluaran memakai trek musik terpilih (bukan campuran dengan audio video)."
                : (audioOk ? "Siaran video aktif dengan audio bawaan video." : "Siaran video aktif tanpa audio; file tidak memiliki trek audio yang dapat dibaca."), true);
        } catch (Exception e) {
            publishStatus("Gagal menyiapkan siaran media: " + safeMessage(e), false);
            stopStreaming();
        }
    }

    private ConnectChecker createChecker(int index) {
        return new ConnectChecker() {
            @Override public void onConnectionStarted(String url) { publishDestinationStatus(index, "menghubungkan"); }
            @Override public void onConnectionSuccess() { publishDestinationStatus(index, "TERHUBUNG"); }
            @Override public void onConnectionFailed(String reason) { publishDestinationStatus(index, "gagal terhubung — periksa jaringan/server"); }
            @Override public void onDisconnect() { publishDestinationStatus(index, "koneksi terputus"); }
            @Override public void onAuthError() { publishDestinationStatus(index, "Stream Key ditolak"); }
            @Override public void onAuthSuccess() { publishDestinationStatus(index, "autentikasi berhasil"); }
        };
    }

    private void publishDestinationStatus(int index, String state) {
        StringBuilder summary = new StringBuilder();
        int connected = 0;
        boolean allConnected = true;
        synchronized (destinationStates) {
            if (index < 0 || index >= destinationStates.size()) return;
            destinationStates.set(index, state);
            for (int i = 0; i < destinationStates.size(); i++) {
                String current = destinationStates.get(i);
                if ("TERHUBUNG".equals(current) || "autentikasi berhasil".equals(current)) connected++;
                else allConnected = false;
                if (summary.length() > 0) summary.append(" • ");
                summary.append(label(i)).append(": ").append(current);
            }
        }
        publishStatus("Tujuan terhubung " + connected + "/" + urls.size() + " — " + summary, allConnected);
    }

    private String label(int index) {
        return index >= 0 && index < labels.size() ? labels.get(index).toUpperCase() : "RTMP";
    }

    public void attachPreview(OpenGlView view) {
        previewView = view;
        if (streamer != null && streamer.isStreaming() && view != null) {
            try { streamer.replaceView(view); }
            catch (Exception e) { publishStatus("Tidak dapat menampilkan pratinjau: " + safeMessage(e), false); }
        }
        if (fileStreamer != null && fileStreamer.isStreaming() && view != null) {
            try { fileStreamer.replaceView(view); }
            catch (Exception e) { publishStatus("Tidak dapat menampilkan pratinjau media.", false); }
        }
    }

    public void detachPreview() {
        previewView = null;
        if (streamer != null && streamer.isStreaming()) {
            try { streamer.replaceView(this); }
            catch (Exception e) { publishStatus("Pratinjau dilepas; siaran tetap berjalan.", true); }
        }
        if (fileStreamer != null && fileStreamer.isStreaming()) {
            try { fileStreamer.replaceView(this); }
            catch (Exception e) { publishStatus("Pratinjau media dilepas; siaran tetap berjalan.", true); }
        }
    }

    public void switchCamera() {
        if (streamer == null) return;
        try { streamer.switchCamera(); }
        catch (Exception e) { publishStatus("Tidak dapat mengganti kamera: " + safeMessage(e), false); }
    }

    public boolean isStreaming() {
        return (streamer != null && streamer.isStreaming()) ||
            (fileStreamer != null && fileStreamer.isStreaming());
    }

    public void setStatusListener(StatusListener statusListener) {
        listener = statusListener;
        if (listener != null) listener.onStatus(lastStatus, lastStatusGood);
    }

    public void stopStreaming() {
        stopEncoderOnly();
        publishStatus("Semua siaran dihentikan.", true);
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
        else stopForeground(true);
        stopSelf();
    }

    private void stopEncoderOnly() {
        if (fileStreamer != null) {
            try {
                for (int i = 0; i < urls.size(); i++) fileStreamer.stopStream(MultiType.RTMP, i);
                if (fileStreamer.isStreaming()) fileStreamer.stopStream();
            } catch (Exception ignored) { }
            fileStreamer = null;
        }
        if (streamer != null) {
            try {
                for (int i = 0; i < urls.size(); i++) streamer.stopStream(MultiType.RTMP, i);
                if (streamer.isStreaming()) streamer.stopStream();
            } catch (Exception ignored) { }
            streamer = null;
        }
    }

    private void startForegroundNotification() {
        Notification notification = buildNotification();
        if (Build.VERSION.SDK_INT >= 29) {
            int foregroundType = (videoUri != null && !videoUri.isEmpty())
                ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                : ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA | ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
            startForeground(NOTIFICATION_ID, notification, foregroundType);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private Notification buildNotification() {
        Intent stopIntent = new Intent(this, RtmpBroadcastService.class).setAction(ACTION_STOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent stop = PendingIntent.getService(this, 72, stopIntent, flags);
        // Never put RTMP URLs or Stream Keys in notification intents.
        Intent openIntent = new Intent(this, MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent open = PendingIntent.getActivity(this, 71, openIntent, flags);
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return builder.setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("MULTI LIVE STUDIO")
            .setContentText(lastStatus)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Hentikan siaran", stop).build())
            .build();
    }

    private void publishStatus(String message, boolean good) {
        lastStatus = message;
        lastStatusGood = good;
        if (listener != null) listener.onStatus(message, good);
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            try { manager.notify(NOTIFICATION_ID, buildNotification()); } catch (Exception ignored) { }
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Siaran RTMP", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Status dan kontrol siaran kamera/mikrofon Multi Live Studio");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    private String safeMessage(Exception e) {
        // Exception messages from networking/encoder libraries may contain a full RTMP
        // endpoint, including a Stream Key. Never surface raw exception text to users.
        return e == null ? "Kesalahan tidak diketahui" : e.getClass().getSimpleName();
    }

    @Override public IBinder onBind(Intent intent) { return binder; }

    @Override public void onDestroy() {
        stopEncoderOnly();
        super.onDestroy();
    }
}
