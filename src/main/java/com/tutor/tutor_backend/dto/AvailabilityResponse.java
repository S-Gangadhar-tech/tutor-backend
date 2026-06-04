package com.tutor.tutor_backend.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AvailabilityResponse {

    private UUID id;
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    @com.fasterxml.jackson.annotation.JsonProperty("isActive")
    private boolean isActive;
}
