package com.emotrix.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "mood_entries", indexes = @Index(name = "ix_mood_user_created", columnList = "user_id,createdAt"))
public class MoodEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") public AppUser user;
    @Column(nullable = false, length = 30) public String mood;
    public Integer intensity;
    @Column(length = 500) public String reason;
    @Column(length = 100) public String duration;
    @Column(nullable = false, updatable = false) public Instant createdAt;
    @PrePersist void onCreate() { createdAt = Instant.now(); }
}
