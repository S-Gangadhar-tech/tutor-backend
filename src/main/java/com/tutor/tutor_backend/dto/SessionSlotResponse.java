package com.tutor.tutor_backend.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Slot response shown to STUDENTS — only AVAILABLE slots, no student identity exposed.
 */
@Data
@Builder
public class SessionSlotResponse {

    private UUID id;
    private UUID tutorId;
    private String tutorName;
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String status;
}
