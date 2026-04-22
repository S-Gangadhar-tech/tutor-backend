package com.tutor.tutor_backend.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Slot response shown to the TUTOR — includes booking details when slot is BOOKED.
 */
@Data
@Builder
public class TutorSlotResponse {

    private UUID id;
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String status;

    // Populated only when status = BOOKED
    private UUID bookingId;
    private String bookedByStudentName;
    private String bookedByStudentEmail;
    private String packageName;
    private Integer packageSessions;
    private String paymentStatus;
    private String amountPaid;
}
