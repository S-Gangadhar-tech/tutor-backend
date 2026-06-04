package com.tutor.tutor_backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "tutor_resources")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TutorResource {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID tutorId;

    @Column(nullable = false)
    private String name; // e.g., "Calculus Limits Cheat Sheet.pdf"

    @Column(nullable = false)
    private String fileUrl; // S3 URL

    private String fileType; // e.g., "pdf", "image", "document"

    private String fileSize; // e.g., "2.4 MB"

    @Column(nullable = false)
    @CreationTimestamp
    private LocalDateTime uploadedAt;

    private int sharedWith; // For now just a simple counter, or we can omit it if not needed

}
