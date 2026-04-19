package com.tutor.tutor_backend.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class AdminTutorListResponse {

    private UUID id;
    private String firstName;
    private String lastName;
    private String email;
    private String verificationStatus;
    private LocalDateTime createdAt;

    // Profile fields (may be null if onboarding not started)
    private List<String> subjects;
    private String bio;
    private String languageProficiency;
    private Double hourlyRate;
    private boolean hasAadhar;
    private boolean hasMTechCert;
    private boolean hasTeachingEligibilityCert;
    private LocalDateTime profileUpdatedAt;

    // Booked slot info (present when status = SLOT_BOOKED or later)
    private BookedSlotDto bookedSlot;

    @Data
    @Builder
    public static class BookedSlotDto {
        private UUID slotId;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String meetingLink;
    }
}
