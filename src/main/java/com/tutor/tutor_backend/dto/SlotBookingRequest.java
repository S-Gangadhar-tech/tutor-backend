package com.tutor.tutor_backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class SlotBookingRequest {

    @NotNull(message = "Slot ID is required")
    private UUID slotId;
}
