package com.emotrix.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** Stores only the label, confidence and timestamp. No images are ever stored. */
@Entity
@Table(name = "facial_analyses", indexes = @Index(name = "ix_face_user_created", columnList = "user_id,createdAt"))
public class FacialAnalysis {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") public AppUser user;
    @Column(nullable = false, length = 30) public String label;
    public Double confidence;
    @Column(length = 30) public String studentCorrection;
    @Column(nullable = false, updatable = false) public Instant createdAt;
    @PrePersist void onCreate() { createdAt = Instant.now(); }
}
