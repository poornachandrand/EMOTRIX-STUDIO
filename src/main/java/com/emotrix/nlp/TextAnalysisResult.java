package com.emotrix.nlp;

import com.emotrix.emotion.EmotionLabel;
import java.util.List;
import java.util.Optional;

public record TextAnalysisResult(double polarity, double confidence, Optional<EmotionLabel> hint,
                                 List<String> matchedTerms, int tokenCount, String method, String caveat) {
}
