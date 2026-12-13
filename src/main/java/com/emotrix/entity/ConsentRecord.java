package com.emotrix.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** Append-only consent history; the latest record per type is the current decision. */
@Entity
@Table(name = "consent_records", indexes = @Index(name = "ix_consent_user_type", columnList = "user_id,type,createdAt"))
public class ConsentRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") public AppUser user;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) public ConsentType type;
    @Column(nullable = false) public boolean granted;
    @Column(nullable = false, updatable = false) public Instant createdAt;
    @PrePersist void onCreate() { createdAt = Instant.now(); }
}
