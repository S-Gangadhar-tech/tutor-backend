package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.dto.MessageResponse;
import com.tutor.tutor_backend.dto.UserActivityDto;
import com.tutor.tutor_backend.dto.UserDto;
import org.springframework.security.authentication.BadCredentialsException;
import com.tutor.tutor_backend.entity.User;
import com.tutor.tutor_backend.repository.UserActivityRepository;
import com.tutor.tutor_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {

    private final UserRepository userRepository;
    private final UserActivityRepository userActivityRepository;

    @Transactional(readOnly = true)
    public ApiResponse<List<UserDto>> getAllUsers() {
        List<UserDto> users = userRepository.findAll().stream()
                .map(this::mapToUserDto)
                .collect(Collectors.toList());
        return ApiResponse.success(users, "Users retrieved successfully");
    }

    @Transactional
    public ApiResponse<MessageResponse> blockUser(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BadCredentialsException("User not found"));
        user.setBlocked(true);
        userRepository.save(user);
        log.info("User blocked by admin: {}", user.getEmail());
        return ApiResponse.success(new MessageResponse("User blocked successfully"), "Success");
    }

    @Transactional
    public ApiResponse<MessageResponse> unblockUser(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BadCredentialsException("User not found"));
        user.setBlocked(false);
        userRepository.save(user);
        log.info("User unblocked by admin: {}", user.getEmail());
        return ApiResponse.success(new MessageResponse("User unblocked successfully"), "Success");
    }

    @Transactional(readOnly = true)
    public ApiResponse<List<UserActivityDto>> getUserActivity(UUID id) {
        List<UserActivityDto> activities = userActivityRepository.findByUserIdOrderByCreatedAtDesc(id).stream()
                .map(activity -> UserActivityDto.builder()
                        .id(activity.getId())
                        .action(activity.getAction())
                        .details(activity.getDetails())
                        .createdAt(activity.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
        return ApiResponse.success(activities, "Activity retrieved successfully");
    }

    private UserDto mapToUserDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole().name())
                .provider(user.getProvider())
                .verificationStatus(user.getVerificationStatus() != null ? user.getVerificationStatus().name() : "NOT_STARTED")
                .isBlocked(user.isBlocked())
                .build();
    }
}
