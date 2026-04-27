package com.tutor.tutor_backend.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class TutorEarningsResponse {
    private BigDecimal totalEarnings;
    private BigDecimal thisMonthEarnings;
    private int activeSubscriptions;
    private BigDecimal monthlyProjectedEarnings;
    private BigDecimal availableBalance;
    private List<MonthlyContractResponse> recentContracts;
}
