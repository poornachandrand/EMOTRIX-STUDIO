package com.emotrix.config;

import com.emotrix.behavioral.BehavioralPatternEngine;
import com.emotrix.conversation.StudentWellBeingConversationService;
import com.emotrix.emotion.ExplainabilityEngine;
import com.emotrix.emotion.MultimodalEmotionEngine;
import com.emotrix.nlp.SentimentAnalyzer;
import com.emotrix.nlp.TextAnalysisService;
import com.emotrix.problem.StudentProblemAnalysisService;
import com.emotrix.questionnaire.DynamicQuestionEngine;
import com.emotrix.questionnaire.QuestionBankService;
import com.emotrix.recommendation.PersonalizedSolutionEngine;
import com.emotrix.safety.StudentSafetySupportService;
import com.emotrix.voice.VoiceAnalysisService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires the framework-free engines as Spring beans. */
@Configuration
public class EngineConfig {
    @Bean MultimodalEmotionEngine multimodalEmotionEngine() { return new MultimodalEmotionEngine(); }
    @Bean ExplainabilityEngine explainabilityEngine() { return new ExplainabilityEngine(); }
    @Bean TextAnalysisService textAnalysisService() { return new TextAnalysisService(new SentimentAnalyzer()); }
    @Bean BehavioralPatternEngine behavioralPatternEngine() { return new BehavioralPatternEngine(); }
    @Bean StudentSafetySupportService safetyService() { return StudentSafetySupportService.withIndiaDefaults(); }
    @Bean StudentProblemAnalysisService problemAnalysisService() { return new StudentProblemAnalysisService(); }
    @Bean QuestionBankService questionBankService() { return new QuestionBankService(); }
    @Bean DynamicQuestionEngine dynamicQuestionEngine(QuestionBankService bank) { return new DynamicQuestionEngine(bank); }
    @Bean PersonalizedSolutionEngine personalizedSolutionEngine() { return new PersonalizedSolutionEngine(); }
    @Bean VoiceAnalysisService voiceAnalysisService() { return new VoiceAnalysisService(); }
    @Bean StudentWellBeingConversationService conversationService(StudentSafetySupportService s, StudentProblemAnalysisService p,
                                                                  DynamicQuestionEngine q, PersonalizedSolutionEngine r) {
        return new StudentWellBeingConversationService(s, p, q, r);
    }
}
