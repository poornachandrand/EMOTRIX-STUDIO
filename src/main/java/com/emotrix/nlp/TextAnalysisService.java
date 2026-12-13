package com.emotrix.nlp;

import com.emotrix.emotion.Modality;
import com.emotrix.emotion.ModalitySignal;
import java.util.Optional;

public final class TextAnalysisService {
    private final SentimentAnalyzer analyzer;

    public TextAnalysisService(SentimentAnalyzer analyzer) { this.analyzer = analyzer; }

    public TextAnalysisResult analyze(String text) { return analyzer.analyze(text); }

    /** Produces a fusion signal only when the text gives a usable hint. */
    public Optional<ModalitySignal> toSignal(TextAnalysisResult r) {
        return r.hint().filter(h -> r.confidence() > 0)
                .map(h -> new ModalitySignal(Modality.TEXT, h, r.confidence(),
                        "matched wording: " + String.join(", ", r.matchedTerms())));
    }
}
