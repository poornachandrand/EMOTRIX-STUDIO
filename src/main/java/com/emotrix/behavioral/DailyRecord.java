package com.emotrix.behavioral;

import java.time.LocalDate;

/** One day of self-recorded data. Any field may be null (not recorded); null is never treated as bad. */
public record DailyRecord(LocalDate date, Double mood, Double sleepHours, Double studyHours,
                          Boolean procrastinated, Integer breaks, Boolean exercised, Double motivation) {
}
