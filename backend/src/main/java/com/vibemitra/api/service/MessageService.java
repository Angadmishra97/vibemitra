package com.vibemitra.api.service;

import com.vibemitra.api.dto.MessageDto;
import com.vibemitra.api.repository.MessageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class MessageService {

    private final MessageRepository messageRepository;

    public MessageService(MessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    private void verifyMembership(UUID conversationId, UUID userId) {
        Optional<Boolean> memberCheck = messageRepository.isUserMemberOfConversation(conversationId, userId);
        if (memberCheck.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found");
        }
        if (!Boolean.TRUE.equals(memberCheck.get())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a member of this conversation");
        }
    }

    public List<MessageDto> getMessages(UUID conversationId, UUID userId) {
        verifyMembership(conversationId, userId);
        return messageRepository.findMessagesByConversationId(conversationId);
    }

    public MessageDto sendMessage(UUID conversationId, UUID senderUserId, String body) {
        if (body == null || body.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message body cannot be empty");
        }
        verifyMembership(conversationId, senderUserId);
        return messageRepository.insertMessage(conversationId, senderUserId, body.trim());
    }
}