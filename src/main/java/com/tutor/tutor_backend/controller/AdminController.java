package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.dto.MessageResponse;
import com.tutor.tutor_backend.dto.UserActivityDto;
import com.tutor.tutor_backend.dto.UserDto;
import com.tutor.tutor_backend.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    @GetMapping
    public ApiResponse<List<UserDto>> getAllUsers() {
        return adminService.getAllUsers();
    }

    @PutMapping("/{id}/block")
    public ApiResponse<MessageResponse> blockUser(@PathVariable UUID id) {
        return adminService.blockUser(id);
    }

    @PutMapping("/{id}/unblock")
    public ApiResponse<MessageResponse> unblockUser(@PathVariable UUID id) {
        return adminService.unblockUser(id);
    }

    @GetMapping("/{id}/activities")
    public ApiResponse<List<UserActivityDto>> getUserActivity(@PathVariable UUID id) {
        return adminService.getUserActivity(id);
    }
}
