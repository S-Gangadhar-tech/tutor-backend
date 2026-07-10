package com.tutor.tutor_backend.service;

import com.tutor.tutor_backend.dto.ChatMessageResponse;
import com.tutor.tutor_backend.dto.ConversationResponse;
import com.tutor.tutor_backend.entity.Message;
import com.tutor.tutor_backend.entity.TutorProfile;
import com.tutor.tutor_backend.entity.User;
import com.tutor.tutor_backend.repository.MessageRepository;
import com.tutor.tutor_backend.repository.TutorProfileRepository;
import com.tutor.tutor_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final TutorProfileRepository tutorProfileRepository;

    @Transactional
    public ChatMessageResponse sendMessage(UUID senderId, UUID receiverId, String content) {
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new RuntimeException("Sender not found"));
        User receiver = userRepository.findById(receiverId)
                .orElseThrow(() -> new RuntimeException("Receiver not found"));

        Message message = Message.builder()
                .sender(sender)
                .receiver(receiver)
                .content(content)
                .isRead(false)
                .build();

        Message saved = messageRepository.save(message);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getChatHistory(UUID u1, UUID u2) {
        return messageRepository.findChatHistory(u1, u2).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ConversationResponse> getConversations(UUID userId) {
        return messageRepository.findRecentConversations(userId).stream()
                .map(m -> {
                    User other = m.getSender().getId().equals(userId) ? m.getReceiver() : m.getSender();
                    String imageUrl = java.util.Optional.ofNullable(other.getTutorProfile())
                            .map(TutorProfile::getProfileImageUrl)
                            .orElse(null);

                    return ConversationResponse.builder()
                            .otherUserId(other.getId())
                            .otherUserFirstName(other.getFirstName())
                            .otherUserLastName(other.getLastName())
                            .otherUserProfileImageUrl(imageUrl)
                            .lastMessage(m.getContent())
                            .lastMessageTimestamp(m.getCreatedAt())
                            .unreadCount(messageRepository.countUnreadMessages(userId, other.getId()))
                            .build();
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public void markAsRead(UUID userId, UUID otherId) {
        List<Message> unread = messageRepository.findChatHistory(userId, otherId).stream()
                .filter(m -> m.getReceiver().getId().equals(userId) && !m.isRead())
                .collect(Collectors.toList());
        unread.forEach(m -> m.setRead(true));
        messageRepository.saveAll(unread);
    }

    private ChatMessageResponse mapToResponse(Message m) {
        return ChatMessageResponse.builder()
                .id(m.getId())
                .senderId(m.getSender().getId())
                .receiverId(m.getReceiver().getId())
                .content(m.getContent())
                .isRead(m.isRead())
                .createdAt(m.getCreatedAt())
                .build();
    }
}
