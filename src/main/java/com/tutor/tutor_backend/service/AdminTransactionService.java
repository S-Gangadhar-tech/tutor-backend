package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.dto.TransactionDto;
import com.tutor.tutor_backend.dto.TransactionStatsDto;
import com.tutor.tutor_backend.entity.MonthlyContract;
import com.tutor.tutor_backend.repository.MonthlyContractRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class AdminTransactionService {

    private final MonthlyContractRepository contractRepository;

    public ApiResponse<Page<TransactionDto>> getTransactions(int page, int size, String search, String status) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        MonthlyContract.ContractStatus contractStatus = null;
        if (status != null && !status.trim().isEmpty() && !status.equalsIgnoreCase("ALL")) {
            try {
                contractStatus = MonthlyContract.ContractStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                // Ignore invalid status
            }
        }

        String searchQuery = (search != null && !search.trim().isEmpty()) ? search.trim() : "";

        Page<MonthlyContract> contractsPage = contractRepository.findTransactions(contractStatus, searchQuery,
                pageable);

        Page<TransactionDto> dtoPage = contractsPage.map(this::mapToTransactionDto);

        return ApiResponse.success(dtoPage, "Transactions retrieved successfully");
    }

    public ApiResponse<TransactionStatsDto> getTransactionStats() {
        TransactionStatsDto stats = contractRepository.getTransactionStats();

        // Handle potential nulls from aggregation if table is empty
        if (stats == null) {
            stats = new TransactionStatsDto(BigDecimal.ZERO, 0L, 0L, 0L);
        } else {
            if (stats.getTotalRevenue() == null)
                stats.setTotalRevenue(BigDecimal.ZERO);
            if (stats.getTotalTransactions() == null)
                stats.setTotalTransactions(0L);
            if (stats.getActiveContracts() == null)
                stats.setActiveContracts(0L);
            if (stats.getPendingPayments() == null)
                stats.setPendingPayments(0L);
        }

        return ApiResponse.success(stats, "Transaction stats retrieved successfully");
    }

    private TransactionDto mapToTransactionDto(MonthlyContract contract) {
        return TransactionDto.builder()
                .id(contract.getId())
                .studentName(contract.getStudent().getFirstName()
                        + (contract.getStudent().getLastName() != null ? " " + contract.getStudent().getLastName()
                                : ""))
                .studentEmail(contract.getStudent().getEmail())
                .tutorName(contract.getTutor().getFirstName()
                        + (contract.getTutor().getLastName() != null ? " " + contract.getTutor().getLastName() : ""))
                .tutorEmail(contract.getTutor().getEmail())
                .subject(contract.getSubject())
                .amount(contract.getMonthlyFee())
                .status(contract.getStatus().name())
                .paymentId(contract.getPaymentId())
                .date(contract.getCreatedAt())
                .build();
    }
}
