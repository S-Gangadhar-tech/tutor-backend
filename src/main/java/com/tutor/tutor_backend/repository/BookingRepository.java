package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.Booking;
import com.tutor.tutor_backend.entity.Booking.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingRepository extends JpaRepository<Booking, UUID> {
    boolean existsByStudentIdAndTutorIdAndStatus(UUID studentId, UUID tutorId, BookingStatus status);
}
