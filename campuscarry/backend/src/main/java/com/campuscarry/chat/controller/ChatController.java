package com.campuscarry.chat.controller;

import com.campuscarry.auth.security.CustomUserDetails;
import com.campuscarry.chat.dto.ChatMessageResponse;
import com.campuscarry.chat.dto.SendMessageRequest;
import com.campuscarry.chat.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/tasks/{requestId}/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/messages")
    public ResponseEntity<List<ChatMessageResponse>> getMessages(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID requestId) {
        return ResponseEntity.ok(chatService.getMessages(requestId, principal.getId()));
    }

    @PostMapping("/messages")
    public ResponseEntity<ChatMessageResponse> postMessage(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable UUID requestId,
            @Valid @RequestBody SendMessageRequest request) {
        ChatMessageResponse response = chatService.postMessage(requestId, principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
