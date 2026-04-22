package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.SessionSlot;
import com.tutor.tutor_backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface SessionSlotRepository extends JpaRepository<SessionSlot, UUID> {

        List<SessionSlot> findByTutorOrderBySlotDateAscStartTimeAsc(User tutor);

        List<SessionSlot> findByTutorAndStatusOrderBySlotDateAscStartTimeAsc(
                        User tutor, SessionSlot.SlotStatus status);

        @Query("SELECT s FROM SessionSlot s WHERE s.tutor.id = :tutorId " +
                        "AND s.status = :status " +
                        "AND s.slotDate >= :today " +
                        "ORDER BY s.slotDate ASC, s.startTime ASC")
        List<SessionSlot> findAvailableByTutorId(
                        @Param("tutorId") UUID tutorId,
                        @Param("today") LocalDate today,
                        @Param("status") SessionSlot.SlotStatus status);

        boolean existsByTutorAndSlotDateAndStartTime(
                        User tutor,
                        LocalDate slotDate,
                        java.time.LocalTime startTime);

        void deleteByTutorAndStatusAndSlotDateBetween(
                        User tutor, SessionSlot.SlotStatus status, LocalDate start, LocalDate end);
}
