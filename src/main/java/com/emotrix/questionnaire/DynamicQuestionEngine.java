package com.emotrix.questionnaire;

import com.emotrix.problem.ProblemCategory;
import java.util.*;

/**
 * Selects the next question from the student's answers: one at a time, no repeats, skips allowed,
 * follow-ups inserted at the front of the queue when an answer triggers them.
 */
public final class DynamicQuestionEngine {
    private final QuestionBankService bank;

    public DynamicQuestionEngine(QuestionBankService bank) { this.bank = bank; }

    public static final class Session {
        private final ProblemCategory category;
        private final Deque<Question> queue = new ArrayDeque<>();
        private final Set<String> asked = new HashSet<>();
        private final Map<String, String> answers = new LinkedHashMap<>();
        private final List<String> skipped = new ArrayList<>();
        private final Map<String, Question> known = new HashMap<>();
        private Question current;

        Session(ProblemCategory category) { this.category = category; }
        public ProblemCategory category() { return category; }
        public Map<String, String> answers() { return Collections.unmodifiableMap(answers); }
        public List<String> skipped() { return Collections.unmodifiableList(skipped); }
        public Question questionById(String id) { return known.get(id); }
        public Question current() { return current; }
    }

    public Session start(ProblemCategory category) {
        Session s = new Session(category);
        for (Question q : bank.forCategory(category)) { s.queue.addLast(q); s.known.put(q.id(), q); }
        return s;
    }

    public Optional<Question> next(Session s) {
        if (s.current != null) return Optional.of(s.current);
        while (!s.queue.isEmpty()) {
            Question q = s.queue.pollFirst();
            if (s.asked.add(q.id())) { s.current = q; s.known.put(q.id(), q); return Optional.of(q); }
        }
        return Optional.empty();
    }

    public void answer(Session s, String raw) {
        if (s.current == null) throw new IllegalStateException("No question is waiting for an answer");
        String v = normalize(s.current, raw);
        Question q = s.current;
        s.answers.put(q.id(), v);
        s.current = null;
        List<Question> follow = bank.followUps(q.id(), v);
        for (int i = follow.size() - 1; i >= 0; i--) {
            Question f = follow.get(i);
            if (!s.asked.contains(f.id())) { s.queue.addFirst(f); s.known.put(f.id(), f); }
        }
    }

    public void skip(Session s) {
        if (s.current == null) throw new IllegalStateException("No question to skip");
        s.skipped.add(s.current.id());
        s.current = null;
    }

    public boolean isComplete(Session s) { return s.current == null && s.queue.stream().noneMatch(q -> !s.asked.contains(q.id())); }

    static String normalize(Question q, String raw) {
        if (raw == null || raw.isBlank()) throw new IllegalArgumentException("Please answer, or skip this question.");
        String t = raw.trim();
        switch (q.type()) {
            case YES_NO -> {
                String l = t.toLowerCase();
                if (l.matches("y|yes|yeah|yep|sure|true")) return "yes";
                if (l.matches("n|no|nope|false")) return "no";
                throw new IllegalArgumentException("Please answer yes or no, or skip.");
            }
            case NUMBER -> {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("-?\\d+(\\.\\d+)?").matcher(t);
                if (!m.find()) throw new IllegalArgumentException("Please answer with a number, or skip.");
                return m.group();
            }
            case SCALE_1_10 -> {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d+").matcher(t);
                if (!m.find()) throw new IllegalArgumentException("Please answer with a number from 1 to 10, or skip.");
                int n = Integer.parseInt(m.group());
                if (n < 1 || n > 10) throw new IllegalArgumentException("Please answer with a number from 1 to 10, or skip.");
                return String.valueOf(n);
            }
            default -> { return t; }
        }
    }
}
