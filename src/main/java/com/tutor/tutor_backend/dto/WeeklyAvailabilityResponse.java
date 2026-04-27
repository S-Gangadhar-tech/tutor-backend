package com.tutor.tutor_backend.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class WeeklyAvailabilityResponse {
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    
    // Whether this specific time block is available (not booked by an active contract)
    @com.fasterxml.jackson.annotation.JsonProperty("isAvailable")
    private boolean isAvailable;
}
