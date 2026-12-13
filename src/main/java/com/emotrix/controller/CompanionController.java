package com.emotrix.controller;

import com.emotrix.conversation.*;
import com.emotrix.dto.Dtos.*;
import com.emotrix.security.CurrentUser;
import com.emotrix.service.StudentDataService;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Conversation state is kept in memory per student and is lost on restart; finished summaries are persisted. */
@RestController
@RequestMapping("/api/companion")
public class CompanionController {
    private final StudentWellBeingConversationService conversation;
    private final CurrentUser current;
    private final StudentDataService data;
    private final Map<Long, ConversationState> states = new ConcurrentHashMap<>();

    public CompanionController(StudentWellBeingConversationService conversation, CurrentUser current, StudentDataService data) {
        this.conversation = conversation; this.current = current; this.data = data;
    }

    @PostMapping("/start")
    public Map<String, String> start(Authentication a) {
        states.put(current.require(a).id, conversation.newConversation());
        return Map.of("text", conversation.greeting(), "engine", StudentWellBeingConversationService.ENGINE_NOTE);
    }

    @PostMapping("/message")
    public CompanionResponse message(Authentication a, @Valid @RequestBody CompanionMessage m) {
        var user = current.require(a);
        ConversationState st = states.computeIfAbsent(user.id, k -> conversation.newConversation());
        boolean wasFinished = st.finished();
        ConversationReply r = conversation.reply(st, m.text());
        if (r.finished() && !wasFinished && r.summary() != null) {
            data.saveProblemAndRecommendations(user, r.summary(), r.recommendations());
        }
        return new CompanionResponse(r.text(), r.safetyTriggered(), r.safetyResources(), r.finished(),
                StudentWellBeingConversationService.ENGINE_NOTE);
    }
}
