package com.tutor.tutor_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionStatsDto {
    private BigDecimal totalRevenue;
    private Long totalTransactions;
    private Long activeContracts;
    private Long pendingPayments;
}
