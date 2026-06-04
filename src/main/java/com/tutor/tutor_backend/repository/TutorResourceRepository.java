package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.TutorResource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TutorResourceRepository extends JpaRepository<TutorResource, UUID> {
    List<TutorResource> findByTutorIdOrderByUploadedAtDesc(UUID tutorId);
}
