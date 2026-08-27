package com.tutor.tutor_backend.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Data
public class MonthlyContractRequest {

    @NotNull(message = "Tutor ID is required")
    private UUID tutorId;

    private String durationType; // WEEK, TWO_WEEKS, MONTH, CUSTOM

    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    @NotNull(message = "Hours per day is required")
    private Integer hoursPerDay;

    @NotNull(message = "Time slot is required")
    private LocalTime timeSlot;

    private List<LocalDate> expectedHolidays;
}
