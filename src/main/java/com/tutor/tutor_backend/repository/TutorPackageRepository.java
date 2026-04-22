package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.TutorPackage;
import com.tutor.tutor_backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TutorPackageRepository extends JpaRepository<TutorPackage, UUID> {

    List<TutorPackage> findByTutor(User tutor);

    List<TutorPackage> findByTutorAndIsActiveTrue(User tutor);

    List<TutorPackage> findByTutorIdAndIsActiveTrue(UUID tutorId);
}
