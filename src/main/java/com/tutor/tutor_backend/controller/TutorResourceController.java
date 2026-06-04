package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.entity.TutorResource;
import com.tutor.tutor_backend.security.CustomUserDetails;
import com.tutor.tutor_backend.service.TutorResourceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tutor/resources")
@RequiredArgsConstructor
public class TutorResourceController {

    private final TutorResourceService resourceService;

    @GetMapping
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<List<TutorResource>>> getResources(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                resourceService.getTutorResources(userDetails.getId()),
                "Resources retrieved successfully"
        ));
    }

    @PostMapping
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<TutorResource>> uploadResource(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success(
                resourceService.uploadResource(userDetails.getId(), file),
                "Resource uploaded successfully"
        ));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<String>> deleteResource(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID id) {
        resourceService.deleteResource(userDetails.getId(), id);
        return ResponseEntity.ok(ApiResponse.success("Resource deleted successfully"));
    }
}
