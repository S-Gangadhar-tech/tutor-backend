package com.tutor.tutor_backend.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateUserSettingsRequest {
    @NotBlank(message = "First name is required")
    private String firstName;
    
    private String lastName;
}
