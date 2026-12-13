package com.emotrix.conversation;

import com.emotrix.questionnaire.DynamicQuestionEngine;
import java.util.ArrayList;
import java.util.List;

/** Per-conversation context: history, active question session, and whether wrap-up was already given. */
public final class ConversationState {
    public record Turn(String role, String text) { }

    final List<Turn> history = new ArrayList<>();
    DynamicQuestionEngine.Session session;
    boolean finished;
    int clarifications;

    public List<Turn> history() { return List.copyOf(history); }
    public boolean finished() { return finished; }
    public DynamicQuestionEngine.Session session() { return session; }
}
