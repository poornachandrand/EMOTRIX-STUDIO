package com.emotrix.problem;

import java.util.List;

public record CategoryMatch(ProblemCategory category, int hits, List<String> matchedKeywords) {
}
