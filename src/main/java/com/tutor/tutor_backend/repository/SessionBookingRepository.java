package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.SessionBooking;
import com.tutor.tutor_backend.entity.SessionSlot;
import com.tutor.tutor_backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SessionBookingRepository extends JpaRepository<SessionBooking, UUID> {

    List<SessionBooking> findByStudentOrderByCreatedAtDesc(User student);

    Optional<SessionBooking> findBySlot(SessionSlot slot);

    boolean existsBySlot(SessionSlot slot);
}
