package com.emotrix.nlp;

import static org.junit.jupiter.api.Assertions.*;

import com.emotrix.emotion.EmotionLabel;
import com.emotrix.safety.StudentSafetySupportService;
import org.junit.jupiter.api.Test;

class TextAndSafetyTest {
    private final SentimentAnalyzer analyzer = new SentimentAnalyzer();
    private final StudentSafetySupportService safety = StudentSafetySupportService.withIndiaDefaults();

    @Test void detectsStressHint() {
        var r = analyzer.analyze("I am very stressed because my exams are next week");
        assertEquals(EmotionLabel.STRESSED, r.hint().orElseThrow());
        assertTrue(r.polarity() < 0);
    }
    @Test void handlesNegation() { assertTrue(analyzer.analyze("I am not happy").polarity() < 0); }
    @Test void emptyTextHasZeroConfidence() { assertEquals(0.0, analyzer.analyze("").confidence()); }
    @Test void safetyTriggersOnSelfHarmPhrases() {
        var a = safety.assess("I want to end my life");
        assertTrue(a.concern());
        assertFalse(a.resources().isEmpty());
    }
    @Test void safetyIgnoresFigurativeSpeech() { assertFalse(safety.assess("this schedule is killing my free time").concern()); }
}
