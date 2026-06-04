package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.SavedTutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SavedTutorRepository extends JpaRepository<SavedTutor, UUID> {
    Optional<SavedTutor> findByStudentIdAndTutorProfileId(UUID studentId, UUID tutorId);
    Page<SavedTutor> findByStudentId(UUID studentId, Pageable pageable);
    boolean existsByStudentIdAndTutorProfileId(UUID studentId, UUID tutorId);
    void deleteByStudentIdAndTutorProfileId(UUID studentId, UUID tutorId);
}
