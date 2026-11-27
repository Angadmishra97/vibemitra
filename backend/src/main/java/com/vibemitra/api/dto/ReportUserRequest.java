package com.vibemitra.api.dto;

import java.util.UUID;

public record ReportUserRequest(
        UUID targetUserId,
        String reason,
        String details
) {
}