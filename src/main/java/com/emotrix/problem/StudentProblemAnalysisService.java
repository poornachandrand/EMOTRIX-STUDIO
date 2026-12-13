package com.emotrix.problem;

import com.emotrix.questionnaire.DynamicQuestionEngine;
import com.emotrix.questionnaire.Question;
import java.util.*;

/** Keyword-based problem classification (rule-based baseline) and structured summaries. */
public final class StudentProblemAnalysisService {

    public record ProblemSummary(ProblemCategory category, Map<String, String> answers,
                                 List<String> skippedQuestions, List<String> keyFacts, String method) {
    }

    public List<CategoryMatch> classify(String description) {
        if (description == null || description.isBlank()) return List.of();
        String t = description.toLowerCase().replace('\u2019', '\'');
        List<CategoryMatch> out = new ArrayList<>();
        for (ProblemCategory c : ProblemCategory.values()) {
            if (c == ProblemCategory.OTHER) continue;
            List<String> hit = new ArrayList<>();
            for (String k : c.keywords()) if (t.contains(k)) hit.add(k);
            if (!hit.isEmpty()) out.add(new CategoryMatch(c, hit.size(), hit));
        }
        out.sort(Comparator.comparingInt(CategoryMatch::hits).reversed());
        return out;
    }

    public ProblemSummary summarize(DynamicQuestionEngine.Session s) {
        List<String> facts = new ArrayList<>();
        for (var e : s.answers().entrySet()) {
            Question q = s.questionById(e.getKey());
            if (q != null) facts.add(q.text() + " -> " + e.getValue());
        }
        List<String> skipped = new ArrayList<>();
        for (String id : s.skipped()) {
            Question q = s.questionById(id);
            if (q != null) skipped.add(q.text());
        }
        return new ProblemSummary(s.category(), new LinkedHashMap<>(s.answers()), skipped, facts,
                "Keyword classification and adaptive questions (rule-based, not an LLM)");
    }
}
