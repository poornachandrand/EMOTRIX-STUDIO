package com.emotrix.emotion;

import java.util.ArrayList;
import java.util.List;

/** Turns an EmotionResult into plain-language reasoning. No bare scores are shown. */
public final class ExplainabilityEngine {

    public record Explanation(List<String> used, List<String> unavailable, List<String> influenced,
                              List<String> uncertain, List<String> recommendationReasons,
                              List<String> studentCanCorrect, List<String> cannotDetermine) {
        public String toText() {
            StringBuilder sb = new StringBuilder();
            section(sb, "Information used", used);
            section(sb, "Not available", unavailable);
            section(sb, "What influenced this", influenced);
            section(sb, "What is uncertain", uncertain);
            section(sb, "Why these suggestions", recommendationReasons);
            section(sb, "What you can correct", studentCanCorrect);
            section(sb, "What EMOTRIX cannot determine", cannotDetermine);
            return sb.toString();
        }
        private static void section(StringBuilder sb, String title, List<String> items) {
            if (items.isEmpty()) return;
            sb.append(title).append(":\n");
            items.forEach(i -> sb.append("  - ").append(i).append('\n'));
        }
    }

    public Explanation explain(EmotionResult r, List<String> recommendationReasons) {
        List<String> used = new ArrayList<>();
        r.usedSignals().forEach(s -> used.add(label(s.modality()) + (s.evidence().isBlank() ? "" : ": " + s.evidence())));
        List<String> unavailable = new ArrayList<>();
        r.missingModalities().forEach(m -> unavailable.add(label(m) + " was not provided (this is not treated as a negative sign)"));

        List<String> influenced = new ArrayList<>(r.supporting());
        influenced.addAll(r.conflicts());
        influenced.addAll(r.notes());
        if (r.label().isPresent()) {
            influenced.add(0, r.userCorrected()
                    ? "Current reading: " + r.label().get() + " (set by you)"
                    : "Current reading: " + r.label().get() + " with " + describe(r.confidence()) + " confidence");
        } else {
            influenced.add(0, "No single feeling was named because the evidence was insufficient or conflicting.");
        }

        List<String> correct = List.of(
                "You can change the feeling shown if it does not match how you feel.",
                "You can remove any camera or voice result.",
                "You can turn off any input type in Privacy Settings.");
        List<String> cannot = List.of(
                "Your actual emotional state",
                "Any medical or psychological condition",
                "The cause of how you feel; patterns shown are associations only");
        return new Explanation(used, unavailable, influenced, new ArrayList<>(r.uncertainSignals()),
                recommendationReasons == null ? List.of() : recommendationReasons, correct, cannot);
    }

    private static String describe(double c) { return c >= 0.7 ? "fairly high" : c >= 0.4 ? "moderate" : "low"; }
    private static String label(Modality m) {
        return switch (m) {
            case SELF_REPORT -> "Your self-reported mood";
            case TEXT -> "Your written text";
            case BEHAVIOR -> "Your recent habit records";
            case FACE -> "Camera expression estimate";
            case VOICE -> "Voice pattern estimate";
        };
    }
}
