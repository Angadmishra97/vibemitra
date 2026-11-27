package com.vibemitra.api.dto;

import java.util.UUID;

public record ProfileResponseDto(
        UUID userId,
        String displayName,
        String bio,
        String gender,
        int age,
        short cityId,
        String locality,
        String preferredLanguage,
        boolean isDiscoverable) {}