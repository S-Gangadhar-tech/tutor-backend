package com.tutor.tutor_backend.dto;

import com.tutor.tutor_backend.entity.MonthlyContract;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class MonthlyContractResponse {
    private UUID id;
    private UUID tutorId;
    private String tutorName;
    private String tutorEmail;
    private UUID studentId;
    private String studentName;
    private String studentEmail;
    
    private String subject;
    private BigDecimal monthlyFee;
    private MonthlyContract.ContractStatus status;
    private LocalDate startDate;
    private LocalDate endDate;
    
    private String razorpayOrderId;

    private String meetingLink;
    private String meetingPassword;

    private List<ScheduleItem> schedules;
    private LocalDateTime createdAt;

    @Data
    @Builder
    public static class ScheduleItem {
        private UUID id;
        private DayOfWeek dayOfWeek;
        private LocalTime startTime;
        private LocalTime endTime;
    }
}
