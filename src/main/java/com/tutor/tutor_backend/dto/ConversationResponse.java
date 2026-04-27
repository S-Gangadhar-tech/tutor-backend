package com.tutor.tutor_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationResponse {
    private UUID otherUserId;
    private String otherUserFirstName;
    private String otherUserLastName;
    private String otherUserProfileImageUrl;
    private String lastMessage;
    private LocalDateTime lastMessageTimestamp;
    private long unreadCount;
}
