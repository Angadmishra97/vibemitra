package com.vibemitra.api.dto;

import java.util.UUID;

public record AuthResponseDto(
        UUID userId,
        String token,
        boolean isAdult,
        boolean profileCompleted) {}