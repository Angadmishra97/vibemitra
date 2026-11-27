package com.vibemitra.api.dto;

import jakarta.validation.constraints.NotBlank;

public record OtpRequestDto(@NotBlank String phoneE164) {}