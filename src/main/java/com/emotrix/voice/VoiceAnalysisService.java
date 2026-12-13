package com.emotrix.voice;

/**
 * Describes measured acoustic features. No pretrained vocal-emotion model is bundled, so this service
 * deliberately returns NO emotion label; fabricating one would be dishonest.
 */
public final class VoiceAnalysisService {
    /** Below this level (dB re full scale) the signal is too weak to analyse at all. */
    private static final double NO_SIGNAL_DB = -55.0;
    /** Below this level the numbers are shown with a "very quiet" warning. */
    private static final double QUIET_DB = -35.0;

    private final AudioFeatureExtractor extractor = new AudioFeatureExtractor();

    public VoiceFeatures analyze(byte[] pcm, float sampleRate) { return extractor.extract(pcm, sampleRate); }

    /** Describes features when the original loudness and any gain applied are unknown. */
    public String describe(VoiceFeatures f) { return describe(f, f.meanDb(), 1.0); }

    /**
     * @param recordedDb loudness of the recording as captured, before any gain (dB re full scale)
     * @param gain       gain applied before analysis (1.0 = none)
     */
    public String describe(VoiceFeatures f, double recordedDb, double gain) {
        StringBuilder sb = new StringBuilder();
        boolean finite = !Double.isNaN(recordedDb) && !Double.isInfinite(recordedDb);

        if (!finite || recordedDb < NO_SIGNAL_DB) {
            sb.append("Signal too quiet: the microphone captured almost no sound, so no reliable analysis is possible.\n");
            sb.append("Try: speak closer to the microphone, raise Microphone Boost (Control Panel > Sound > Recording >\n");
            sb.append("Microphone Array > Properties > Levels), check that the right microphone is the default, or use a headset.\n\n");
            sb.append(VoiceFeatures.DISCLAIMER);
            return sb.toString();
        }

        if (recordedDb < QUIET_DB) {
            sb.append("Signal very quiet: the numbers below are less reliable than usual.\n");
            if (gain > 1.0) {
                sb.append(String.format("The recording was amplified about %.0fx before analysis, which also boosts background noise.%n", gain));
            }
            sb.append("For better results, speak closer to the microphone, raise Microphone Boost, or use a headset.\n\n");
        }

        sb.append(String.format("Duration: %.1f s%n", f.durationSec()));
        sb.append(String.format("Speech activity: %.0f%% of the recording%n", f.voicedFraction() * 100));
        sb.append(String.format("Average loudness (as recorded): %.1f dB (relative to full scale)%n", recordedDb));
        sb.append(String.format("Pauses over 0.3 s: %d (total %.1f s)%n", f.pauseCount(), f.totalPauseSec()));
        sb.append(Double.isNaN(f.medianPitchHz()) ? "Pitch: not reliably detected\n"
                : String.format("Median pitch: %.0f Hz (variation %.0f Hz)%n", f.medianPitchHz(), f.pitchStdHz()));
        sb.append(String.format("Speech rhythm proxy: %.1f energy peaks per second (not a words-per-minute measure)%n", f.energyPeaksPerSec()));
        sb.append("Emotion estimate: not provided. EMOTRIX does not guess emotions from voice; it only reports the measurements above.\n");
        sb.append(VoiceFeatures.DISCLAIMER);
        return sb.toString();
    }
}
