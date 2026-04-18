package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.AdminTutorListResponse;
import com.tutor.tutor_backend.dto.MessageResponse;
import com.tutor.tutor_backend.dto.SlotAllocationRequest;
import com.tutor.tutor_backend.dto.SlotBookingRequest;
import com.tutor.tutor_backend.dto.TutorOnboardingRequest;
import com.tutor.tutor_backend.entity.TutorVerificationStatus;
import com.tutor.tutor_backend.entity.VerificationSlot;
import com.tutor.tutor_backend.security.CustomUserDetails;
import com.tutor.tutor_backend.service.TutorVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
public class TutorVerificationController {

    private final TutorVerificationService tutorVerificationService;

    // --- Tutor Endpoints ---

    @PostMapping("/tutor/onboarding")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<MessageResponse> submitOnboarding(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody TutorOnboardingRequest request) {
        
        tutorVerificationService.submitOnboardingDetails(userDetails.getId(), request);
        return ResponseEntity.ok(new MessageResponse("Onboarding details submitted successfully"));
    }

    @GetMapping("/tutor/available-slots")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<List<VerificationSlot>> getAvailableSlots(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        
        List<VerificationSlot> slots = tutorVerificationService.getAvailableSlotsForTutor(userDetails.getId());
        return ResponseEntity.ok(slots);
    }

    @PostMapping("/tutor/book-slot")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<MessageResponse> bookSlot(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody SlotBookingRequest request) {
        
        tutorVerificationService.bookSlot(userDetails.getId(), request);
        return ResponseEntity.ok(new MessageResponse("Slot booked successfully"));
    }

    // --- Admin Endpoints ---

    @GetMapping("/admin/tutors")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<AdminTutorListResponse>> getTutors(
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
        
        return ResponseEntity.ok(result);
    }

    @PostMapping("/admin/tutor/allocate-slots")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MessageResponse> allocateSlots(
            @Valid @RequestBody SlotAllocationRequest request) {

        tutorVerificationService.allocateSlots(request);
        return ResponseEntity.ok(new MessageResponse("Slots allocated successfully"));
    }

    @PostMapping("/admin/tutor/{tutorId}/verify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MessageResponse> verifyTutor(
            @PathVariable UUID tutorId) {

        tutorVerificationService.verifyTutor(tutorId);
        return ResponseEntity.ok(new MessageResponse("Tutor verified successfully"));
    }

    @PostMapping("/admin/tutor/{tutorId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MessageResponse> rejectTutor(
            @PathVariable UUID tutorId) {

        tutorVerificationService.rejectTutor(tutorId);
        return ResponseEntity.ok(new MessageResponse("Tutor rejected successfully"));
    }
}
