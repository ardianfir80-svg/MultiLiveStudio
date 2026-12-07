package com.multilivestudio.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class PcmAudioMixerTest {

    @Test public void mixesTwoSourcesWithIndependentGain() {
        byte[] mixed = PcmAudioMixer.mixPcm16Le(
            pcm(10000), pcm(6000), 2, 0.5f, 0.25f, false, false);
        assertEquals(6500, sample(mixed, 0));
    }

    @Test public void sourceAndMusicCanBeMutedIndependently() {
        assertEquals(6000, sample(PcmAudioMixer.mixPcm16Le(
            pcm(10000), pcm(6000), 2, 1f, 1f, true, false), 0));
        assertEquals(10000, sample(PcmAudioMixer.mixPcm16Le(
            pcm(10000), pcm(6000), 2, 1f, 1f, false, true), 0));
        assertEquals(0, sample(PcmAudioMixer.mixPcm16Le(
            pcm(10000), pcm(6000), 2, 1f, 1f, true, true), 0));
    }

    @Test public void saturatesPositiveAndNegativeOverflow() {
        assertEquals(Short.MAX_VALUE, sample(PcmAudioMixer.mixPcm16Le(
            pcm(30000), pcm(30000), 2, 1f, 1f, false, false), 0));
        assertEquals(Short.MIN_VALUE, sample(PcmAudioMixer.mixPcm16Le(
            pcm(-30000), pcm(-30000), 2, 1f, 1f, false, false), 0));
    }

    @Test public void missingOrShortInputIsSilence() {
        byte[] mixed = PcmAudioMixer.mixPcm16Le(pcm(1200), new byte[0], 4,
            1f, 1f, false, false);
        assertEquals(1200, sample(mixed, 0));
        assertEquals(0, sample(mixed, 2));
    }

    @Test public void rejectsInvalidGainAndOddOutputSize() {
        assertThrows(IllegalArgumentException.class, () ->
            PcmAudioMixer.mixPcm16Le(pcm(1), pcm(1), 2, 1.1f, 1f, false, false));
        assertThrows(IllegalArgumentException.class, () ->
            PcmAudioMixer.mixPcm16Le(pcm(1), pcm(1), 1, 1f, 1f, false, false));
    }

    private static byte[] pcm(int sample) {
        short value = (short) sample;
        return new byte[] {(byte) (value & 0xFF), (byte) ((value >>> 8) & 0xFF)};
    }

    private static int sample(byte[] pcm, int offset) {
        return (short) ((pcm[offset] & 0xFF) | (pcm[offset + 1] << 8));
    }
}
