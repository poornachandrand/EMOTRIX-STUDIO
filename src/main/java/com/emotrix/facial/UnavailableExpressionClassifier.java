package com.emotrix.facial;

import java.util.Optional;

/** Used when no pretrained model file is present. Never invents a prediction. */
public final class UnavailableExpressionClassifier implements ExpressionClassifier {
    private final String reason;
    public UnavailableExpressionClassifier(String reason) { this.reason = reason; }
    @Override public boolean available() { return false; }
    @Override public String statusMessage() {
        return "Expression model not loaded (" + reason + "). Only face detection is active.";
    }
    @Override public Optional<ExpressionResult> classify(float[] g) { return Optional.empty(); }
}
