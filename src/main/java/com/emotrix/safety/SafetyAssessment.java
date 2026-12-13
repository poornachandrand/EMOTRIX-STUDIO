package com.emotrix.safety;

import java.util.List;

public record SafetyAssessment(boolean concern, String message, List<String> resources) {
    public static SafetyAssessment none() { return new SafetyAssessment(false, "", List.of()); }
}
