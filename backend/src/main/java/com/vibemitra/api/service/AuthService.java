package com.vibemitra.api.service;

import com.vibemitra.api.config.JwtService;
import com.vibemitra.api.dto.AuthResponseDto;
import com.vibemitra.api.dto.OtpVerifyDto;
import com.vibemitra.api.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.Period;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, JwtService jwtService) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    public AuthResponseDto verifyOtpAndLogin(OtpVerifyDto req) {
        if (!"123456".equals(req.otpCode())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid OTP code");
        }

        int age = Period.between(req.dateOfBirth(), LocalDate.now()).getYears();
        boolean isAdult = age >= 18;
        if (!isAdult) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User must be 18 or older");
        }

        UUID userId = userRepository.findUserIdByPhone(req.phoneE164())
                .orElseGet(() -> userRepository.createUser(req.phoneE164(), req.dateOfBirth(), isAdult));

        boolean profileCompleted = userRepository.hasCompletedProfile(userId);
        String token = jwtService.generateToken(userId);

        return new AuthResponseDto(userId, token, isAdult, profileCompleted);
    }
}