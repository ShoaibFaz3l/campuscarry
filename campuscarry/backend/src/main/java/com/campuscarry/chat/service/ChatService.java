package com.campuscarry.chat.service;

import com.campuscarry.chat.dto.ChatMessageResponse;
import com.campuscarry.chat.dto.SendMessageRequest;
import com.campuscarry.chat.entity.ChatConversation;
import com.campuscarry.chat.entity.ChatMessage;
import com.campuscarry.chat.entity.MessageType;
import com.campuscarry.chat.repository.ChatConversationRepository;
import com.campuscarry.chat.repository.ChatMessageRepository;
import com.campuscarry.common.exception.BadRequestException;
import com.campuscarry.common.exception.ForbiddenException;
import com.campuscarry.common.exception.ResourceNotFoundException;
import com.campuscarry.request.entity.Request;
import com.campuscarry.task.entity.TaskAssignment;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.UUID;

/**
 * REST-polling chat, scoped to exactly the two participants of a task
 * (requester and helper). The frontend polls
 * {@code GET /tasks/{id}/chat/messages} on an interval rather than holding a
 * websocket open — simple, and sufficient for a two-party conversation with
 * infrequent messages.
 */
@Service
public class ChatService {

    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final UserRepository userRepository;

    public ChatService(ChatConversationRepository conversationRepository,
                        ChatMessageRepository messageRepository,
                        UserRepository userRepository) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
    }

    /** Called by TaskLifecycleService right after a TaskAssignment is created. */
    @Transactional
    public void createConversation(Request request, TaskAssignment assignment) {
        ChatConversation conversation = ChatConversation.builder()
                .request(request)
                .taskAssignment(assignment)
                .requester(request.getRequester())
                .helper(assignment.getHelper())
                .build();
        conversationRepository.save(conversation);

        postSystemMessage(request.getId(), assignment.getHelper().getId(),
                "Helper accepted the request — say hello!");
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getMessages(UUID requestId, UUID viewerId) {
        ChatConversation conversation = getConversationOrThrow(requestId);
        if (!conversation.isParticipant(viewerId)) {
            throw new ForbiddenException("You are not a participant in this conversation.");
        }
        return messageRepository.findAllByConversationIdOrderByCreatedAtAsc(conversation.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ChatMessageResponse postMessage(UUID requestId, UUID senderId, SendMessageRequest request) {
        ChatConversation conversation = getConversationOrThrow(requestId);
        if (!conversation.isParticipant(senderId)) {
            throw new ForbiddenException("You are not a participant in this conversation.");
        }
        if (!StringUtils.hasText(request.content()) && !StringUtils.hasText(request.attachmentUrl())) {
            throw new BadRequestException("A message needs text content, an attachment, or both.");
        }

        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", senderId));

        ChatMessage message = ChatMessage.builder()
                .conversation(conversation)
                .sender(sender)
                .messageType(StringUtils.hasText(request.attachmentUrl()) ? MessageType.IMAGE : MessageType.TEXT)
                .content(StringUtils.hasText(request.content()) ? request.content().trim() : null)
                .attachmentUrl(request.attachmentUrl())
                .build();

        return toResponse(messageRepository.save(message));
    }

    /**
     * Auto-generated status bubbles ("Receipt uploaded", "Ready for
     * handover", "Payout released") — attributed to whichever user
     * triggered the underlying action, since {@code sender_id} is required.
     */
    @Transactional
    public void postSystemMessage(UUID requestId, UUID authorId, String content) {
        ChatConversation conversation = conversationRepository.findByRequestId(requestId).orElse(null);
        if (conversation == null) {
            return; // No conversation yet (e.g. request not yet accepted) — nothing to post to.
        }
        User author = userRepository.findById(authorId).orElse(null);
        if (author == null) {
            return;
        }

        messageRepository.save(ChatMessage.builder()
                .conversation(conversation)
                .sender(author)
                .messageType(MessageType.SYSTEM)
                .content(content)
                .build());
    }

    private ChatConversation getConversationOrThrow(UUID requestId) {
        return conversationRepository.findByRequestId(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No conversation exists for request " + requestId + " yet — it needs to be accepted first."));
    }

    private ChatMessageResponse toResponse(ChatMessage message) {
        return new ChatMessageResponse(
                message.getId(),
                message.getSender().getId(),
                message.getSender().getFullName(),
                message.getMessageType(),
                message.getContent(),
                message.getAttachmentUrl(),
                message.getCreatedAt()
        );
    }
}
