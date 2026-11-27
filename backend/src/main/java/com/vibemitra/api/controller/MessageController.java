package com.vibemitra.api.controller;

import com.vibemitra.api.dto.MessageDto;
import com.vibemitra.api.dto.SendMessageRequest;
import com.vibemitra.api.service.MessageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/conversations/{conversationId}/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    private UUID extractUserId(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        return (principal instanceof UUID uuid) ? uuid : UUID.fromString(principal.toString());
    }

    @GetMapping
    public ResponseEntity<?> getMessages(
            @PathVariable("conversationId") UUID conversationId,
            Authentication authentication) {
        UUID userId = extractUserId(authentication);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Unauthorized");
        }
        List<MessageDto> messages = messageService.getMessages(conversationId, userId);
        return ResponseEntity.ok(messages);
    }

    @PostMapping
    public ResponseEntity<?> sendMessage(
            @PathVariable("conversationId") UUID conversationId,
            @RequestBody SendMessageRequest request,
            Authentication authentication) {
        UUID userId = extractUserId(authentication);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Unauthorized");
        }
        MessageDto created = messageService.sendMessage(
                conversationId,
                userId,
                request != null ? request.body() : null
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}