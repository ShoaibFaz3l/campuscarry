package com.campuscarry.chat.repository;

import com.campuscarry.chat.entity.ChatMessage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {

    @EntityGraph(attributePaths = {"sender"})
    List<ChatMessage> findAllByConversationIdOrderByCreatedAtAsc(UUID conversationId);
}
