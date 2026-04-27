package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.*;
import com.tutor.tutor_backend.entity.MonthlyContract;
import com.tutor.tutor_backend.security.CustomUserDetails;
import com.tutor.tutor_backend.service.BookingSystemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/booking")
@RequiredArgsConstructor
@Slf4j
public class BookingController {

    private final BookingSystemService bookingSystemService;

    // ── TUTOR: Base Availability ─────────────────────────────────

    @GetMapping("/tutor/availability")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<List<AvailabilityResponse>>> getAvailability(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.getAvailability(userDetails.getId()),
                "Availability retrieved"));
    }

    @PutMapping("/tutor/availability")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<List<AvailabilityResponse>>> setAvailability(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody List<AvailabilityRequest> requests) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.setAvailability(userDetails.getId(), requests),
                "Availability updated"));
    }

    // ── PUBLIC: Browse Availability ──────────────────────────────

    @GetMapping("/student/tutors/{tutorId}/availability-status")
    public ResponseEntity<ApiResponse<List<WeeklyAvailabilityResponse>>> getStudentAvailableSchedules(
            @PathVariable UUID tutorId) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.getStudentAvailableSchedules(tutorId),
                "Available schedules retrieved"));
    }

    // ── STUDENT: Book & Pay ──────────────────────────────────────

    @PostMapping("/student/contracts/create-order")
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<CreateOrderResponse>> createMonthlyContract(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody MonthlyContractRequest request) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.createMonthlyContractOrder(userDetails.getId(), request),
                "Order created for monthly contract"));
    }

    @PostMapping("/student/contracts/verify")
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<MonthlyContractResponse>> verifyPayment(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody VerifyPaymentRequest request) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.verifyPayment(request),
                "Payment verified and contract activated"));
    }

    // ── DASHBOARD: View Contracts ────────────────────────────────

    @GetMapping("/student/contracts")
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<List<MonthlyContractResponse>>> getStudentContracts(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.getStudentContracts(userDetails.getId()),
                "Student contracts retrieved"));
    }

    @GetMapping("/tutor/contracts")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<List<MonthlyContractResponse>>> getTutorContracts(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.getTutorContracts(userDetails.getId()),
                "Tutor contracts retrieved"));
    }

    @GetMapping("/tutor/earnings")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<TutorEarningsResponse>> getTutorEarnings(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.getTutorEarnings(userDetails.getId()),
                "Tutor earnings retrieved"));
    }

    @PutMapping("/student/contracts/{id}/cancel")
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<MonthlyContractResponse>> cancelContract(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.updateContractStatus(userDetails.getId(), id, MonthlyContract.ContractStatus.CANCELLED),
                "Contract cancelled"));
    }

    @PutMapping("/student/contracts/{id}/refund")
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<MonthlyContractResponse>> requestRefund(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.updateContractStatus(userDetails.getId(), id, MonthlyContract.ContractStatus.REFUND_REQUESTED),
                "Refund requested"));
    }

    @PutMapping("/student/contracts/{id}/replace")
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<MonthlyContractResponse>> requestReplacement(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.updateContractStatus(userDetails.getId(), id, MonthlyContract.ContractStatus.REPLACEMENT_REQUESTED),
                "Replacement requested"));
    }
}
