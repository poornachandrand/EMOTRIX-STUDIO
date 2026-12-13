package com.emotrix.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "study_sessions", indexes = @Index(name = "ix_study_user_start", columnList = "user_id,startedAt"))
public class StudySession {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") public AppUser user;
    @Column(nullable = false, length = 120) public String subject;
    @Column(nullable = false) public Instant startedAt;
    public Instant endedAt;
    public Integer plannedTasks;
    public Integer completedTasks;
    public Integer breaksTaken;
}
