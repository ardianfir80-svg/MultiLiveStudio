package com.multilivestudio.app;

/**
 * Small, allocation-bounded PCM16 mixer for broadcast audio.
 *
 * Input buffers must contain signed 16-bit little-endian PCM samples with the
 * same sample rate and channel layout. A missing/short input is treated as
 * silence. The caller owns decoding, resampling, channel conversion, timing,
 * and buffering; this class only applies independent gain/mute and saturating
 * addition.
 */
public final class PcmAudioMixer {
    private PcmAudioMixer() { }

    public static byte[] mixPcm16Le(
            byte[] source,
            byte[] music,
            int outputBytes,
            float sourceGain,
            float musicGain,
            boolean sourceMuted,
            boolean musicMuted) {
        if (outputBytes < 0 || (outputBytes & 1) != 0) {
            throw new IllegalArgumentException("outputBytes must be a non-negative even number");
        }
        validateGain(sourceGain, "sourceGain");
        validateGain(musicGain, "musicGain");

        byte[] output = new byte[outputBytes];
        for (int offset = 0; offset < outputBytes; offset += 2) {
            int sourceSample = sourceMuted ? 0 : readSample(source, offset);
            int musicSample = musicMuted ? 0 : readSample(music, offset);
            int mixed = Math.round(sourceSample * sourceGain + musicSample * musicGain);
            mixed = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, mixed));
            output[offset] = (byte) (mixed & 0xFF);
            output[offset + 1] = (byte) ((mixed >>> 8) & 0xFF);
        }
        return output;
    }

    private static int readSample(byte[] pcm, int offset) {
        if (pcm == null || offset + 1 >= pcm.length) return 0;
        return (short) ((pcm[offset] & 0xFF) | (pcm[offset + 1] << 8));
    }

    private static void validateGain(float gain, String name) {
        if (Float.isNaN(gain) || Float.isInfinite(gain) || gain < 0f || gain > 1f) {
            throw new IllegalArgumentException(name + " must be between 0.0 and 1.0");
        }
    }
}
