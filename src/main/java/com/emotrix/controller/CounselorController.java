package com.emotrix.controller;

import com.emotrix.dto.Dtos.AppointmentUpdate;
import com.emotrix.entity.Appointment;
import com.emotrix.security.CurrentUser;
import com.emotrix.service.AppointmentService;
import com.emotrix.service.CounselorAccessService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/counselor")
public class CounselorController {
    private final CurrentUser current;
    private final CounselorAccessService access;
    private final AppointmentService appointments;

    public CounselorController(CurrentUser current, CounselorAccessService access, AppointmentService appointments) {
        this.current = current; this.access = access; this.appointments = appointments;
    }

    @GetMapping("/students/{id}/summary")
    public Map<String, Object> summary(Authentication a, @PathVariable Long id) { return access.studentSummary(current.require(a), id); }

    @GetMapping("/appointments")
    public List<Map<String, Object>> list(Authentication a) {
        return appointments.forCounselor(current.require(a).id).stream().map(x -> Map.<String, Object>of(
                "id", x.id, "studentId", x.student.id, "student", x.student.fullName, "status", x.status.name(),
                "note", x.studentNote == null ? "" : x.studentNote)).toList();
    }

    @PutMapping("/appointments/{id}")
    public Map<String, Object> update(Authentication a, @PathVariable Long id, @Valid @RequestBody AppointmentUpdate u) {
        Appointment ap = appointments.update(current.require(a), id, u);
        return Map.of("id", ap.id, "status", ap.status.name());
    }
}
