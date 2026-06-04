package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.dto.TransactionDto;
import com.tutor.tutor_backend.dto.TransactionStatsDto;
import com.tutor.tutor_backend.service.AdminTransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/transactions")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminTransactionController {

    private final AdminTransactionService transactionService;

    @GetMapping
    public ApiResponse<Page<TransactionDto>> getTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status) {
        return transactionService.getTransactions(page, size, search, status);
    }

    @GetMapping("/stats")
    public ApiResponse<TransactionStatsDto> getTransactionStats() {
        return transactionService.getTransactionStats();
    }
}
