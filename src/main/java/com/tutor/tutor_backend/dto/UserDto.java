package com.tutor.tutor_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
public class UserDto {

    private UUID id;
    private String email;
    private String firstName;
    private String lastName;
    private String role;
    private String provider;
    private String verificationStatus;

    @JsonProperty("isBlocked")
    private boolean isBlocked;
}
