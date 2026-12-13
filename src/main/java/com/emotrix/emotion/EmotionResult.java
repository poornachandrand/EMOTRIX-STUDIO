package com.emotrix.emotion;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Fusion output. label is empty when evidence is insufficient: the engine never forces a classification. */
public record EmotionResult(
        Optional<EmotionLabel> label,
        double confidence,
        double uncertainty,
        boolean userCorrected,
        List<ModalitySignal> usedSignals,
        Set<Modality> missingModalities,
        List<String> supporting,
        List<String> conflicts,
        List<String> uncertainSignals,
        List<String> notes) {
}
