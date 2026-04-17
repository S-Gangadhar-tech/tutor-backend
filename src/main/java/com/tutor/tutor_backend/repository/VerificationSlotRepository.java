package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.User;
import com.tutor.tutor_backend.entity.VerificationSlot;
import com.tutor.tutor_backend.entity.VerificationSlotStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface VerificationSlotRepository extends JpaRepository<VerificationSlot, UUID> {
    List<VerificationSlot> findByTutorAndStatus(User tutor, VerificationSlotStatus status);
    List<VerificationSlot> findByTutor(User tutor);
}
