package com.emotrix.voice;

/** Acoustic measurements actually computed from the audio. Pitch fields are NaN when not reliably estimated. */
public record VoiceFeatures(double durationSec, double meanRms, double meanDb, double voicedFraction,
                            int pauseCount, double totalPauseSec, double medianPitchHz, double pitchStdHz,
                            double energyPeaksPerSec) {
    public static final String DISCLAIMER =
            "Voice analysis estimates acoustic patterns and does not establish a person's actual emotions or mental health.";
}
