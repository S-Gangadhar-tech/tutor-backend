package com.tutor.tutor_backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private String provider;

    @Column(name = "is_email_verified", nullable = false)
    private boolean isEmailVerified;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status")
    private TutorVerificationStatus verificationStatus;

    @Column(name = "is_blocked", nullable = false)
    @Builder.Default
    private boolean isBlocked = false;

    @Column(name = "notify_sessions", nullable = false)
    @Builder.Default
    private boolean notifySessions = true;

    @Column(name = "notify_messages", nullable = false)
    @Builder.Default
    private boolean notifyMessages = true;

    @Column(name = "notify_marketing", nullable = false)
    @Builder.Default
    private boolean notifyMarketing = false;

    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY)
    private TutorProfile tutorProfile;

    @OneToMany(mappedBy = "tutor", fetch = FetchType.LAZY)
    @org.hibernate.annotations.BatchSize(size = 20)
    private java.util.List<VerificationSlot> verificationSlots;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
