package com.emotrix.service;

import com.emotrix.dto.Dtos.*;
import com.emotrix.entity.*;
import com.emotrix.exception.NotFoundException;
import com.emotrix.repository.AppUserRepository;
import com.emotrix.repository.AppointmentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {
    private final AppointmentRepository repo;
    private final AppUserRepository users;
    private final AuditService audit;

    public AppointmentService(AppointmentRepository repo, AppUserRepository users, AuditService audit) {
        this.repo = repo; this.users = users; this.audit = audit;
    }

    @Transactional
    public Appointment request(AppUser student, AppointmentRequest r) {
        AppUser c = users.findById(r.counselorId()).filter(u -> u.role == Role.COUNSELOR)
                .orElseThrow(() -> new NotFoundException("Counselor not found"));
        Appointment a = new Appointment();
        a.student = student; a.counselor = c; a.requestedFor = r.requestedFor(); a.studentNote = r.note();
        a = repo.save(a);
        audit.log(student.id, "APPOINTMENT_REQUESTED", "counselor " + c.id);
        return a;
    }

    @Transactional(readOnly = true)
    public List<Appointment> forStudent(Long studentId) { return repo.findByStudentIdOrderByCreatedAtDesc(studentId); }

    @Transactional(readOnly = true)
    public List<Appointment> forCounselor(Long counselorId) { return repo.findByCounselorIdOrderByCreatedAtDesc(counselorId); }

    @Transactional
    public Appointment update(AppUser counselor, Long id, AppointmentUpdate u) {
        Appointment a = repo.findById(id).filter(x -> x.counselor.id.equals(counselor.id))
                .orElseThrow(() -> new NotFoundException("Appointment not found"));
        try { a.status = AppointmentStatus.valueOf(u.status().trim().toUpperCase()); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("Invalid appointment status"); }
        if (u.counselorNote() != null) a.counselorNote = u.counselorNote();
        return repo.save(a);
    }
}
