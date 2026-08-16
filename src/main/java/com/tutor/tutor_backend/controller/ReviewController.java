package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.dto.ReviewEligibilityResponse;
import com.tutor.tutor_backend.dto.ReviewRequest;
import com.tutor.tutor_backend.dto.ReviewResponse;
import com.tutor.tutor_backend.security.CustomUserDetails;
import com.tutor.tutor_backend.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_STUDENT', 'STUDENT')")
    public ResponseEntity<ApiResponse<ReviewResponse>> submitReview(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ReviewRequest request) {

        ReviewResponse response = reviewService.submitReview(
                userDetails.getId(), 
                request.getTutorId(), 
                request.getRating(), 
                request.getComment());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/tutor/{tutorId}")
    public ResponseEntity<ApiResponse<List<ReviewResponse>>> getTutorReviews(
            @PathVariable UUID tutorId) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getTutorReviews(tutorId)));
    }

    /**
     * Whether the caller may review this tutor. Public so the tutor profile page can
     * render for signed-out visitors too — they simply get {@code canReview: false}.
     */
    @GetMapping("/can-review/{tutorId}")
    public ResponseEntity<ApiResponse<ReviewEligibilityResponse>> canReview(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID tutorId) {

        if (userDetails == null) {
            return ResponseEntity.ok(ApiResponse.success(ReviewEligibilityResponse.builder()
                    .canReview(false)
                    .hasReviewed(false)
                    .build()));
        }
        return ResponseEntity.ok(ApiResponse.success(
                reviewService.getEligibility(userDetails.getId(), tutorId)));
    }
}
