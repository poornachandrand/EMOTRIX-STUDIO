package com.emotrix.emotion;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MultimodalEmotionEngineTest {
    private final MultimodalEmotionEngine engine = new MultimodalEmotionEngine();

    @Test void selfReportHasPriorityAndNeutralFaceIsOnlyUncertain() {
        var r = engine.analyze(List.of(
                new ModalitySignal(Modality.SELF_REPORT, EmotionLabel.STRESSED, 0.9, "chose stressed"),
                new ModalitySignal(Modality.FACE, EmotionLabel.NEUTRAL, 0.6, "neutral")), Optional.empty(), List.of());
        assertEquals(EmotionLabel.STRESSED, r.label().orElseThrow());
        assertFalse(r.uncertainSignals().isEmpty());
        assertTrue(r.conflicts().isEmpty());
    }

    @Test void missingModalitiesAreListedNotPenalised() {
        var r = engine.analyze(List.of(new ModalitySignal(Modality.SELF_REPORT, EmotionLabel.HAPPY, 0.9, "")), Optional.empty(), List.of());
        assertTrue(r.missingModalities().contains(Modality.FACE));
        assertTrue(r.missingModalities().contains(Modality.VOICE));
        assertEquals(EmotionLabel.HAPPY, r.label().orElseThrow());
    }

    @Test void faceAloneNeverForcesALabel() {
        var r = engine.analyze(List.of(new ModalitySignal(Modality.FACE, EmotionLabel.SAD, 1.0, "")), Optional.empty(), List.of());
        assertTrue(r.label().isEmpty());
    }

    @Test void conflictingSignalsAreReportedAndRaiseUncertainty() {
        var r = engine.analyze(List.of(
                new ModalitySignal(Modality.SELF_REPORT, EmotionLabel.HAPPY, 0.9, ""),
                new ModalitySignal(Modality.TEXT, EmotionLabel.SAD, 0.7, "sad wording")), Optional.empty(), List.of());
        assertEquals(1, r.conflicts().size());
        assertTrue(r.uncertainty() > 0.1);
    }

    @Test void studentCorrectionWins() {
        var r = engine.analyze(List.of(new ModalitySignal(Modality.SELF_REPORT, EmotionLabel.SAD, 0.9, "")),
                Optional.of(EmotionLabel.RELAXED), List.of());
        assertTrue(r.userCorrected());
        assertEquals(EmotionLabel.RELAXED, r.label().orElseThrow());
    }

    @Test void noSignalsMeansNoLabel() { assertTrue(engine.analyze(List.of(), Optional.empty(), List.of()).label().isEmpty()); }

    @Test void invalidConfidenceRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ModalitySignal(Modality.TEXT, EmotionLabel.SAD, 1.5, ""));
    }

    @Test void explanationStatesLimits() {
        var r = engine.analyze(List.of(new ModalitySignal(Modality.SELF_REPORT, EmotionLabel.STRESSED, 0.9, "")), Optional.empty(), List.of());
        String text = new ExplainabilityEngine().explain(r, List.of("because")).toText();
        assertTrue(text.contains("What EMOTRIX cannot determine"));
        assertTrue(text.contains("not provided"));
    }
}
