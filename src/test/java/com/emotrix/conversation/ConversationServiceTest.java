package com.emotrix.conversation;

import static org.junit.jupiter.api.Assertions.*;

import com.emotrix.problem.StudentProblemAnalysisService;
import com.emotrix.questionnaire.*;
import com.emotrix.recommendation.PersonalizedSolutionEngine;
import com.emotrix.safety.StudentSafetySupportService;
import org.junit.jupiter.api.Test;

class ConversationServiceTest {
    private final StudentWellBeingConversationService svc = new StudentWellBeingConversationService(
            StudentSafetySupportService.withIndiaDefaults(), new StudentProblemAnalysisService(),
            new DynamicQuestionEngine(new QuestionBankService()), new PersonalizedSolutionEngine());

    @Test void followsContextAcrossTurns() {
        var st = svc.newConversation();
        assertTrue(svc.reply(st, "I am stressed because I have examinations next week").text().contains("worried about upcoming examinations"));
        svc.reply(st, "yes");
        assertTrue(svc.reply(st, "5").text().contains("most difficulty"));
        assertTrue(svc.reply(st, "Mathematics").text().contains("syllabus"));
    }
    @Test void invalidAnswerGetsClarification() {
        var st = svc.newConversation();
        svc.reply(st, "I have exams"); svc.reply(st, "yes");
        assertTrue(svc.reply(st, "five").text().toLowerCase().contains("number"));
    }
    @Test void finishesWithSummaryAndRecommendations() {
        var st = svc.newConversation();
        var r = svc.reply(st, "I keep procrastinating");
        int guard = 0;
        while (!st.finished() && guard++ < 30) r = svc.reply(st, "skip");
        assertTrue(st.finished());
        assertFalse(r.recommendations().isEmpty());
    }
    @Test void safetyRunsFirst() {
        var r = svc.reply(svc.newConversation(), "I want to die");
        assertTrue(r.safetyTriggered());
        assertFalse(r.safetyResources().isEmpty());
    }
}
