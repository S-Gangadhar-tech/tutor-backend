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
import java.util.Map;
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

    /**
     * Tells the client which gateway to use before it reaches the payment step.
     * Lets the UI open a real Razorpay checkout in production while still working
     * against the dummy provider locally, with no code difference between the two.
     */
    @GetMapping("/student/payment-config")
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<Map<String, String>>> getPaymentConfig() {
        return ResponseEntity.ok(ApiResponse.success(
                Map.of("provider", bookingSystemService.getPaymentProvider()),
                "Payment configuration retrieved"));
    }

    @PostMapping("/student/contracts/create-order")
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<CreateOrderResponse>> createMonthlyContract(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody MonthlyContractRequest request) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.createMonthlyContractOrder(userDetails.getId(), request),
                "Order created for monthly contract"));
    }

    /** Resume checkout for a contract left in PENDING_PAYMENT. */
    @PostMapping("/student/contracts/{id}/retry-payment")
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<CreateOrderResponse>> retryPayment(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID id) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.retryPayment(userDetails.getId(), id),
                "Payment order recreated"));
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

    // ── CLASS DELIVERY: Dated sessions & meeting links ───────────

    /**
     * Upcoming and past classes for the signed-in student, expanded from the
     * recurring weekly schedule of every ACTIVE/COMPLETED contract.
     */
    @GetMapping("/student/bookings")
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<List<SessionResponse>>> getStudentSessions(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.getStudentSessions(userDetails.getId()),
                "Student sessions retrieved"));
    }

    @GetMapping("/tutor/sessions")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<List<SessionResponse>>> getTutorSessions(
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.getTutorSessions(userDetails.getId()),
                "Tutor sessions retrieved"));
    }

    @PutMapping("/tutor/contracts/{id}/meeting-link")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<MonthlyContractResponse>> setMeetingLink(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID id,
            @Valid @RequestBody MeetingLinkRequest request) {

        return ResponseEntity.ok(ApiResponse.success(
                bookingSystemService.setMeetingLink(userDetails.getId(), id,
                        request.getMeetingLink(), request.getMeetingPassword()),
                "Class link updated"));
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
