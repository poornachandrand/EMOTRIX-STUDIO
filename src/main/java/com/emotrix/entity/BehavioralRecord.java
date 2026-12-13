package com.emotrix.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "behavioral_records",
        uniqueConstraints = @UniqueConstraint(name = "uq_behavior_user_date", columnNames = {"user_id", "recordDate"}))
public class BehavioralRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") public AppUser user;
    @Column(nullable = false) public LocalDate recordDate;
    public Double mood;            // 1-10, higher is better
    public Double sleepHours;
    public Double studyHours;
    public Boolean procrastinated;
    public Integer breaks;
    public Boolean exercised;
    public Double motivation;      // 1-10
    @Column(nullable = false, updatable = false) public Instant createdAt;
    public Instant updatedAt;
    @PrePersist void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
}
