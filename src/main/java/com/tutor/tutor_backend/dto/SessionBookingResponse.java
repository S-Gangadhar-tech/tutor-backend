package com.tutor.tutor_backend.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Booking response returned to the student after booking or listing bookings.
 */
@Data
@Builder
public class SessionBookingResponse {

    private UUID bookingId;
    private UUID slotId;

    // Slot details
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;

    // Tutor details
    private UUID tutorId;
    private String tutorName;
    private String tutorProfileImageUrl;

    // Package details
    private UUID packageId;
    private String packageName;
    private Integer packageSessions;

    // Payment
    private String paymentStatus;
    private String paymentId;
    private BigDecimal amountPaid;

    private String createdAt;
}
