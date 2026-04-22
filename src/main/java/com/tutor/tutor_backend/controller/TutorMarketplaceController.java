package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.dto.MarketplaceTutorResponse;
import com.tutor.tutor_backend.entity.TutorProfile;
import com.tutor.tutor_backend.security.CustomUserDetails;

import com.tutor.tutor_backend.entity.TutorProfile;
import com.tutor.tutor_backend.security.CustomUserDetails;

import com.tutor.tutor_backend.repository.TutorProfileRepository;
import com.tutor.tutor_backend.service.S3Service;
import com.tutor.tutor_backend.service.TutorMarketplaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tutors")
@RequiredArgsConstructor
public class TutorMarketplaceController {

    private final TutorMarketplaceService tutorMarketplaceService;
    private final TutorProfileRepository tutorProfileRepository;
    private final S3Service s3Service;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<MarketplaceTutorResponse>>> searchTutors(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String subject,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<MarketplaceTutorResponse> result = tutorMarketplaceService.searchTutors(
                search, subject, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MarketplaceTutorResponse>> getTutorDetails(
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(tutorMarketplaceService.getTutorById(id)));
    }

    @GetMapping("/profile")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<MarketplaceTutorResponse>> getOwnProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(tutorMarketplaceService.getProfileByUserId(userDetails.getId())));
    }

    @PutMapping("/profile")
    @PreAuthorize("hasRole('TEACHER')")
    @Transactional
    public ResponseEntity<ApiResponse<String>> updateProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) String bio,
            @RequestParam(required = false) String tagline,
            @RequestParam(required = false) Integer experienceYears,
            @RequestParam(required = false) Double hourlyRate,
            @RequestParam(required = false) List<String> subjects,
            @RequestParam(required = false) MultipartFile image) {

        TutorProfile profile = tutorProfileRepository.findByUserId(userDetails.getId())
                .orElseThrow(() -> new RuntimeException("Profile not found"));

        if (bio != null)
            profile.setBio(bio);
        if (tagline != null)
            profile.setTagline(tagline);
        if (experienceYears != null)
            profile.setExperienceYears(experienceYears);
        if (hourlyRate != null)
            profile.setHourlyRate(hourlyRate);
        if (subjects != null) {
            profile.getSubjects().clear();
            profile.getSubjects().addAll(subjects);
        }

        if (image != null && !image.isEmpty()) {
            // Delete old image if it exists
            if (profile.getProfileImageUrl() != null) {
                s3Service.deleteFile(profile.getProfileImageUrl());
            }
            String imageUrl = s3Service.uploadProfileImage(image);
            profile.setProfileImageUrl(imageUrl);
        }

        tutorProfileRepository.save(profile);
        return ResponseEntity.ok(ApiResponse.success("Profile updated successfully"));
    }
}
