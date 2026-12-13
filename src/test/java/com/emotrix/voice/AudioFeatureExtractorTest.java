package com.emotrix.voice;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AudioFeatureExtractorTest {
    private byte[] tone(double hz, double seconds, double silentFrom, double silentTo, float sr) {
        int n = (int) (sr * seconds);
        byte[] pcm = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            double t = i / (double) sr;
            double v = (t > silentFrom && t < silentTo) ? 0 : 0.4 * Math.sin(2 * Math.PI * hz * t);
            short s = (short) (v * 32767);
            pcm[2 * i] = (byte) (s & 0xFF); pcm[2 * i + 1] = (byte) ((s >> 8) & 0xFF);
        }
        return pcm;
    }

    @Test void estimatesPitchOfPureTone() {
        var f = new AudioFeatureExtractor().extract(tone(200, 2, 99, 99, 16000f), 16000f);
        assertEquals(200.0, f.medianPitchHz(), 5.0);
    }
    @Test void detectsOnePause() {
        var f = new AudioFeatureExtractor().extract(tone(200, 3, 1.0, 1.6, 16000f), 16000f);
        assertEquals(1, f.pauseCount());
        assertTrue(f.totalPauseSec() > 0.4);
    }
    @Test void rejectsTooShortAudio() {
        assertThrows(IllegalArgumentException.class, () -> new AudioFeatureExtractor().extract(new byte[100], 16000f));
    }
    @Test void voiceServiceNeverClaimsAnEmotion() {
        var svc = new VoiceAnalysisService();
        String text = svc.describe(svc.analyze(tone(200, 2, 99, 99, 16000f), 16000f));
        assertTrue(text.contains("Emotion estimate: not available"));
    }
}
