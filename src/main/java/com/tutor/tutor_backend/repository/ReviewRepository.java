package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID> {
    List<Review> findByTutorIdOrderByCreatedAtDesc(UUID tutorId);
    long countByTutorId(UUID tutorId);

    /** A student gets one review per tutor; resubmitting edits that review. */
    Optional<Review> findByStudentIdAndTutorId(UUID studentId, UUID tutorId);
}
