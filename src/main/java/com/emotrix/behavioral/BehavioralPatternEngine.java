package com.emotrix.behavioral;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;

/**
 * Interpretable window comparison: the latest 7 days vs the 7 days before. Needs enough recorded days in
 * each window; otherwise no pattern is reported. Patterns are associations only and never claim a cause.
 */
public final class BehavioralPatternEngine {
    static final String CAVEAT = "This is an observation from your own records, not proof of a cause.";

    public List<BehavioralPattern> detect(List<DailyRecord> records) {
        List<BehavioralPattern> out = new ArrayList<>();
        if (records == null || records.size() < 6) return out;
        List<DailyRecord> sorted = new ArrayList<>(records);
        sorted.sort(Comparator.comparing(DailyRecord::date));
        LocalDate last = sorted.get(sorted.size() - 1).date();
        List<DailyRecord> recent = window(sorted, last.minusDays(6), last);
        List<DailyRecord> prev = window(sorted, last.minusDays(13), last.minusDays(7));

        Double m1 = avg(recent, DailyRecord::mood), m0 = avg(prev, DailyRecord::mood);
        if (m1 != null && m0 != null && m1 - m0 <= -1.0)
            out.add(p("Declining self-reported mood", "Average mood was %.1f in the latest week and %.1f the week before.", m1, m0));

        Double mo1 = avg(recent, DailyRecord::motivation), mo0 = avg(prev, DailyRecord::motivation);
        if (mo1 != null && mo0 != null && mo1 - mo0 <= -1.0)
            out.add(p("Lower self-reported motivation", "Average motivation was %.1f latest week vs %.1f before.", mo1, mo0));

        List<Double> sleep14 = values(window(sorted, last.minusDays(13), last), DailyRecord::sleepHours);
        if (sleep14.size() >= 5) {
            double sd = stdev(sleep14);
            if (sd >= 1.5) out.add(p("Irregular sleep schedule", "Sleep length varied by about %.1f hours (standard deviation) over %d recorded nights.", sd, sleep14.size()));
        }
        Double s1 = avg(recent, DailyRecord::sleepHours);
        if (s1 != null && s1 < 6.0)
            out.add(p("Reduced sleep", "Average recorded sleep in the latest week was %.1f hours.", s1));

        Double st1 = avg(recent, DailyRecord::studyHours), st0 = avg(prev, DailyRecord::studyHours);
        if (st1 != null && st0 != null && st1 >= st0 * 1.3 && st1 - st0 >= 1.0)
            out.add(p("Increased academic workload", "Average study time rose from %.1f to %.1f hours a day.", st0, st1));

        Double f1 = fraction(recent, r -> r.studyHours() == null ? null : r.studyHours() > 0);
        Double f0 = fraction(prev, r -> r.studyHours() == null ? null : r.studyHours() > 0);
        if (f1 != null && f0 != null && f0 - f1 >= 0.25)
            out.add(p("Reduced study consistency", "You studied on %.0f%% of recorded days in the latest week vs %.0f%% before.", f1 * 100, f0 * 100));

        long proc = recent.stream().filter(r -> Boolean.TRUE.equals(r.procrastinated())).count();
        if (proc >= 3) out.add(p("Repeated procrastination", "Procrastination was marked on %d of the last 7 days.", proc));

        Double b1 = avg(recent, r -> r.breaks() == null ? null : r.breaks().doubleValue());
        if (b1 != null && b1 < 1.0 && st1 != null && st1 >= 2.0)
            out.add(p("Few breaks", "About %.1f breaks a day while studying %.1f hours a day.", b1, st1));

        Double e1 = fraction(recent, r -> r.exercised()), e0 = fraction(prev, r -> r.exercised());
        if (e1 != null && e0 != null && e0 - e1 >= 0.25)
            out.add(p("Reduced physical activity", "Exercise was recorded on %.0f%% of days vs %.0f%% the week before.", e1 * 100, e0 * 100));
        return out;
    }

    private static BehavioralPattern p(String name, String fmt, Object... args) {
        return new BehavioralPattern(name, List.of(String.format(fmt, args)), CAVEAT);
    }
    private static List<DailyRecord> window(List<DailyRecord> s, LocalDate from, LocalDate to) {
        return s.stream().filter(r -> !r.date().isBefore(from) && !r.date().isAfter(to)).toList();
    }
    private static List<Double> values(List<DailyRecord> l, Function<DailyRecord, Double> f) {
        return l.stream().map(f).filter(Objects::nonNull).toList();
    }
    private static Double avg(List<DailyRecord> l, Function<DailyRecord, Double> f) {
        List<Double> v = values(l, f);
        return v.size() < 3 ? null : v.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }
    private static Double fraction(List<DailyRecord> l, Function<DailyRecord, Boolean> f) {
        List<Boolean> v = l.stream().map(f).filter(Objects::nonNull).toList();
        return v.size() < 3 ? null : v.stream().filter(b -> b).count() / (double) v.size();
    }
    private static double stdev(List<Double> v) {
        double m = v.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        return Math.sqrt(v.stream().mapToDouble(x -> (x - m) * (x - m)).sum() / v.size());
    }
}
