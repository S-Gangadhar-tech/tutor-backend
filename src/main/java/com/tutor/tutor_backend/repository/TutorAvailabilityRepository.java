package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.TutorAvailability;
import com.tutor.tutor_backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TutorAvailabilityRepository extends JpaRepository<TutorAvailability, UUID> {

    List<TutorAvailability> findByTutor(User tutor);

    List<TutorAvailability> findByTutorAndIsActiveTrue(User tutor);

    void deleteByTutor(User tutor);
}
