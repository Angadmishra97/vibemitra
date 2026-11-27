package com.vibemitra.api.dto;

import java.util.UUID;

public record CandidateCardDto(
        UUID userId,
        String displayName,
        String bio,
        int age,
        String locality,
        String cityName,
        short categoryId) {}