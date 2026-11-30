package com.campuscarry.chat.repository;

import com.campuscarry.chat.entity.ChatConversation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, UUID> {

    @EntityGraph(attributePaths = {"requester", "helper", "request"})
    Optional<ChatConversation> findByRequestId(UUID requestId);
}
