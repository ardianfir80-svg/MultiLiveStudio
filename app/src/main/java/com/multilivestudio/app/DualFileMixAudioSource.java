package com.multilivestudio.app;

import android.content.Context;
import android.net.Uri;
import com.pedro.encoder.Frame;
import com.pedro.encoder.input.audio.GetMicrophoneData;
import com.pedro.encoder.input.sources.audio.AudioFileSource;
import com.pedro.encoder.input.sources.audio.AudioSource;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;

/**
 * Mixes the original audio track from the selected video with a separate music file.
 * Both decoders must expose the same PCM sample rate and channel layout.
 */
public final class DualFileMixAudioSource extends AudioSource {
    private final AudioSource videoAudio;
    private final AudioSource musicAudio;
    private final ArrayBlockingQueue<Frame> videoFrames = new ArrayBlockingQueue<>(12);
    private final ArrayBlockingQueue<Frame> musicFrames = new ArrayBlockingQueue<>(12);
    private volatile boolean running;
    private final boolean hasEmbeddedAudio;
    private boolean stereo;
    private volatile float videoGain = 1.0f;
    private volatile float musicGain = 0.8f;
    private Thread mixerThread;
    private GetMicrophoneData output;

    public DualFileMixAudioSource(Context context, Uri videoUri, Uri musicUri, boolean videoHasAudio) {
        hasEmbeddedAudio = videoHasAudio;
        Function1<Boolean, Unit> loopCallback = isLoop -> Unit.INSTANCE;
        videoAudio = videoHasAudio
            ? new AudioFileSource(context, videoUri, true, loopCallback)
            : null;
        musicAudio = new AudioFileSource(context, musicUri, true, loopCallback);
    }

    public void setVolumes(int videoPercent, int musicPercent) {
        videoGain = Math.max(0f, Math.min(1f, videoPercent / 100f));
        musicGain = Math.max(0f, Math.min(1f, musicPercent / 100f));
    }

    @Override protected boolean create(int sampleRate, boolean isStereo, boolean echoCanceler, boolean noiseSuppressor) {
        this.stereo = isStereo;
        boolean videoReady = !hasEmbeddedAudio || videoAudio.init(sampleRate, isStereo, false, false);
        boolean musicReady = musicAudio.init(sampleRate, isStereo, false, false);
        return videoReady && musicReady;
    }

    @Override public synchronized void start(GetMicrophoneData output) {
        this.output = output;
        if (running) return;
        videoFrames.clear();
        musicFrames.clear();
        running = true;
        if (hasEmbeddedAudio) videoAudio.start(frame -> offerLatest(videoFrames, frame));
        musicAudio.start(frame -> offerLatest(musicFrames, frame));
        mixerThread = new Thread(this::mixLoop, "TikTokPcmMixer");
        mixerThread.start();
    }

    private void offerLatest(ArrayBlockingQueue<Frame> queue, Frame frame) {
        if (!queue.offer(frame)) {
            queue.poll();
            queue.offer(frame);
        }
    }

    private void mixLoop() {
        while (running) {
            try {
                if (!hasEmbeddedAudio) {
                    Frame musicOnly = musicFrames.poll(100, TimeUnit.MILLISECONDS);
                    if (musicOnly != null && output != null) output.inputPCMData(scaleFrame(musicOnly, 0f, musicGain));
                    continue;
                }
                Frame video = videoFrames.poll(100, TimeUnit.MILLISECONDS);
                Frame music = musicFrames.poll(100, TimeUnit.MILLISECONDS);
                if (video == null && music == null) continue;

                // Keep the two decoded tracks close in media time. Drop stale frames rather
                // than combining unrelated moments when one decoder falls behind.
                if (video != null && music != null) {
                    long delta = video.getTimeStamp() - music.getTimeStamp();
                    if (hasEmbeddedAudio && delta > 100000L) { offerLatest(videoFrames, video); continue; }
                    if (hasEmbeddedAudio && delta < -100000L) { offerLatest(musicFrames, music); continue; }
                }
                outputFrame(video, music);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception ignored) {
                // A malformed/late PCM packet must not crash the Android foreground service.
            }
        }
    }

    private void outputFrame(Frame video, Frame music) {
        GetMicrophoneData target = output;
        if (target == null) return;
        if (video == null) {
            target.inputPCMData(scaleFrame(music, 0f, musicGain));
            return;
        }
        if (music == null) {
            target.inputPCMData(scaleFrame(video, videoGain, 0f));
            return;
        }
        int samples = Math.min(video.getSize(), music.getSize()) / 2;
        samples -= samples % (stereo ? 2 : 1);
        if (samples <= 0) return;
        byte[] mixed = new byte[samples * 2];
        byte[] a = video.getBuffer();
        byte[] b = music.getBuffer();
        int ai = video.getOffset();
        int bi = music.getOffset();
        float vg = videoGain;
        float mg = musicGain;
        for (int i = 0; i < samples; i++) {
            int av = (short) ((a[ai + i * 2] & 0xff) | (a[ai + i * 2 + 1] << 8));
            int bv = (short) ((b[bi + i * 2] & 0xff) | (b[bi + i * 2 + 1] << 8));
            float sum = av * vg + bv * mg;
            float magnitude = Math.abs(sum);
            // Soft-knee limiter keeps two loud sources from producing harsh clipped peaks.
            if (magnitude > 28000f) {
                float excess = magnitude - 28000f;
                magnitude = 28000f + excess / (1f + excess / 5000f);
            }
            int value = Math.round(Math.copySign(Math.min(32767f, magnitude), sum));
            mixed[i * 2] = (byte) (value & 0xff);
            mixed[i * 2 + 1] = (byte) ((value >> 8) & 0xff);
        }
        long timestamp = Math.max(video.getTimeStamp(), music.getTimeStamp());
        target.inputPCMData(new Frame(mixed, 0, mixed.length, timestamp));
    }

    private Frame scaleFrame(Frame frame, float firstGain, float secondGain) {
        float gain = firstGain + secondGain;
        byte[] source = frame.getBuffer();
        byte[] result = new byte[frame.getSize()];
        int offset = frame.getOffset();
        int count = frame.getSize() / 2;
        for (int i = 0; i < count; i++) {
            int value = (short) ((source[offset + i * 2] & 0xff) | (source[offset + i * 2 + 1] << 8));
            value = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(value * gain)));
            result[i * 2] = (byte) (value & 0xff);
            result[i * 2 + 1] = (byte) ((value >> 8) & 0xff);
        }
        return new Frame(result, 0, result.length, frame.getTimeStamp());
    }

    @Override public synchronized void stop() {
        running = false;
        if (mixerThread != null) {
            mixerThread.interrupt();
            try { mixerThread.join(500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            mixerThread = null;
        }
        if (videoAudio != null) videoAudio.stop();
        musicAudio.stop();
        videoFrames.clear();
        musicFrames.clear();
        output = null;
    }

    @Override public boolean isRunning() { return running; }

    @Override public void release() {
        stop();
        if (videoAudio != null) videoAudio.release();
        musicAudio.release();
    }
}
