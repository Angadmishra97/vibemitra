package com.vibemitra.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record OtpVerifyDto(
        @NotBlank String phoneE164,
        @NotBlank String otpCode,
        @NotNull LocalDate dateOfBirth) {}