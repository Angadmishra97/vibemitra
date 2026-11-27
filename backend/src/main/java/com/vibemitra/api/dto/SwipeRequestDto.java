package com.vibemitra.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record SwipeRequestDto(
        @NotNull UUID targetUserId,
        short categoryId,
        @NotBlank String action) {}