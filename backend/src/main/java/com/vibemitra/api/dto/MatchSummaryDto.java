package com.vibemitra.api.dto;

import java.time.Instant;
import java.util.UUID;

public record MatchSummaryDto(
        UUID matchId,
        UUID conversationId,
        UUID matchedUserId,
        String displayName,
        String bio,
        String locality,
        short categoryId,
        String categoryCode,
        String categoryLabel,
        String status,
        Instant matchedAt
) {
}