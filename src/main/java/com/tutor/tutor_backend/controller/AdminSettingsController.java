package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.dto.PlatformSettingsDto;
import com.tutor.tutor_backend.service.AdminSettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/settings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminSettingsController {

    private final AdminSettingsService adminSettingsService;

    @GetMapping
    public ResponseEntity<ApiResponse<PlatformSettingsDto>> getSettings() {
        return ResponseEntity.ok(ApiResponse.success(adminSettingsService.getSettings(), "Settings fetched successfully"));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<PlatformSettingsDto>> updateSettings(@RequestBody PlatformSettingsDto request) {
        return ResponseEntity.ok(ApiResponse.success(adminSettingsService.updateSettings(request), "Settings updated successfully"));
    }
}
