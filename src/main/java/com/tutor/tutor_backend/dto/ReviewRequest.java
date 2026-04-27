package com.tutor.tutor_backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class ReviewRequest {
    @NotNull(message = "Tutor ID is required")
    private UUID tutorId;
    
    @NotNull(message = "Rating is required")
    @Min(1)
    @Max(5)
    private Integer rating;
    
    private String comment;
}
