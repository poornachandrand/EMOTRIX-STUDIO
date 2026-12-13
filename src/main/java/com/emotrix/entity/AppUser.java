package com.emotrix.entity;

import jakarta.persistence.*;
import java.time.Instant;

/** Entities use public fields with JPA field access to keep the code compact. Never serialize them directly. */
@Entity
@Table(name = "users")
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    @Column(nullable = false, unique = true, length = 190) public String email;
    @Column(nullable = false) public String passwordHash;
    @Column(nullable = false, length = 120) public String fullName;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) public Role role = Role.STUDENT;
    @Column(nullable = false) public boolean enabled = true;
    @Column(nullable = false, updatable = false) public Instant createdAt;
    public Instant updatedAt;
    @PrePersist void onCreate() { createdAt = Instant.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
}
