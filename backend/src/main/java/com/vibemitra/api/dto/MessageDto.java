package com.vibemitra.api.dto;

import java.time.Instant;
import java.util.UUID;

public record MessageDto(
        UUID id,
        UUID conversationId,
        UUID senderUserId,
        String body,
        Instant sentAt
) {
}