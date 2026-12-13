package com.emotrix.conversation;

import com.emotrix.problem.*;
import com.emotrix.questionnaire.*;
import com.emotrix.recommendation.*;
import com.emotrix.safety.*;
import java.util.*;

/**
 * EMOTRIX AI Companion - a transparent RULE-BASED conversational baseline. It is NOT a large language model.
 * It checks safety first, detects mood/problem cues, gives an immediate practical suggestion, and guides
 * optional follow-up questions before summarizing.
 */
public final class StudentWellBeingConversationService {
    public static final String ENGINE_NOTE = "EMOTRIX Companion uses a rule-based conversation flow, not a large language model.";

    private final StudentSafetySupportService safety;
    private final StudentProblemAnalysisService problems;
    private final DynamicQuestionEngine questions;
    private final PersonalizedSolutionEngine solutions;

    public StudentWellBeingConversationService(StudentSafetySupportService safety, StudentProblemAnalysisService problems,
                                               DynamicQuestionEngine questions, PersonalizedSolutionEngine solutions) {
        this.safety = safety; this.problems = problems; this.questions = questions; this.solutions = solutions;
    }

    public ConversationState newConversation() { return new ConversationState(); }

    public String greeting() {
        return "Hi, I'm the EMOTRIX Companion. " + ENGINE_NOTE + " Tell me how you're feeling or what is troubling you today.";
    }

    public ConversationReply reply(ConversationState st, String userText) {
        if (userText == null || userText.isBlank()) {
            return plain(st, "I didn't catch anything. Tell me how you're feeling, or type 'skip' to skip a question.");
        }
        if (st.finished) {
            st.session = null;
            st.clarifications = 0;
            st.finished = false;
        }
        st.history.add(new ConversationState.Turn("student", userText));

        SafetyAssessment sa = safety.assess(userText);
        if (sa.concern()) {
            st.history.add(new ConversationState.Turn("emotrix", sa.message()));
            return new ConversationReply(sa.message(), true, sa.resources(), st.finished, null, List.of());
        }

        if (st.session == null) {
            List<CategoryMatch> m = problems.classify(userText);
            String moodTip = quickMoodSuggestion(userText);
            if (m.isEmpty()) {
                st.clarifications++;
                if (moodTip != null || st.clarifications >= 2) {
                    st.session = questions.start(ProblemCategory.OTHER);
                    String lead = (moodTip != null ? moodTip + "\n\n" : "Thank you for sharing. ")
                            + "If you'd like tailored steps, answer a few quick questions (or type 'done' anytime):";
                    return ask(st, lead);
                }
                return plain(st, "I want to understand better. How are you feeling right now (for example: stressed, sad, anxious, tired, or happy), "
                        + "or is it about studies, exams, sleep, career, or friends?");
            }
            ProblemCategory c = m.get(0).category();
            st.session = questions.start(c);
            var initialRecs = solutions.generate(c, Map.of(), List.of());
            StringBuilder lead = new StringBuilder("That sounds like ").append(c.display().toLowerCase()).append(" is weighing on you.");
            if (moodTip != null) {
                lead.append("\n").append(moodTip);
            } else if (!initialRecs.isEmpty()) {
                Recommendation top = initialRecs.get(0);
                lead.append("\nQuick suggestion right now: ").append(top.action())
                    .append(" (about ").append(top.estimatedMinutes()).append(" min).");
            }
            lead.append("\n\nLet's refine this with a few optional questions (type 'skip' or 'done' anytime):");
            return ask(st, lead.toString());
        }

        String t = userText.trim().toLowerCase();
        if (t.equals("done") || t.equals("finish") || t.equals("stop")) {
            return finishSession(st);
        }
        if (t.equals("skip") || t.equals("pass")) {
            if (st.session.current() != null) questions.skip(st.session);
        } else {
            try {
                questions.answer(st.session, userText);
            } catch (IllegalArgumentException e) {
                return plain(st, e.getMessage());
            } catch (IllegalStateException e) {
                // no active question; fall through
            }
        }
        return ask(st, null);
    }

    private ConversationReply ask(ConversationState st, String lead) {
        Optional<Question> next = questions.next(st.session);
        if (next.isPresent()) {
            String text = (lead == null ? "" : lead + "\n") + next.get().text();
            return plain(st, text);
        }
        return finishSession(st);
    }

    private ConversationReply finishSession(ConversationState st) {
        st.finished = true;
        var summary = problems.summarize(st.session);
        var recs = solutions.generate(st.session.category(), summary.answers(), List.of());
        StringBuilder sb = new StringBuilder("Thank you for sharing. Here is what I understood about ")
                .append(st.session.category().display().toLowerCase()).append(":\n");
        summary.keyFacts().forEach(f -> sb.append("- ").append(f).append('\n'));
        if (!summary.skippedQuestions().isEmpty()) {
            sb.append("(You skipped ").append(summary.skippedQuestions().size()).append(" question(s), which is fine.)\n");
        }
        sb.append("\nSuggested next steps:\n");
        for (int i = 0; i < Math.min(3, recs.size()); i++) {
            Recommendation r = recs.get(i);
            sb.append(i + 1).append(". ").append(r.action()).append(" (about ").append(r.estimatedMinutes()).append(" min)\n");
        }
        sb.append("\nThese are suggestions, not guarantees. Tell me anything else whenever you want to start a new check-in.");
        String text = sb.toString();
        st.history.add(new ConversationState.Turn("emotrix", text));
        return new ConversationReply(text, false, List.of(), true, summary, recs);
    }

    private static String quickMoodSuggestion(String raw) {
        String l = raw.toLowerCase();
        if (l.contains("sad") || l.contains("low") || l.contains("down") || l.contains("depress") || l.contains("lonely")) {
            return "Quick suggestion for feeling low: Step away from screens for 5 minutes, drink a glass of water, and consider messaging a friend or family member you trust.";
        }
        if (l.contains("stress") || l.contains("overwhelm") || l.contains("pressure") || l.contains("tense")) {
            return "Quick suggestion for stress: Write down the top 3 things on your plate right now and pick just one small 10-minute task to start.";
        }
        if (l.contains("anx") || l.contains("worr") || l.contains("nervous") || l.contains("fear") || l.contains("panic")) {
            return "Quick suggestion for anxiety: Try 4-4-4 breathing (inhale 4s, hold 4s, exhale 4s) for one minute, then name one thing you can control today.";
        }
        if (l.contains("ang") || l.contains("frustrat") || l.contains("irritat") || l.contains("mad")) {
            return "Quick suggestion for frustration: Pause before reacting, take a brief walk or stretch for 3 minutes, and come back with fresh eyes.";
        }
        if (l.contains("tired") || l.contains("exhaust") || l.contains("sleep") || l.contains("burnout")) {
            return "Quick suggestion for low energy: Take a 15-minute screen-free rest, hydrate, and aim for a consistent wind-down time tonight.";
        }
        if (l.contains("happy") || l.contains("good") || l.contains("great") || l.contains("calm") || l.contains("excited")) {
            return "Glad to hear you're feeling positive! This is a great window to make progress on a meaningful goal or note what went well today.";
        }
        return null;
    }

    private ConversationReply plain(ConversationState st, String text) {
        st.history.add(new ConversationState.Turn("emotrix", text));
        return new ConversationReply(text, false, List.of(), st.finished, null, List.of());
    }
}
