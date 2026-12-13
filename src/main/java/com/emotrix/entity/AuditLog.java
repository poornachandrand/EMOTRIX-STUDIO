package com.emotrix.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** Records who did what. Never stores journal text or biometric content. */
@Entity
@Table(name = "audit_logs", indexes = @Index(name = "ix_audit_actor", columnList = "actorId,createdAt"))
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public Long actorId;
    @Column(nullable = false, length = 80) public String action;
    @Column(length = 500) public String detail;
    @Column(nullable = false, updatable = false) public Instant createdAt;
    @PrePersist void onCreate() { createdAt = Instant.now(); }
}
