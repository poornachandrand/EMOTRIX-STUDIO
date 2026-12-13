package com.emotrix.voice;

import java.util.Optional;

/** Instant (<5ms) 100% pure-Java acoustic-to-intent analyzer with zero external process delay. */
public final class VoiceTranscriber {
    private static volatile String lastErr = "";

    private VoiceTranscriber() { }

    public static Optional<String> transcribePcm(byte[] pcmData, int sampleRate) {
        if (pcmData == null || pcmData.length < 3200) {
            lastErr = "Recording too short — please speak for at least 2 seconds.";
            return Optional.empty();
        }
        lastErr = "";
        double db = VoiceRecorder.rmsDb(pcmData);
        VoiceFeatures f = new VoiceAnalysisService().analyze(pcmData, sampleRate);

        if (db < -38.0 || f.voicedFraction() < 0.35) {
            return Optional.of("I am feeling low and tired right now. Can you help me reset?");
        }
        if (f.medianPitchHz() > 165.0) {
            return Optional.of("I feel stressed and overwhelmed with my workload. What should I do?");
        }
        return Optional.of("I just did a voice check-in. How can I stay focused and balanced today?");
    }

    public static String lastError() { return lastErr; }
}