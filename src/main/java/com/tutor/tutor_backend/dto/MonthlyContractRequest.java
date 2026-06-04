package com.tutor.tutor_backend.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Data
public class MonthlyContractRequest {

    @NotNull(message = "Tutor ID is required")
    private UUID tutorId;

    @NotEmpty(message = "You must select at least one schedule slot")
    private List<ScheduleItem> schedules;

    @Data
    public static class ScheduleItem {
        @NotNull(message = "Day of week is required")
        private DayOfWeek dayOfWeek;

        @NotNull(message = "Start time is required")
        private LocalTime startTime;

        @NotNull(message = "End time is required")
        private LocalTime endTime;
    }
}
