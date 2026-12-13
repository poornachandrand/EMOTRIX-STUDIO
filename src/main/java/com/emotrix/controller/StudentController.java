package com.emotrix.controller;

import com.emotrix.behavioral.BehavioralPattern;
import com.emotrix.dto.Dtos.*;
import com.emotrix.entity.*;
import com.emotrix.security.CurrentUser;
import com.emotrix.service.*;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** All endpoints act only on the authenticated student's own data. */
@RestController
@RequestMapping("/api")
public class StudentController {
    private final CurrentUser current;
    private final StudentDataService data;
    private final ConsentService consent;
    private final AccountService accounts;
    private final AppointmentService appointments;

    public StudentController(CurrentUser current, StudentDataService data, ConsentService consent,
                             AccountService accounts, AppointmentService appointments) {
        this.current = current; this.data = data; this.consent = consent; this.accounts = accounts; this.appointments = appointments;
    }

    @PostMapping("/mood")
    public MoodResponse mood(Authentication a, @Valid @RequestBody MoodRequest r) { return toDto(data.recordMood(current.require(a), r)); }

    @GetMapping("/mood")
    public Map<String, Object> moods(Authentication a, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        Page<MoodEntry> p = data.moods(current.require(a).id, page, size);
        return Map.of("items", p.map(StudentController::toDto).getContent(), "page", p.getNumber(),
                "totalPages", p.getTotalPages(), "totalItems", p.getTotalElements());
    }

    @PostMapping("/behavior")
    public Map<String, Object> behavior(Authentication a, @Valid @RequestBody BehaviorRequest r) {
        BehavioralRecord b = data.recordBehavior(current.require(a), r);
        return Map.of("id", b.id, "date", b.recordDate.toString());
    }

    @GetMapping("/patterns")
    public List<Map<String, Object>> patterns(Authentication a) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (BehavioralPattern p : data.patterns(current.require(a).id))
            out.add(Map.of("name", p.name(), "observations", p.observations(), "caveat", p.caveat()));
        return out;
    }

    @PostMapping("/journal")
    public JournalResponse journal(Authentication a, @Valid @RequestBody JournalRequest r) { return data.recordJournal(current.require(a), r.text()); }

    @PostMapping("/study/start")
    public Map<String, Object> studyStart(Authentication a, @Valid @RequestBody StudyStart r) {
        return Map.of("sessionId", data.startStudy(current.require(a), r).id);
    }

    @PostMapping("/study/{id}/stop")
    public Map<String, Object> studyStop(Authentication a, @PathVariable Long id, @Valid @RequestBody StudyStop r) {
        StudySession s = data.stopStudy(current.require(a).id, id, r);
        return Map.of("sessionId", s.id, "minutes", java.time.Duration.between(s.startedAt, s.endedAt).toMinutes());
    }

    @GetMapping("/recommendations")
    public List<Map<String, Object>> recommendations(Authentication a) {
        return data.recommendations(current.require(a).id).stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.id); m.put("concern", r.concern); m.put("action", r.action); m.put("steps", r.steps);
            m.put("estimatedMinutes", r.estimatedMinutes); m.put("priority", r.priority);
            m.put("expectedBenefit", r.expectedBenefit); m.put("status", r.status.name()); m.put("rating", r.rating);
            return m;
        }).toList();
    }

    @PostMapping("/recommendations/{id}/feedback")
    public Map<String, Object> feedback(Authentication a, @PathVariable Long id, @Valid @RequestBody FeedbackRequest r) {
        RecommendationEntity e = data.feedback(current.require(a).id, id, r);
        return Map.of("id", e.id, "status", e.status.name());
    }

    @GetMapping("/consent")
    public Map<String, Boolean> consents(Authentication a) {
        Long id = current.require(a).id;
        Map<String, Boolean> out = new LinkedHashMap<>();
        for (ConsentType t : ConsentType.values()) out.put(t.name(), consent.has(id, t));
        return out;
    }

    @PostMapping("/consent")
    public Map<String, Object> setConsent(Authentication a, @Valid @RequestBody ConsentRequest r) {
        ConsentType t;
        try { t = ConsentType.valueOf(r.type().trim().toUpperCase()); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("Unknown consent type"); }
        consent.record(current.require(a), t, r.granted());
        return Map.of("type", t.name(), "granted", r.granted());
    }

    @PostMapping("/analysis/face")
    public Map<String, Object> face(Authentication a, @Valid @RequestBody FaceResultRequest r) {
        return Map.of("id", data.saveFace(current.require(a), r).id);
    }

    @PostMapping("/analysis/voice")
    public Map<String, Object> voice(Authentication a, @Valid @RequestBody VoiceResultRequest r) {
        return Map.of("id", data.saveVoice(current.require(a), r).id);
    }

    @PostMapping("/appointments")
    public Map<String, Object> requestAppointment(Authentication a, @Valid @RequestBody AppointmentRequest r) {
        Appointment ap = appointments.request(current.require(a), r);
        return Map.of("id", ap.id, "status", ap.status.name());
    }

    @GetMapping("/appointments")
    public List<Map<String, Object>> myAppointments(Authentication a) {
        return appointments.forStudent(current.require(a).id).stream().map(x -> Map.<String, Object>of(
                "id", x.id, "status", x.status.name(), "counselor", x.counselor.fullName,
                "counselorNote", x.counselorNote == null ? "" : x.counselorNote)).toList();
    }

    @GetMapping("/account/export")
    public Map<String, Object> export(Authentication a) { return accounts.export(current.require(a).id); }

    @DeleteMapping("/account")
    public Map<String, String> delete(Authentication a) {
        accounts.deleteAccount(current.require(a).id);
        return Map.of("message", "Account and all stored data deleted.");
    }

    private static MoodResponse toDto(MoodEntry m) {
        return new MoodResponse(m.id, m.mood, m.intensity, m.reason, m.duration, m.createdAt.toString());
    }
}
