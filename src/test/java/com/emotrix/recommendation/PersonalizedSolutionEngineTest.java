package com.emotrix.recommendation;

import static org.junit.jupiter.api.Assertions.*;

import com.emotrix.problem.ProblemCategory;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PersonalizedSolutionEngineTest {
    private final PersonalizedSolutionEngine engine = new PersonalizedSolutionEngine();

    @Test void everyCategoryProducesCompleteRecommendations() {
        for (ProblemCategory c : ProblemCategory.values()) {
            var recs = engine.generate(c, Map.of(), List.of());
            assertFalse(recs.isEmpty(), c.name());
            recs.forEach(r -> { assertFalse(r.steps().isEmpty()); assertTrue(r.estimatedMinutes() > 0); assertNotNull(r.priority()); });
        }
    }
    @Test void shortSleepRaisesPriority() {
        var recs = engine.generate(ProblemCategory.SLEEP_PROBLEMS, Map.of("sleep.hours", "4", "sleep.phone", "yes"), List.of());
        assertEquals(Recommendation.Priority.HIGH, recs.get(0).priority());
    }
    @Test void noRecommendationGuaranteesAnOutcome() {
        engine.generate(ProblemCategory.ACADEMIC_PRESSURE, Map.of(), List.of()).forEach(r -> assertTrue(r.expectedBenefit().contains("results vary")));
    }
    @Test void alternativeSkipsShownActions() {
        var recs = engine.generate(ProblemCategory.PROCRASTINATION, Map.of(), List.of());
        var alt = engine.alternative(recs, java.util.Set.of(recs.get(0).action()));
        assertTrue(alt.isPresent());
        assertNotEquals(recs.get(0).action(), alt.get().action());
    }
}
