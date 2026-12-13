package com.emotrix.service;

import com.emotrix.entity.*;
import com.emotrix.exception.ConsentRequiredException;
import com.emotrix.exception.NotFoundException;
import com.emotrix.repository.AppUserRepository;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Counselors see a student's summary only while the student's COUNSELOR_SHARING consent is active. */
@Service
public class CounselorAccessService {
    private final AppUserRepository users;
    private final ConsentService consent;
    private final StudentDataService data;
    private final AuditService audit;

    public CounselorAccessService(AppUserRepository users, ConsentService consent, StudentDataService data, AuditService audit) {
        this.users = users; this.consent = consent; this.data = data; this.audit = audit;
    }

    /** Mood entries and observed patterns only. Journals, camera and voice results are never included. */
    @Transactional(readOnly = true)
    public Map<String, Object> studentSummary(AppUser counselor, Long studentId) {
        AppUser s = users.findById(studentId).filter(u -> u.role == Role.STUDENT)
                .orElseThrow(() -> new NotFoundException("Student not found"));
        if (!consent.has(studentId, ConsentType.COUNSELOR_SHARING)) {
            audit.log(counselor.id, "COUNSELOR_ACCESS_DENIED", "student " + studentId);
            throw new ConsentRequiredException("The student has not shared their information with counselors");
        }
        audit.log(counselor.id, "COUNSELOR_VIEWED_SUMMARY", "student " + studentId);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("student", s.fullName);
        out.put("recentMoods", data.moods(studentId, 0, 10).stream()
                .map(m -> Map.of("mood", m.mood, "intensity", String.valueOf(m.intensity), "at", m.createdAt.toString())).toList());
        out.put("patterns", data.patterns(studentId).stream().map(p -> p.name() + ": " + String.join(" ", p.observations())).toList());
        out.put("note", "Self-reported data shared with the student's consent. Not a diagnosis.");
        return out;
    }
}
