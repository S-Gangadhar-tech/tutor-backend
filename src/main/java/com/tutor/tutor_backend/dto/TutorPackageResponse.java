package com.tutor.tutor_backend.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class TutorPackageResponse {

    private UUID id;
    private String name;
    private String description;
    private BigDecimal price;
    private Integer sessions;
    private boolean isActive;
}
