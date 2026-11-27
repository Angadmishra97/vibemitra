package com.vibemitra.api.dto;

import java.util.UUID;

public record BlockUserRequest(
        UUID targetUserId
) {
}