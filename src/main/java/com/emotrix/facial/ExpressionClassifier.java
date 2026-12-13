package com.emotrix.facial;

import java.util.Optional;

/** Classifies a 64x64 grayscale face crop (values 0-255, row-major). Empty when no model is available. */
public interface ExpressionClassifier {
    boolean available();
    String statusMessage();
    Optional<ExpressionResult> classify(float[] gray64x64);
}
