package com.emotrix.service;

import com.emotrix.entity.*;
import com.emotrix.exception.ConflictException;
import com.emotrix.exception.NotFoundException;
import com.emotrix.repository.*;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final ConsentRecordRepository consents;
    private final MoodEntryRepository moods;
    private final BehavioralRecordRepository behaviors;
    private final JournalEntryRepository journals;
    private final StudySessionRepository sessions;
    private final StudentProblemRepository problems;
    private final RecommendationEntityRepository recos;
    private final FacialAnalysisRepository faces;
    private final VoiceAnalysisRepository voices;
    private final AppointmentRepository appointments;
    private final AuditService audit;

    public AccountService(AppUserRepository users, PasswordEncoder encoder, ConsentRecordRepository consents,
                          MoodEntryRepository moods, BehavioralRecordRepository behaviors, JournalEntryRepository journals,
                          StudySessionRepository sessions, StudentProblemRepository problems,
                          RecommendationEntityRepository recos, FacialAnalysisRepository faces,
                          VoiceAnalysisRepository voices, AppointmentRepository appointments, AuditService audit) {
        this.users = users; this.encoder = encoder; this.consents = consents; this.moods = moods;
        this.behaviors = behaviors; this.journals = journals; this.sessions = sessions; this.problems = problems;
        this.recos = recos; this.faces = faces; this.voices = voices; this.appointments = appointments; this.audit = audit;
    }

    @Transactional
    public AppUser register(String email, String password, String fullName, Role role) {
        if (email == null || !EMAIL.matcher(email.trim()).matches()) throw new IllegalArgumentException("Invalid email address");
        if (password == null || password.length() < 8) throw new IllegalArgumentException("Password must be at least 8 characters");
        if (fullName == null || fullName.isBlank()) throw new IllegalArgumentException("Name is required");
        if (users.existsByEmailIgnoreCase(email.trim())) throw new ConflictException("An account with this email already exists");
        AppUser u = new AppUser();
        u.email = email.trim().toLowerCase();
        u.passwordHash = encoder.encode(password);
        u.fullName = fullName.trim();
        u.role = role;
        u = users.save(u);
        audit.log(u.id, "REGISTER", role.name());
        return u;
    }

    @Transactional
    public void changePassword(AppUser user, String newPassword) {
        if (newPassword == null || newPassword.length() < 8) throw new IllegalArgumentException("Password must be at least 8 characters");
        user.passwordHash = encoder.encode(newPassword);
        users.save(user);
        audit.log(user.id, "PASSWORD_CHANGED", null);
    }

    /** Permanently removes the account and everything stored about it (consent history included). */
    @Transactional
    public void deleteAccount(Long userId) {
        AppUser u = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        appointments.deleteByStudentId(userId);
        recos.deleteByUserId(userId);
        problems.deleteByUserId(userId);
        journals.deleteByUserId(userId);
        sessions.deleteByUserId(userId);
        moods.deleteByUserId(userId);
        behaviors.deleteByUserId(userId);
        faces.deleteByUserId(userId);
        voices.deleteByUserId(userId);
        consents.deleteByUserId(userId);
        users.delete(u);
        audit.log(null, "ACCOUNT_DELETED", "user " + userId);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> export(Long userId) {
        AppUser u = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("profile", Map.of("email", u.email, "fullName", u.fullName, "role", u.role.name(), "createdAt", u.createdAt.toString()));
        out.put("moods", moods.findByUserId(userId).stream().map(m -> Map.of("mood", m.mood,
                "intensity", String.valueOf(m.intensity), "reason", String.valueOf(m.reason), "at", m.createdAt.toString())).toList());
        out.put("behavioralRecords", behaviors.findByUserId(userId).stream().map(b -> Map.of("date", b.recordDate.toString(),
                "sleepHours", String.valueOf(b.sleepHours), "studyHours", String.valueOf(b.studyHours))).toList());
        out.put("journalEntries", journals.findByUserId(userId).stream().map(j -> Map.of("text", j.text, "at", j.createdAt.toString())).toList());
        out.put("recommendations", recos.findByUserId(userId).stream().map(r -> Map.of("action", r.action,
                "status", r.status.name(), "rating", String.valueOf(r.rating))).toList());
        out.put("consentHistory", consents.findByUserIdOrderByCreatedAtAsc(userId).stream().map(c -> Map.of("type", c.type.name(),
                "granted", String.valueOf(c.granted), "at", c.createdAt.toString())).toList());
        audit.log(userId, "DATA_EXPORT", null);
        return out;
    }
}
