package com.emotrix.behavioral;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;

class BehavioralPatternEngineTest {
    private final BehavioralPatternEngine engine = new BehavioralPatternEngine();

    private List<DailyRecord> twoWeeks() {
        List<DailyRecord> l = new ArrayList<>();
        LocalDate d0 = LocalDate.of(2026, 11, 1);
        for (int i = 0; i < 14; i++) {
            boolean late = i >= 7;
            l.add(new DailyRecord(d0.plusDays(i), late ? 4.0 : 7.0, late ? 5.0 : 7.5, late ? 6.0 : 3.0,
                    late && i % 2 == 0, late ? 0 : 3, !late, late ? 3.0 : 7.0));
        }
        return l;
    }

    @Test void findsDecliningMoodAndReducedSleep() {
        Set<String> names = new HashSet<>();
        engine.detect(twoWeeks()).forEach(p -> names.add(p.name()));
        assertTrue(names.contains("Declining self-reported mood"));
        assertTrue(names.contains("Reduced sleep"));
        assertTrue(names.contains("Increased academic workload"));
    }
    @Test void tooLittleDataGivesNoPatterns() { assertTrue(engine.detect(twoWeeks().subList(0, 3)).isEmpty()); }
    @Test void everyPatternCarriesACausalityCaveat() { engine.detect(twoWeeks()).forEach(p -> assertTrue(p.caveat().contains("not proof"))); }
}
