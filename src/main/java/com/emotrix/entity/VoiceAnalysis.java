package com.emotrix.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** Stores only computed features. Raw audio is never stored. */
@Entity
@Table(name = "voice_analyses", indexes = @Index(name = "ix_voice_user_created", columnList = "user_id,createdAt"))
public class VoiceAnalysis {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") public AppUser user;
    public Double durationSec;
    public Double meanDb;
    public Double voicedFraction;
    public Integer pauseCount;
    public Double medianPitchHz;
    @Column(nullable = false, updatable = false) public Instant createdAt;
    @PrePersist void onCreate() { createdAt = Instant.now(); }
}
