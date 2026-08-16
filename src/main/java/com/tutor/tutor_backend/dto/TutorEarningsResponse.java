package com.tutor.tutor_backend.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class TutorEarningsResponse {

    /** Contract value before the platform's cut. */
    private BigDecimal grossEarnings;

    /** COMMISSION_RATE from platform settings, as a percentage (e.g. 10 == 10%). */
    private BigDecimal commissionRate;

    /** The platform's cut of {@link #grossEarnings}. */
    private BigDecimal platformFee;

    /** All figures below are net of commission — what the tutor actually receives. */
    private BigDecimal totalEarnings;
    private BigDecimal thisMonthEarnings;
    private int activeSubscriptions;
    private BigDecimal monthlyProjectedEarnings;
    private BigDecimal availableBalance;

    private List<MonthlyContractResponse> recentContracts;
}
