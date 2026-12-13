package com.emotrix.repository;

import com.emotrix.entity.Appointment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    List<Appointment> findByCounselorIdOrderByCreatedAtDesc(Long counselorId);
    void deleteByStudentId(Long studentId);
}
