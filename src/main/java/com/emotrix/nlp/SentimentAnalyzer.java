package com.emotrix.nlp;

import com.emotrix.emotion.EmotionLabel;
import java.util.*;

/**
 * RULE-BASED LEXICON BASELINE. This is not a trained model and not an LLM.
 * It handles simple negation and intensifiers and reports low confidence for short or sparse text.
 */
public final class SentimentAnalyzer {
    public static final String METHOD = "Rule-based lexicon baseline (not a machine-learning model)";

    private static final Set<String> POS = Set.of("happy", "good", "great", "excited", "calm", "relaxed", "proud",
            "confident", "hopeful", "better", "glad", "fine", "motivated", "enjoy", "enjoyed", "love", "grateful", "relieved");
    private static final Set<String> NEG = Set.of("sad", "bad", "terrible", "awful", "stressed", "anxious", "worried",
            "tired", "exhausted", "angry", "upset", "hopeless", "alone", "lonely", "overwhelmed", "worthless", "fail",
            "failed", "failing", "afraid", "scared", "hate", "nervous", "panic", "pressure", "confused", "lost");
    private static final Set<String> NEGATORS = Set.of("not", "no", "never", "don't", "dont", "can't", "cant",
            "isn't", "wasn't", "won't", "without", "didn't");
    private static final Set<String> INTENSIFIERS = Set.of("very", "really", "extremely", "so", "too");

    private static final Map<EmotionLabel, Set<String>> HINTS = new EnumMap<>(EmotionLabel.class);
    static {
        HINTS.put(EmotionLabel.STRESSED, Set.of("stress", "stressed", "exam", "exams", "deadline", "deadlines", "pressure", "assignment", "assignments"));
        HINTS.put(EmotionLabel.ANXIOUS, Set.of("anxious", "worried", "worry", "nervous", "panic"));
        HINTS.put(EmotionLabel.FEARFUL, Set.of("afraid", "scared", "fear"));
        HINTS.put(EmotionLabel.SAD, Set.of("sad", "cry", "crying", "unhappy", "hopeless"));
        HINTS.put(EmotionLabel.ANGRY, Set.of("angry", "furious", "annoyed", "irritated", "hate"));
        HINTS.put(EmotionLabel.LONELY, Set.of("lonely", "alone", "isolated"));
        HINTS.put(EmotionLabel.UNMOTIVATED, Set.of("unmotivated", "lazy", "procrastinate", "procrastinating", "bored"));
        HINTS.put(EmotionLabel.OVERWHELMED, Set.of("overwhelmed", "swamped", "buried"));
        HINTS.put(EmotionLabel.HAPPY, Set.of("happy", "excited", "glad", "proud", "great"));
        HINTS.put(EmotionLabel.CONFUSED, Set.of("confused", "unsure", "clueless", "lost"));
    }

    public static List<String> tokenize(String text) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        for (String t : text.toLowerCase().replace('\u2019', '\'').split("[^a-z']+")) {
            if (!t.isBlank()) out.add(t);
        }
        return out;
    }

    public TextAnalysisResult analyze(String text) {
        List<String> tokens = tokenize(text);
        double sum = 0;
        int sentimentHits = 0;
        List<String> matched = new ArrayList<>();
        Map<EmotionLabel, Integer> hintCount = new EnumMap<>(EmotionLabel.class);

        for (int i = 0; i < tokens.size(); i++) {
            String tok = tokens.get(i);
            double v = POS.contains(tok) ? 1 : NEG.contains(tok) ? -1 : 0;
            if (v != 0) {
                boolean negated = false;
                for (int k = Math.max(0, i - 3); k < i; k++) if (NEGATORS.contains(tokens.get(k))) negated = true;
                boolean boosted = i > 0 && INTENSIFIERS.contains(tokens.get(i - 1));
                if (negated) v = -v;
                if (boosted) v *= 1.5;
                sum += v;
                sentimentHits++;
                matched.add(negated ? "not " + tok : tok);
            }
            for (var e : HINTS.entrySet()) {
                if (e.getValue().contains(tok)) hintCount.merge(e.getKey(), 1, Integer::sum);
            }
        }

        double polarity = sentimentHits == 0 ? 0 : Math.max(-1, Math.min(1, sum / (1.5 * sentimentHits)));
        int hintHits = hintCount.values().stream().mapToInt(Integer::intValue).sum();
        Optional<EmotionLabel> hint = Optional.empty();
        if (!hintCount.isEmpty()) {
            int max = Collections.max(hintCount.values());
            List<EmotionLabel> top = hintCount.entrySet().stream().filter(e -> e.getValue() == max).map(Map.Entry::getKey).toList();
            if (top.size() == 1) hint = Optional.of(top.get(0));
        }
        double confidence = hint.isPresent() ? Math.min(0.7, 0.15 + 0.12 * hintHits)
                : (sentimentHits == 0 ? 0 : Math.min(0.4, 0.1 * sentimentHits));
        if (tokens.size() < 4) confidence = Math.min(confidence, 0.2);
        confidence = Math.round(confidence * 100.0) / 100.0;
        return new TextAnalysisResult(Math.round(polarity * 100.0) / 100.0, confidence, hint, matched, tokens.size(), METHOD,
                "Individual words are weak evidence. This estimate can be wrong and should be corrected by the student.");
    }
}
