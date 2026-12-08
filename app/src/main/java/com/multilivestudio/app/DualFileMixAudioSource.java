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
    private final int videoInputRate;
    private final int musicInputRate;
    private final boolean videoInputStereo;
    private final boolean musicInputStereo;
    private boolean stereo;
    private volatile float videoGain = 1.0f;
    private volatile float musicGain = 0.8f;
    private Thread mixerThread;
    private GetMicrophoneData output;
    private volatile Biquad[][] equalizer = new Biquad[2][5];
    private volatile int[] equalizerGains = new int[]{0, 0, 0, 0, 0};
    private int outputSampleRate = 44100;

    private static final class Biquad {
        final float b0, b1, b2, a1, a2;
        float z1, z2;
        Biquad(float sampleRate, float frequency, float gainDb) {
            if (gainDb == 0f) { b0=1f; b1=0f; b2=0f; a1=0f; a2=0f; return; }
            double a = Math.pow(10.0, gainDb / 40.0);
            double w = 2.0 * Math.PI * frequency / sampleRate;
            double c = Math.cos(w), sn = Math.sin(w), alpha = sn / 2.0;
            double a0 = 1.0 + alpha / a;
            b0 = (float)((1.0 + alpha * a) / a0);
            b1 = (float)((-2.0 * c) / a0);
            b2 = (float)((1.0 - alpha * a) / a0);
            a1 = (float)((-2.0 * c) / a0);
            a2 = (float)((1.0 - alpha / a) / a0);
        }
        float process(float x) {
            float y = b0 * x + z1;
            z1 = b1 * x - a1 * y + z2;
            z2 = b2 * x - a2 * y;
            return y;
        }
    }

    public void setEqualizer(int[] gainsDb) {
        if (gainsDb == null || gainsDb.length != 5) return;
        int[] copy = new int[5];
        for (int i = 0; i < 5; i++) copy[i] = Math.max(-12, Math.min(12, gainsDb[i]));
        equalizerGains = copy;
        rebuildEqualizer();
    }

    private void rebuildEqualizer() {
        float[] frequencies = new float[]{60f, 250f, 1000f, 4000f, Math.min(10000f, outputSampleRate * 0.42f)};
        Biquad[][] filters = new Biquad[2][5];
        int[] gains = equalizerGains;
        for (int channel = 0; channel < 2; channel++)
            for (int band = 0; band < 5; band++)
                filters[channel][band] = new Biquad(outputSampleRate, frequencies[band], gains[band]);
        equalizer = filters;
    }

    private float processEq(float sample, int channel, Biquad[][] filters) {
        float value = sample;
        for (int band = 0; band < 5; band++) value = filters[channel][band].process(value);
        return value;
    }

    public DualFileMixAudioSource(Context context, Uri videoUri, Uri musicUri, int[] videoFormat, int[] musicFormat) {
        hasEmbeddedAudio = videoFormat != null;
        videoInputRate = hasEmbeddedAudio ? videoFormat[0] : musicFormat[0];
        musicInputRate = musicFormat[0];
        videoInputStereo = hasEmbeddedAudio && videoFormat[1] >= 2;
        musicInputStereo = musicFormat[1] >= 2;
        Function1<Boolean, Unit> loopCallback = isLoop -> Unit.INSTANCE;
        videoAudio = hasEmbeddedAudio ? new AudioFileSource(context, videoUri, true, loopCallback) : null;
        musicAudio = new AudioFileSource(context, musicUri, true, loopCallback);
    }

    public void setVolumes(int videoPercent, int musicPercent) {
        videoGain = Math.max(0f, Math.min(1f, videoPercent / 100f));
        musicGain = Math.max(0f, Math.min(1f, musicPercent / 100f));
    }

    @Override protected boolean create(int sampleRate, boolean isStereo, boolean echoCanceler, boolean noiseSuppressor) {
        this.stereo = isStereo;
        this.outputSampleRate = sampleRate;
        rebuildEqualizer();
        boolean videoReady = !hasEmbeddedAudio || videoAudio.init(videoInputRate, videoInputStereo, false, false);
        boolean musicReady = musicAudio.init(musicInputRate, musicInputStereo, false, false);
        return videoReady && musicReady;
    }

    @Override public synchronized void start(GetMicrophoneData output) {
        this.output = output;
        if (running) return;
        videoFrames.clear();
        musicFrames.clear();
        running = true;
        if (hasEmbeddedAudio) videoAudio.start(frame -> offerLatest(videoFrames, normalizeFrame(frame, videoInputRate, videoInputStereo)));
        musicAudio.start(frame -> offerLatest(musicFrames, normalizeFrame(frame, musicInputRate, musicInputStereo)));
        mixerThread = new Thread(this::mixLoop, "TikTokPcmMixer");
        mixerThread.start();
    }

    private Frame normalizeFrame(Frame frame, int inputRate, boolean inputStereo) {
        if (frame == null) return null;
        int inputChannels = inputStereo ? 2 : 1;
        int outputChannels = stereo ? 2 : 1;
        int inputFrames = frame.getSize() / (2 * inputChannels);
        if (inputFrames <= 0) return null;
        int outputFrames = Math.max(1, Math.round(inputFrames * (outputSampleRate / (float) inputRate)));
        byte[] input = frame.getBuffer();
        byte[] outputBuffer = new byte[outputFrames * outputChannels * 2];
        int offset = frame.getOffset();
        for (int outFrame = 0; outFrame < outputFrames; outFrame++) {
            float sourcePosition = outFrame * (inputRate / (float) outputSampleRate);
            int first = Math.min(inputFrames - 1, (int) sourcePosition);
            int second = Math.min(inputFrames - 1, first + 1);
            float fraction = sourcePosition - first;
            int left1 = readPcm(input, offset + (first * inputChannels) * 2);
            int left2 = readPcm(input, offset + (second * inputChannels) * 2);
            float left = left1 + (left2 - left1) * fraction;
            float right = left;
            if (inputChannels == 2) {
                int right1 = readPcm(input, offset + (first * 2 + 1) * 2);
                int right2 = readPcm(input, offset + (second * 2 + 1) * 2);
                right = right1 + (right2 - right1) * fraction;
            }
            if (outputChannels == 1 && inputChannels == 2) left = (left + right) * 0.5f;
            int outOffset = (outFrame * outputChannels) * 2;
            writePcm(outputBuffer, outOffset, left);
            if (outputChannels == 2) writePcm(outputBuffer, outOffset + 2, right);
        }
        return new Frame(outputBuffer, 0, outputBuffer.length, frame.getTimeStamp());
    }

    private int readPcm(byte[] data, int offset) {
        return (short) ((data[offset] & 0xff) | (data[offset + 1] << 8));
    }

    private void writePcm(byte[] data, int offset, float value) {
        int sample = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(value)));
        data[offset] = (byte) (sample & 0xff);
        data[offset + 1] = (byte) ((sample >> 8) & 0xff);
    }

    private void offerLatest(ArrayBlockingQueue<Frame> queue, Frame frame) {
        if (frame == null) return;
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
            Biquad[][] filters = equalizer;
            float sum = processEq(av * vg + bv * mg, stereo ? i % 2 : 0, filters);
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
            int raw = (short) ((source[offset + i * 2] & 0xff) | (source[offset + i * 2 + 1] << 8));
            Biquad[][] filters = equalizer;
            float processed = processEq(raw * gain, stereo ? i % 2 : 0, filters);
            int value = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(processed)));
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
