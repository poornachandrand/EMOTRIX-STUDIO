package com.emotrix.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "recommendations", indexes = @Index(name = "ix_reco_user_status", columnList = "user_id,status"))
public class RecommendationEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") public AppUser user;
    @Column(nullable = false, length = 120) public String concern;
    @Column(nullable = false, length = 200) public String action;
    @Column(length = 2000) public String steps;
    public Integer estimatedMinutes;
    @Column(length = 10) public String priority;
    @Column(length = 1000) public String expectedBenefit;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) public RecommendationStatus status = RecommendationStatus.SUGGESTED;
    public Integer rating;                 // 1-5 usefulness
    @Column(length = 1000) public String feedbackNote;
    @Column(nullable = false, updatable = false) public Instant createdAt;
    public Instant updatedAt;
    @PrePersist void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
}
