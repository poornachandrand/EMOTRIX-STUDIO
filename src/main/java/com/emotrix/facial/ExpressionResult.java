package com.emotrix.facial;

import java.util.Map;

public record ExpressionResult(String topLabel, double confidence, Map<String, Double> allScores) {
    public static final String DISCLAIMER =
            "Facial expression analysis estimates visible expressions. It cannot reliably determine a person's actual emotional state.";
}
