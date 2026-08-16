package com.tutor.tutor_backend.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

/**
 * A single dated class occurrence, expanded from a monthly contract's recurring
 * weekly schedule. Contracts store "every Tuesday 5pm"; students and tutors need
 * "Tuesday 18 Aug, 5pm" — this is that flattened view.
 */
@Data
@Builder
public class SessionResponse {

    /** Stable synthetic id derived from contract + date + start time. */
    private UUID bookingId;
    private UUID contractId;

    private UUID tutorId;
    private String tutorName;
    private UUID studentId;
    private String studentName;

    private String subject;
    private LocalDate slotDate;
    private LocalTime startTime;
    private LocalTime endTime;

    /** UPCOMING | COMPLETED */
    private String status;

    private String meetingLink;
    private String meetingPassword;

    private LocalDateTime createdAt;
}
