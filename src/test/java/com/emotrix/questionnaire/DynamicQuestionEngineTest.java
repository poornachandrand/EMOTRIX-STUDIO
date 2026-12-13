package com.emotrix.questionnaire;

import static org.junit.jupiter.api.Assertions.*;

import com.emotrix.problem.ProblemCategory;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DynamicQuestionEngineTest {
    private final DynamicQuestionEngine engine = new DynamicQuestionEngine(new QuestionBankService());

    @Test void yesToExamWorryInsertsSubjectCountNext() {
        var s = engine.start(ProblemCategory.ACADEMIC_PRESSURE);
        assertEquals("acad.exams", engine.next(s).orElseThrow().id());
        engine.answer(s, "yes");
        assertEquals("acad.subjects", engine.next(s).orElseThrow().id());
    }
    @Test void invalidAnswerIsRejectedAndQuestionStays() {
        var s = engine.start(ProblemCategory.ACADEMIC_PRESSURE);
        engine.next(s); engine.answer(s, "yes"); engine.next(s);
        assertThrows(IllegalArgumentException.class, () -> engine.answer(s, "many"));
        assertEquals("acad.subjects", engine.next(s).orElseThrow().id());
    }
    @Test void neverRepeatsAndCanBeSkippedToCompletion() {
        var s = engine.start(ProblemCategory.SLEEP_PROBLEMS);
        Set<String> seen = new HashSet<>();
        while (engine.next(s).isPresent()) { assertTrue(seen.add(engine.next(s).get().id())); engine.skip(s); }
        assertTrue(engine.isComplete(s));
        assertEquals(seen.size(), s.skipped().size());
    }
    @Test void lowSleepTriggersFollowUp() {
        var s = engine.start(ProblemCategory.SLEEP_PROBLEMS);
        engine.next(s); engine.answer(s, "4");
        assertEquals("sleep.keepsup", engine.next(s).orElseThrow().id());
    }
}
