package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.dto.MarketplaceTutorResponse;
import com.tutor.tutor_backend.security.CustomUserDetails;
import com.tutor.tutor_backend.service.SavedTutorService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/student/saved-tutors")
@RequiredArgsConstructor
public class SavedTutorController {

    private final SavedTutorService savedTutorService;

    @PostMapping("/{tutorId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<String>> saveTutor(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID tutorId) {
        savedTutorService.saveTutor(userDetails.getId(), tutorId);
        return ResponseEntity.ok(ApiResponse.success("Tutor saved successfully"));
    }

    @DeleteMapping("/{tutorId}")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<String>> removeSavedTutor(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID tutorId) {
        savedTutorService.removeSavedTutor(userDetails.getId(), tutorId);
        return ResponseEntity.ok(ApiResponse.success("Tutor removed from saved list"));
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<Page<MarketplaceTutorResponse>>> getSavedTutors(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<MarketplaceTutorResponse> result = savedTutorService.getSavedTutors(
                userDetails.getId(), PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{tutorId}/status")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> checkSavedStatus(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID tutorId) {
        boolean isSaved = savedTutorService.isTutorSaved(userDetails.getId(), tutorId);
        return ResponseEntity.ok(ApiResponse.success(Map.of("isSaved", isSaved)));
    }
}
