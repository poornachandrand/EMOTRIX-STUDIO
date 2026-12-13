package com.emotrix.conversation;

import com.emotrix.problem.StudentProblemAnalysisService.ProblemSummary;
import com.emotrix.recommendation.Recommendation;
import java.util.List;

public record ConversationReply(String text, boolean safetyTriggered, List<String> safetyResources,
                                boolean finished, ProblemSummary summary, List<Recommendation> recommendations) {
}
