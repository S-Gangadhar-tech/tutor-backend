package com.tutor.tutor_backend.repository;

import com.tutor.tutor_backend.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {

    @Query("SELECT m FROM Message m WHERE (m.sender.id = :u1 AND m.receiver.id = :u2) OR (m.sender.id = :u2 AND m.receiver.id = :u1) ORDER BY m.createdAt ASC")
    List<Message> findChatHistory(@Param("u1") UUID u1, @Param("u2") UUID u2);

    @Query(value = "SELECT DISTINCT ON (LEAST(sender_id, receiver_id), GREATEST(sender_id, receiver_id)) * " +
                   "FROM messages " +
                   "WHERE sender_id = :userId OR receiver_id = :userId " +
                   "ORDER BY LEAST(sender_id, receiver_id), GREATEST(sender_id, receiver_id), created_at DESC", 
           nativeQuery = true)
    List<Message> findRecentConversations(@Param("userId") UUID userId);

    @Query("SELECT COUNT(m) FROM Message m WHERE m.receiver.id = :userId AND m.sender.id = :otherId AND m.isRead = false")
    long countUnreadMessages(@Param("userId") UUID userId, @Param("otherId") UUID otherId);
}
