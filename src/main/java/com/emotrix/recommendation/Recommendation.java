package com.emotrix.recommendation;

import java.util.List;

public record Recommendation(String concern, List<String> observations, List<String> factors, String action,
                             List<String> steps, int estimatedMinutes, String expectedBenefit, Priority priority) {
    public enum Priority { HIGH, MEDIUM, LOW }
    public enum Status { SUGGESTED, ACCEPTED, REJECTED, COMPLETED }
}
