package com.emotrix.emotion;

import java.util.Objects;

/** One normalized observation from one modality. Confidence is in [0,1]. */
public record ModalitySignal(Modality modality, EmotionLabel label, double confidence, String evidence) {
    public ModalitySignal {
        Objects.requireNonNull(modality, "modality");
        Objects.requireNonNull(label, "label");
        if (Double.isNaN(confidence) || confidence < 0 || confidence > 1)
            throw new IllegalArgumentException("confidence must be within [0,1]");
        evidence = evidence == null ? "" : evidence;
    }
}
