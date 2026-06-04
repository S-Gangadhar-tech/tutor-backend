package com.tutor.tutor_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDto {
    private UUID id;
    private String studentName;
    private String studentEmail;
    private String tutorName;
    private String tutorEmail;
    private String subject;
    private BigDecimal amount;
    private String status;
    private String paymentId;
    private LocalDateTime date;
}
