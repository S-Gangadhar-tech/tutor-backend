package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.entity.Review;
import com.tutor.tutor_backend.entity.User;
import com.tutor.tutor_backend.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping("/{tutorId}")
    public ResponseEntity<ApiResponse<Review>> submitReview(
            @AuthenticationPrincipal User student,
            @PathVariable UUID tutorId,
            @RequestParam int rating,
            @RequestParam(required = false) String comment) {

        Review review = reviewService.submitReview(student, tutorId, rating, comment);
        return ResponseEntity.ok(ApiResponse.success(review));
    }

    @GetMapping("/tutor/{tutorId}")
    public ResponseEntity<ApiResponse<List<Review>>> getTutorReviews(
            @PathVariable UUID tutorId) {
        return ResponseEntity.ok(ApiResponse.success(reviewService.getTutorReviews(tutorId)));
    }
}
