package com.tutor.tutor_backend.controller;

import com.tutor.tutor_backend.dto.ApiResponse;
import com.tutor.tutor_backend.dto.ChatMessageResponse;
import com.tutor.tutor_backend.dto.ConversationResponse;
import com.tutor.tutor_backend.security.CustomUserDetails;
import com.tutor.tutor_backend.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @PostMapping("/{receiverId}")
    public ResponseEntity<ApiResponse<ChatMessageResponse>> sendMessage(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID receiverId,
            @RequestBody String content) {
        
        // Remove potential JSON quotes if content is sent as plain string in body
        String cleanContent = content;
        if (content.startsWith("\"") && content.endsWith("\"")) {
            cleanContent = content.substring(1, content.length() - 1);
        }
            
        ChatMessageResponse response = messageService.sendMessage(userDetails.getId(), receiverId, cleanContent);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{otherUserId}")
    public ResponseEntity<ApiResponse<List<ChatMessageResponse>>> getChatHistory(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID otherUserId) {
        List<ChatMessageResponse> history = messageService.getChatHistory(userDetails.getId(), otherUserId);
        return ResponseEntity.ok(ApiResponse.success(history));
    }

    @GetMapping("/conversations")
    public ResponseEntity<ApiResponse<List<ConversationResponse>>> getConversations(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        List<ConversationResponse> conversations = messageService.getConversations(userDetails.getId());
        return ResponseEntity.ok(ApiResponse.success(conversations));
    }

    @PutMapping("/{otherUserId}/read")
    public ResponseEntity<ApiResponse<String>> markAsRead(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID otherUserId) {
        messageService.markAsRead(userDetails.getId(), otherUserId);
        return ResponseEntity.ok(ApiResponse.success("Messages marked as read"));
    }
}
