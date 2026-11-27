package com.vibemitra.api.dto;

import java.util.UUID;

public record SwipeResultDto(
        boolean matched,
        UUID matchId,
        String status) {}