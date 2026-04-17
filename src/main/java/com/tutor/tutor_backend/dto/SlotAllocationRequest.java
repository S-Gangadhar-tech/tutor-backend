package com.tutor.tutor_backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
public class SlotAllocationRequest {

    @NotNull(message = "Tutor ID is required")
    private UUID tutorId;

    @NotNull(message = "Slots are required")
    private List<SlotDto> slots;

    @Data
    public static class SlotDto {
        @NotNull
        private LocalDateTime startTime;
        
        @NotNull
        private LocalDateTime endTime;
        
        private String meetingLink;
        
        private String meetingPassword;
    }
}
