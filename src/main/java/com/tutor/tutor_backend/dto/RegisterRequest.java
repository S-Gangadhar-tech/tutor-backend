package com.tutor.tutor_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "First name is required")
    private String firstName;

    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters")
    private String password;

    // Only STUDENT and TEACHER can self-register. ADMIN is created via bootstrap only.
    @NotBlank(message = "Role is required")
    @Pattern(
        regexp = "(?i)STUDENT|TEACHER",
        message = "Role must be either STUDENT or TEACHER"
    )
    private String role;
}

