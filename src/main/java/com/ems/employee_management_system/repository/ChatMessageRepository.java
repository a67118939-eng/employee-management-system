package com.ems.employee_management_system.repository;

import com.ems.employee_management_system.entity.ChatMessage;
import com.ems.employee_management_system.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    @Query("""
            SELECT m FROM ChatMessage m
            WHERE (m.sender = :user1 AND m.receiver = :user2)
               OR (m.sender = :user2 AND m.receiver = :user1)
            ORDER BY m.sentAt ASC
            """)
    List<ChatMessage> findConversation(User user1, User user2);

    List<ChatMessage> findByReceiverAndReadByReceiverFalseOrderBySentAtDesc(User receiver);

    long countByReceiverAndReadByReceiverFalse(User receiver);
}