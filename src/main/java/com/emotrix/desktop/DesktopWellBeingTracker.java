package com.emotrix.desktop;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Pure Java local session & multimodal fusion engine for the EMOTRIX desktop app.
 * Combines Self-Report (50%), Companion Text (20%), Face Expression (15%), and Voice Prosody (15%)
 * into a transparent Well-Being Index and exports local reports.
 */
public final class DesktopWellBeingTracker {

    public record CheckInEntry(
            String timestamp,
            String selfMood,
            int intensity,
            String textSignal,
            String faceSignal,
            String voiceSummary,
            int wellbeingScore,
            String note
    ) {}

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final List<CheckInEntry> entries = new ArrayList<>();

    private String latestSelfMood = "Neutral";
    private int latestIntensity = 5;
    private String latestTextSignal = "None yet";
    private String latestFaceSignal = "Camera idle";
    private String latestVoiceSummary = "Mic idle";
    private double latestVoiceDb = Double.NaN;
    private double latestVoiceActivity = Double.NaN;

    public DesktopWellBeingTracker() {
        // Seed initial baseline entry for current session visualization
        entries.add(new CheckInEntry(
                LocalDateTime.now().minusHours(2).format(TS),
                "Focused", 6, "Calm / Baseline", "Neutral", "-32.0 dB | 48% voiced", 74,
                "Session initialized"
        ));
    }

    public void updateSelfReport(String mood, int intensity) {
        this.latestSelfMood = (mood == null || mood.isBlank()) ? "Neutral" : mood.trim();
        this.latestIntensity = Math.max(1, Math.min(10, intensity));
    }

    public void updateTextSignal(String signal) {
        if (signal != null && !signal.isBlank()) this.latestTextSignal = signal.trim();
    }

    public void updateFaceSignal(String label) {
        if (label != null && !label.isBlank()) this.latestFaceSignal = label.trim();
    }

    public void updateVoiceMetrics(double db, double voicedFraction, double pitchHz) {
        this.latestVoiceDb = db;
        this.latestVoiceActivity = voicedFraction;
        if (Double.isNaN(pitchHz)) {
            this.latestVoiceSummary = String.format("%.1f dB | %.0f%% voiced", db, voicedFraction * 100);
        } else {
            this.latestVoiceSummary = String.format("%.1f dB | %.0f%% voiced | %.0f Hz", db, voicedFraction * 100, pitchHz);
        }
    }

    /**
     * Computes a transparent 0-100 Well-Being Index from active modalities.
     * Higher means calmer / more balanced state; lower signals elevated strain.
     */
    public int computeWellbeingIndex() {
        double selfScore = switch (latestSelfMood.toLowerCase()) {
            case "happy", "energized", "confident" -> 75 + (latestIntensity * 2.5);
            case "calm", "focused" -> 70 + (latestIntensity * 2.0);
            case "tired", "distracted" -> 62 - (latestIntensity * 2.2);
            case "stressed", "anxious", "overwhelmed" -> 60 - (latestIntensity * 3.5);
            case "sad", "low", "frustrated", "angry" -> 58 - (latestIntensity * 3.5);
            default -> 65.0;
        };
        selfScore = clamp(selfScore, 15, 98);

        double textScore = 68.0;
        String tl = latestTextSignal.toLowerCase();
        if (tl.contains("positive") || tl.contains("happy") || tl.contains("good")) textScore = 84.0;
        else if (tl.contains("stress") || tl.contains("exam") || tl.contains("anx") || tl.contains("sad") || tl.contains("tired")) textScore = 44.0;

        double faceScore = 68.0;
        String fl = latestFaceSignal.toLowerCase();
        if (fl.contains("happ") || fl.contains("joy")) faceScore = 88.0;
        else if (fl.contains("neutral")) faceScore = 72.0;
        else if (fl.contains("sad") || fl.contains("ang") || fl.contains("fear") || fl.contains("disgust")) faceScore = 42.0;

        double voiceScore = 68.0;
        if (!Double.isNaN(latestVoiceActivity)) {
            voiceScore = (latestVoiceActivity >= 0.25 && latestVoiceActivity <= 0.75) ? 76.0 : 58.0;
        }

        double fused = 0.50 * selfScore + 0.20 * textScore + 0.15 * faceScore + 0.15 * voiceScore;
        return (int) Math.round(clamp(fused, 10, 99));
    }

    public String detectModalityConflict() {
        String fl = latestFaceSignal.toLowerCase();
        String sl = latestSelfMood.toLowerCase();
        boolean positiveFace = fl.contains("happ") || fl.contains("joy");
        boolean strainedSelf = sl.contains("stress") || sl.contains("sad") || sl.contains("anx") || sl.contains("low");
        if (positiveFace && strainedSelf) {
            return "Conflict detected: Facial expression looks upbeat (" + latestFaceSignal
                    + "), while self-report indicates strain (" + latestSelfMood + "). Self-report weighted higher (50%).";
        }
        return "No modality conflict detected across active inputs.";
    }

    public CheckInEntry recordSnapshot(String note) {
        int score = computeWellbeingIndex();
        CheckInEntry entry = new CheckInEntry(
                LocalDateTime.now().format(TS),
                latestSelfMood,
                latestIntensity,
                latestTextSignal,
                latestFaceSignal,
                latestVoiceSummary,
                score,
                (note == null || note.isBlank()) ? "Manual multimodal check-in" : note.trim()
        );
        entries.add(entry);
        return entry;
    }

    public List<CheckInEntry> entries() {
        return Collections.unmodifiableList(entries);
    }

    public String latestSelfMood() { return latestSelfMood; }
    public int latestIntensity() { return latestIntensity; }
    public String latestTextSignal() { return latestTextSignal; }
    public String latestFaceSignal() { return latestFaceSignal; }
    public String latestVoiceSummary() { return latestVoiceSummary; }

    public Path exportMarkdownReport() throws IOException {
        Path out = Paths.get(System.getProperty("user.home"), "Downloads",
                "EMOTRIX_Session_Report_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".md");
        StringBuilder sb = new StringBuilder();
        sb.append("# EMOTRIX Student Well-Being Session Summary\n\n");
        sb.append("- **Generated:** ").append(LocalDateTime.now().format(TS)).append("\n");
        sb.append("- **Current Well-Being Index:** ").append(computeWellbeingIndex()).append(" / 100\n");
        sb.append("- **Modality Alignment:** ").append(detectModalityConflict()).append("\n\n");
        sb.append("> *Disclaimer: EMOTRIX estimates behavioral and acoustic patterns for student self-reflection. It is not a medical or diagnostic tool.*\n\n");
        sb.append("## Check-In Timeline\n\n");
        sb.append("| Time | Self Mood | Intensity | Companion Signal | Face Signal | Voice Summary | Score | Note |\n");
        sb.append("|---|---|---:|---|---|---|---:|---|\n");
        for (CheckInEntry e : entries) {
            sb.append("| ").append(e.timestamp()).append(" | ").append(e.selfMood()).append(" | ")
              .append(e.intensity()).append("/10 | ").append(e.textSignal()).append(" | ")
              .append(e.faceSignal()).append(" | ").append(e.voiceSummary()).append(" | ")
              .append(e.wellbeingScore()).append(" | ").append(e.note()).append(" |\n");
        }
        Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);
        return out;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
