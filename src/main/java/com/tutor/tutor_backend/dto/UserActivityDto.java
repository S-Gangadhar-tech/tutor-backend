package com.tutor.tutor_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
public class UserActivityDto {
    private UUID id;
    private String action;
    private String details;
    private LocalDateTime createdAt;
}
