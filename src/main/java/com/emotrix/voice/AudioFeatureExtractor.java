package com.emotrix.voice;

import java.util.*;

/** Pure-Java feature extraction from 16-bit little-endian mono PCM. */
public final class AudioFeatureExtractor {
    private static final double FRAME_SEC = 0.025, HOP_SEC = 0.010;
    private static final int PAUSE_FRAMES = 30; // 300 ms

    public VoiceFeatures extract(byte[] pcm, float sampleRate) {
        if (pcm == null || pcm.length < 2) throw new IllegalArgumentException("No audio data");
        int n = pcm.length / 2;
        double[] x = new double[n];
        for (int i = 0; i < n; i++) x[i] = (short) ((pcm[2 * i] & 0xFF) | (pcm[2 * i + 1] << 8)) / 32768.0;
        double duration = n / (double) sampleRate;
        if (duration < 0.5) throw new IllegalArgumentException("Audio is too short; record at least half a second.");

        int frame = (int) (FRAME_SEC * sampleRate), hop = (int) (HOP_SEC * sampleRate);
        int frames = 1 + (n - frame) / hop;
        double[] rms = new double[frames];
        for (int f = 0; f < frames; f++) {
            double s = 0; int o = f * hop;
            for (int i = 0; i < frame; i++) s += x[o + i] * x[o + i];
            rms[f] = Math.sqrt(s / frame);
        }
        double[] sorted = rms.clone(); Arrays.sort(sorted);
        double floor = sorted[(int) (0.10 * (frames - 1))];
        double max = sorted[frames - 1];
        double thr = Math.max(0.005, Math.min(3 * floor, 0.5 * max));
        boolean[] voiced = new boolean[frames];
        int voicedCount = 0; int first = -1, lastV = -1;
        double sumRms = 0;
        for (int f = 0; f < frames; f++) {
            voiced[f] = rms[f] >= thr;
            if (voiced[f]) { voicedCount++; sumRms += rms[f]; if (first < 0) first = f; lastV = f; }
        }
        if (voicedCount == 0) {
            return new VoiceFeatures(duration, 0, Double.NEGATIVE_INFINITY, 0, 0, 0, Double.NaN, Double.NaN, 0);
        }
        double meanRms = sumRms / voicedCount;

        int pauses = 0; double pauseSec = 0; int run = 0;
        for (int f = first; f <= lastV; f++) {
            if (!voiced[f]) run++;
            else { if (run >= PAUSE_FRAMES) { pauses++; pauseSec += run * HOP_SEC; } run = 0; }
        }

        // pitch by normalized autocorrelation on voiced frames (60-400 Hz)
        int win = (int) (0.04 * sampleRate);
        int minLag = (int) (sampleRate / 400), maxLag = (int) (sampleRate / 60);
        List<Double> pitches = new ArrayList<>();
        for (int f = first; f <= lastV; f += 2) {
            if (!voiced[f]) continue;
            int o = f * hop;
            if (o + win + maxLag >= n) break;
            double e0 = 0;
            for (int i = 0; i < win; i++) e0 += x[o + i] * x[o + i];
            if (e0 <= 1e-9) continue;
            double best = 0; int bestLag = -1;
            for (int lag = minLag; lag <= maxLag; lag++) {
                double c = 0, e1 = 0;
                for (int i = 0; i < win; i++) { c += x[o + i] * x[o + i + lag]; e1 += x[o + i + lag] * x[o + i + lag]; }
                double r = c / Math.sqrt(e0 * e1 + 1e-12);
                if (r > best) { best = r; bestLag = lag; }
            }
            if (best >= 0.6 && bestLag > 0) pitches.add(sampleRate / (double) bestLag);
        }
        double med = Double.NaN, sd = Double.NaN;
        if (pitches.size() >= 5) {
            Collections.sort(pitches);
            med = pitches.get(pitches.size() / 2);
            double m = pitches.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            sd = Math.sqrt(pitches.stream().mapToDouble(p -> (p - m) * (p - m)).sum() / pitches.size());
        }

        // syllable-like energy peaks on a smoothed envelope (a rate PROXY, not words per minute)
        double[] env = new double[frames];
        for (int f = 0; f < frames; f++) {
            double s = 0; int c = 0;
            for (int k = Math.max(0, f - 2); k <= Math.min(frames - 1, f + 2); k++) { s += rms[k]; c++; }
            env[f] = s / c;
        }
        int peaks = 0, lastPeak = -100;
        for (int f = 1; f < frames - 1; f++) {
            if (voiced[f] && env[f] > env[f - 1] && env[f] >= env[f + 1] && env[f] > thr * 1.2 && f - lastPeak >= 8) { peaks++; lastPeak = f; }
        }
        double mean = 20 * Math.log10(meanRms);
        return new VoiceFeatures(round(duration), round(meanRms), round(mean), round(voicedCount / (double) frames),
                pauses, round(pauseSec), med, sd, round(peaks / duration));
    }

    private static double round(double v) { return Math.round(v * 1000.0) / 1000.0; }
}
