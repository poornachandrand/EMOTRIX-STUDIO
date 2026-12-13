package com.emotrix.emotion;

import java.util.Optional;

public enum EmotionLabel {
    HAPPY, RELAXED, NEUTRAL, STRESSED, SAD, ANXIOUS, ANGRY, CONFUSED, LONELY,
    UNMOTIVATED, OVERWHELMED, SURPRISED, FEARFUL, UNCERTAIN;

    public static Optional<EmotionLabel> parse(String s) {
        if (s == null || s.isBlank()) return Optional.empty();
        String t = s.trim().toUpperCase().replace(' ', '_').replace('-', '_');
        if (t.equals("NOT_SURE")) return Optional.of(UNCERTAIN);
        try { return Optional.of(valueOf(t)); } catch (IllegalArgumentException e) { return Optional.empty(); }
    }
}
