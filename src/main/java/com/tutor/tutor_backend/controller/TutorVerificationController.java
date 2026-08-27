package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.AdminTutorListResponse;
import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.dto.SlotAllocationRequest;
import com.tutor.tutor_backend.dto.SlotBookingRequest;
import com.tutor.tutor_backend.dto.TutorOnboardingRequest;
import com.tutor.tutor_backend.entity.TutorVerificationStatus;
import com.tutor.tutor_backend.entity.VerificationSlot;
import com.tutor.tutor_backend.security.CustomUserDetails;
import com.tutor.tutor_backend.service.TutorVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
public class TutorVerificationController {

    private final TutorVerificationService tutorVerificationService;

    // --- Tutor Endpoints ---

    @PostMapping("/tutor/onboarding")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<String>> submitOnboarding(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody TutorOnboardingRequest request) {
        
        tutorVerificationService.submitOnboardingDetails(userDetails.getId(), request);
        return ResponseEntity.ok(ApiResponse.success("Onboarding details submitted successfully"));
    }

    @PostMapping("/tutor/verify-now")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<String>> verifyNow(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody com.tutor.tutor_backend.dto.VerifyNowRequest request) {
        
        tutorVerificationService.triggerVerifyNowEmail(userDetails.getId(), request.getGovernmentIdUrl());
        return ResponseEntity.ok(ApiResponse.success("Verification request sent successfully"));
    }

    @GetMapping("/tutor/available-slots")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<List<VerificationSlot>>> getAvailableSlots(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        
        List<VerificationSlot> slots = tutorVerificationService.getAvailableSlotsForTutor(userDetails.getId());
        return ResponseEntity.ok(ApiResponse.success(slots, "Available slots retrieved successfully"));
    }

    @PostMapping("/tutor/book-slot")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<String>> bookSlot(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody SlotBookingRequest request) {
        
        tutorVerificationService.bookSlot(userDetails.getId(), request);
        return ResponseEntity.ok(ApiResponse.success("Slot booked successfully"));
    }

    // --- Admin Endpoints ---

    @GetMapping("/admin/tutors")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<AdminTutorListResponse>>> getTutors(
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        TutorVerificationStatus statusEnum = null;
        if (status != null && !status.isBlank()) {
            statusEnum = TutorVerificationStatus.valueOf(status.toUpperCase());
        }
        Pageable pageable = PageRequest.of(page, size);
        Page<AdminTutorListResponse> result =
                tutorVerificationService.getTutorsByStatus(statusEnum, search, pageable);
        
        log.info("Admin Fetch Tutors - Status: {}, Total Found: {}", status, result.getTotalElements());
        
        return ResponseEntity.ok(ApiResponse.success(result, "Tutors retrieved successfully"));
    }

    @PostMapping("/admin/tutor/allocate-slots")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> allocateSlots(
            @Valid @RequestBody SlotAllocationRequest request) {

        tutorVerificationService.allocateSlots(request);
        return ResponseEntity.ok(ApiResponse.success("Slots allocated successfully"));
    }

    @PostMapping("/admin/tutor/{tutorId}/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> verifyTutor(
            @PathVariable UUID tutorId) {

        tutorVerificationService.verifyTutor(tutorId);
        return ResponseEntity.ok(ApiResponse.success("Tutor verified successfully"));
    }

    @PostMapping("/admin/tutor/{tutorId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> rejectTutor(
            @PathVariable UUID tutorId) {

        tutorVerificationService.rejectTutor(tutorId);
        return ResponseEntity.ok(ApiResponse.success("Tutor rejected successfully"));
    }
}
