package com.emotrix.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "student_problems", indexes = @Index(name = "ix_problem_user_created", columnList = "user_id,createdAt"))
public class StudentProblem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") public AppUser user;
    @Column(nullable = false, length = 60) public String category;
    @Column(length = 4000) public String summary;
    @Column(nullable = false, updatable = false) public Instant createdAt;
    @PrePersist void onCreate() { createdAt = Instant.now(); }
}
