package com.emotrix.emotion;

import java.util.*;

/**
 * Combines self-report, text, behavior, face and voice signals.
 * Rules: self-report has priority; missing data is never a negative signal; face/voice alone can never
 * force a classification; conflicts raise uncertainty and are reported; a student correction overrides everything.
 */
public final class MultimodalEmotionEngine {
    private static final double MIN_EVIDENCE = 0.15;
    private static final double MIN_SHARE = 0.5;

    public EmotionResult analyze(List<ModalitySignal> signals, Optional<EmotionLabel> userCorrection,
                                 List<EmotionLabel> recentHistory) {
        List<ModalitySignal> in = signals == null ? List.of() : signals;
        Set<Modality> present = EnumSet.noneOf(Modality.class);
        in.forEach(s -> present.add(s.modality()));
        Set<Modality> missing = EnumSet.allOf(Modality.class);
        missing.removeAll(present);

        List<ModalitySignal> effective = new ArrayList<>();
        List<String> uncertain = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        for (ModalitySignal s : in) {
            if (s.label() == EmotionLabel.UNCERTAIN) {
                uncertain.add(s.modality() + " was inconclusive" + suffix(s.evidence()));
            } else {
                effective.add(s);
            }
        }

        List<String> supporting = new ArrayList<>();
        List<String> conflicts = new ArrayList<>();

        if (userCorrection != null && userCorrection.isPresent()) {
            notes.add("Result set by the student's own correction; automatic estimates were not used to override it.");
            return new EmotionResult(userCorrection, 1.0, 0.0, true, effective, missing,
                    supporting, conflicts, uncertain, notes);
        }

        Map<EmotionLabel, Double> score = new EnumMap<>(EmotionLabel.class);
        double total = 0;
        for (ModalitySignal s : effective) {
            double w = s.modality().weight() * s.confidence();
            score.merge(s.label(), w, Double::sum);
            total += w;
        }

        Optional<ModalitySignal> self = effective.stream().filter(s -> s.modality() == Modality.SELF_REPORT).findFirst();
        if (self.isPresent()) {
            EmotionLabel target = self.get().label();
            for (ModalitySignal s : effective) {
                if (s.modality() == Modality.SELF_REPORT) continue;
                boolean weakDevice = (s.modality() == Modality.FACE || s.modality() == Modality.VOICE)
                        && s.label() == EmotionLabel.NEUTRAL;
                if (weakDevice) {
                    uncertain.add(s.modality() + " looked neutral, which does not rule out the reported feeling"
                            + suffix(s.evidence()));
                } else if (related(target, s.label())) {
                    supporting.add(s.modality() + " is consistent with the reported feeling" + suffix(s.evidence()));
                } else if (s.confidence() >= 0.5) {
                    conflicts.add(s.modality() + " suggested " + s.label() + " rather than " + target + suffix(s.evidence()));
                } else {
                    uncertain.add(s.modality() + " weakly suggested " + s.label() + suffix(s.evidence()));
                }
            }
            double support = total == 0 ? 0 : score.getOrDefault(target, 0.0) / total;
            double conf = self.get().confidence() * (0.6 + 0.4 * support);
            double unc = Math.min(1.0, (1 - conf) + 0.1 * conflicts.size());
            notes.add("Self-reported feeling was given priority over indirect estimates.");
            addHistoryNote(target, recentHistory, notes);
            return new EmotionResult(Optional.of(target), round(conf), round(unc), false, effective, missing,
                    supporting, conflicts, uncertain, notes);
        }

        if (total < MIN_EVIDENCE) {
            notes.add("Not enough reliable evidence to name a feeling. Camera or voice alone is never enough.");
            return new EmotionResult(Optional.empty(), 0, 1.0, false, effective, missing,
                    supporting, conflicts, uncertain, notes);
        }
        EmotionLabel best = Collections.max(score.entrySet(), Map.Entry.comparingByValue()).getKey();
        double share = score.get(best) / total;
        if (share < MIN_SHARE) {
            conflicts.add("Available signals point to different feelings, so no single label was chosen.");
            notes.add("Conflicting signals; classification withheld.");
            return new EmotionResult(Optional.empty(), 0, 1.0, false, effective, missing,
                    supporting, conflicts, uncertain, notes);
        }
        for (ModalitySignal s : effective) {
            if (related(best, s.label())) supporting.add(s.modality() + " pointed toward " + s.label() + suffix(s.evidence()));
            else conflicts.add(s.modality() + " pointed toward " + s.label() + suffix(s.evidence()));
        }
        double conf = Math.min(0.8, share * Math.min(1.0, total / 0.5));
        addHistoryNote(best, recentHistory, notes);
        return new EmotionResult(Optional.of(best), round(conf), round(1 - conf), false, effective, missing,
                supporting, conflicts, uncertain, notes);
    }

    private static void addHistoryNote(EmotionLabel label, List<EmotionLabel> history, List<String> notes) {
        if (history == null || history.size() < 3) return;
        List<EmotionLabel> last = history.subList(history.size() - 3, history.size());
        if (last.stream().allMatch(l -> l == label))
            notes.add("The same feeling was also reported in the last three check-ins.");
    }

    static boolean related(EmotionLabel a, EmotionLabel b) {
        if (a == b) return true;
        Set<EmotionLabel> tense = EnumSet.of(EmotionLabel.STRESSED, EmotionLabel.ANXIOUS, EmotionLabel.OVERWHELMED, EmotionLabel.FEARFUL);
        Set<EmotionLabel> low = EnumSet.of(EmotionLabel.SAD, EmotionLabel.LONELY, EmotionLabel.UNMOTIVATED);
        Set<EmotionLabel> pos = EnumSet.of(EmotionLabel.HAPPY, EmotionLabel.RELAXED);
        return (tense.contains(a) && tense.contains(b)) || (low.contains(a) && low.contains(b)) || (pos.contains(a) && pos.contains(b));
    }

    private static String suffix(String ev) { return ev == null || ev.isBlank() ? "" : " (" + ev + ")"; }
    private static double round(double v) { return Math.round(v * 100.0) / 100.0; }
}
