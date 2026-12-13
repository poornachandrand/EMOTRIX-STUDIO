package com.emotrix.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "appointments", indexes = {
        @Index(name = "ix_appt_student", columnList = "student_id"),
        @Index(name = "ix_appt_counselor", columnList = "counselor_id")})
public class Appointment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "student_id") public AppUser student;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "counselor_id") public AppUser counselor;
    public Instant requestedFor;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) public AppointmentStatus status = AppointmentStatus.REQUESTED;
    @Column(length = 1000) public String studentNote;
    @Column(length = 1000) public String counselorNote;
    @Column(nullable = false, updatable = false) public Instant createdAt;
    public Instant updatedAt;
    @PrePersist void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
}
