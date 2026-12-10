package com.multilivestudio.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.Handler;
import android.os.Looper;
import com.pedro.common.ConnectChecker;
import com.pedro.encoder.input.video.CameraHelper;
import com.pedro.library.multiple.MultiCamera2;
import com.pedro.library.multiple.MultiType;
import com.pedro.library.view.OpenGlView;
import java.util.ArrayList;

public class RtmpBroadcastService extends Service {
    public static final String ACTION_START = "com.multilivestudio.app.RTMP_START";
    public static final String ACTION_STOP = "com.multilivestudio.app.RTMP_STOP";
    public static final String EXTRA_URLS = "rtmp_urls";
    public static final String EXTRA_LABELS = "rtmp_labels";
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
    private ArrayList<String> urls = new ArrayList<>();
    private ArrayList<String> labels = new ArrayList<>();
    private OpenGlView previewView;
    private StatusListener listener;
    private String lastStatus = "Siaran belum dimulai";
    private boolean lastStatusGood = false;
    private final Handler reconnectHandler = new Handler(Looper.getMainLooper());
    private int[] reconnectAttempts = new int[0];
    private Runnable[] reconnectTasks = new Runnable[0];
    private int streamGeneration = 0;
    private static final int MAX_RECONNECT_ATTEMPTS = 6;

    private void cancelReconnects() {
        for (Runnable task : reconnectTasks) {
            if (task != null) reconnectHandler.removeCallbacks(task);
        }
        reconnectTasks = new Runnable[0];
        reconnectAttempts = new int[0];
    }

    private void scheduleReconnect(int index, int generation) {
        if (generation != streamGeneration || streamer == null || index < 0 || index >= urls.size()) return;
        if (reconnectTasks.length != urls.size()) {
            reconnectTasks = new Runnable[urls.size()];
            reconnectAttempts = new int[urls.size()];
        }
        if (reconnectTasks[index] != null) reconnectHandler.removeCallbacks(reconnectTasks[index]);
        int attempt = reconnectAttempts[index];
        if (attempt >= MAX_RECONNECT_ATTEMPTS) {
            publishStatus(label(index) + ": gagal tersambung setelah beberapa percobaan. Periksa jaringan atau Stream Key.", false);
            return;
        }
        long delaySeconds = Math.min(60L, 2L << attempt);
        reconnectAttempts[index] = attempt + 1;
        publishStatus(label(index) + ": koneksi terputus; mencoba ulang dalam " + delaySeconds + " detik (" + (attempt + 1) + "/" + MAX_RECONNECT_ATTEMPTS + ").", false);
        Runnable task = () -> {
            if (generation != streamGeneration || streamer == null || index >= urls.size()) return;
            try {
                streamer.startStream(MultiType.RTMP, index, urls.get(index));
            } catch (Exception e) {
                publishStatus(label(index) + ": percobaan sambung ulang gagal (" + safeMessage(e) + ").", false);
                scheduleReconnect(index, generation);
            }
        };
        reconnectTasks[index] = task;
        reconnectHandler.postDelayed(task, delaySeconds * 1000L);
    }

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
        streamGeneration++;
        cancelReconnects();
        stopEncoderOnly();
        urls = new ArrayList<>(newUrls);
        labels = new ArrayList<>(newLabels);
        startForegroundNotification();
        try {
            reconnectAttempts = new int[urls.size()];
            reconnectTasks = new Runnable[urls.size()];
            final int generation = streamGeneration;
            ConnectChecker[] checkers = new ConnectChecker[urls.size()];
            for (int i = 0; i < checkers.length; i++) checkers[i] = createChecker(i, generation);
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

    private ConnectChecker createChecker(int index, int generation) {
        return new ConnectChecker() {
            @Override public void onConnectionStarted(String url) { publishStatus(label(index) + ": menghubungkan...", false); }
            @Override public void onConnectionSuccess() {
                if (generation != streamGeneration) return;
                if (index < reconnectAttempts.length) reconnectAttempts[index] = 0;
                if (index < reconnectTasks.length && reconnectTasks[index] != null) {
                    reconnectHandler.removeCallbacks(reconnectTasks[index]);
                    reconnectTasks[index] = null;
                }
                publishStatus(label(index) + ": TERHUBUNG", true);
            }
            @Override public void onConnectionFailed(String reason) {
                if (generation != streamGeneration) return;
                scheduleReconnect(index, generation);
            }
            @Override public void onDisconnect() {
                if (generation != streamGeneration) return;
                scheduleReconnect(index, generation);
            }
            @Override public void onAuthError() { publishStatus(label(index) + ": Stream Key ditolak", false); }
            @Override public void onAuthSuccess() { publishStatus(label(index) + ": autentikasi berhasil", true); }
        };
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
    }

    public void detachPreview() {
        previewView = null;
        if (streamer != null && streamer.isStreaming()) {
            try { streamer.replaceView(this); }
            catch (Exception e) { publishStatus("Pratinjau dilepas; siaran tetap berjalan.", true); }
        }
    }

    public void switchCamera() {
        if (streamer == null) return;
        try { streamer.switchCamera(); }
        catch (Exception e) { publishStatus("Tidak dapat mengganti kamera: " + safeMessage(e), false); }
    }

    public boolean isStreaming() {
        return streamer != null && streamer.isStreaming();
    }

    public void setStatusListener(StatusListener statusListener) {
        listener = statusListener;
        if (listener != null) listener.onStatus(lastStatus, lastStatusGood);
    }

    public void stopStreaming() {
        streamGeneration++;
        cancelReconnects();
        stopEncoderOnly();
        publishStatus("Semua siaran dihentikan.", true);
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
        else stopForeground(true);
        stopSelf();
    }

    private void stopEncoderOnly() {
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
            startForeground(NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA | ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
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
