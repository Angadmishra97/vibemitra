package com.vibemitra.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record ProfileUpsertDto(
        @NotBlank String displayName,
        String bio,
        @NotBlank String gender,
        @NotNull LocalDate dateOfBirth,
        short cityId,
        String locality,
        String preferredLanguage,
        boolean isDiscoverable) {}