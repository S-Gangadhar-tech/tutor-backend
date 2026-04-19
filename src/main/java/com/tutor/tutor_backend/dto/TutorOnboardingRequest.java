package com.tutor.tutor_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class TutorOnboardingRequest {

    @NotEmpty(message = "At least one subject is required")
    private List<String> subjects;

    private boolean hasAadhar;
    private boolean hasMTechCert;
    private boolean hasTeachingEligibilityCert;

    @NotBlank(message = "Language proficiency is required")
    private String languageProficiency;

    private String bio;
    
    private Double hourlyRate;
}
