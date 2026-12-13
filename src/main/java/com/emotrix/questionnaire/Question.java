package com.emotrix.questionnaire;

import com.emotrix.problem.ProblemCategory;

public record Question(String id, String text, QuestionType type, ProblemCategory category) {
}
