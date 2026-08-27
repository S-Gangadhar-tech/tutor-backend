package com.tutor.tutor_backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class VerifyNowRequest {
    @NotBlank(message = "Government ID URL is required")
    private String governmentIdUrl;
}
