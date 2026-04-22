package com.tutor.tutor_backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class BookSlotRequest {

    @NotNull(message = "Slot ID is required")
    private UUID slotId;

    /** Optional — student may book without selecting a package */
    private UUID packageId;
}
