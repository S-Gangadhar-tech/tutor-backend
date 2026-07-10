package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.TutorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.domain.Specification;


import java.util.Optional;
import java.util.UUID;

@Repository
public interface TutorProfileRepository extends JpaRepository<TutorProfile, UUID>, JpaSpecificationExecutor<TutorProfile> {
    Optional<TutorProfile> findByUserId(UUID userId);

    @Override
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"user", "subjects"})
    org.springframework.data.domain.Page<TutorProfile> findAll(Specification<TutorProfile> spec, org.springframework.data.domain.Pageable pageable);
}

