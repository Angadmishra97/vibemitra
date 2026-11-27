package com.vibemitra.api.controller;

import com.vibemitra.api.dto.AuthResponseDto;
import com.vibemitra.api.dto.CandidateCardDto;
import com.vibemitra.api.dto.OtpRequestDto;
import com.vibemitra.api.dto.OtpVerifyDto;
import com.vibemitra.api.dto.ProfileResponseDto;
import com.vibemitra.api.dto.ProfileUpsertDto;
import com.vibemitra.api.dto.SwipeRequestDto;
import com.vibemitra.api.dto.SwipeResultDto;
import com.vibemitra.api.service.AuthService;
import com.vibemitra.api.service.DiscoveryService;
import com.vibemitra.api.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class AuthController {

    private final AuthService authService;
    private final ProfileService profileService;
    private final DiscoveryService discoveryService;

    public AuthController(
            AuthService authService,
            ProfileService profileService,
            DiscoveryService discoveryService) {
        this.authService = authService;
        this.profileService = profileService;
        this.discoveryService = discoveryService;
    }

    private UUID currentUserId(Authentication auth) {
        return (UUID) auth.getPrincipal();
    }

    @PostMapping("/auth/otp/request")
    public ResponseEntity<?> requestOtp(@Valid @RequestBody OtpRequestDto req) {
        return ResponseEntity.ok(Map.of("status", "otp_dispatched", "phone", req.phoneE164()));
    }

    @PostMapping("/auth/otp/verify")
    public ResponseEntity<AuthResponseDto> verifyOtp(@Valid @RequestBody OtpVerifyDto req) {
        return ResponseEntity.ok(authService.verifyOtpAndLogin(req));
    }

    @PutMapping("/profile")
    public ResponseEntity<ProfileResponseDto> upsertProfile(
            Authentication auth,
            @Valid @RequestBody ProfileUpsertDto req) {
        return ResponseEntity.ok(profileService.upsertProfile(currentUserId(auth), req));
    }

    @GetMapping("/profile/me")
    public ResponseEntity<ProfileResponseDto> getMyProfile(Authentication auth) {
        return ResponseEntity.ok(profileService.getProfile(currentUserId(auth)));
    }

    @GetMapping("/discovery/candidates")
    public ResponseEntity<List<CandidateCardDto>> candidates(
            Authentication auth,
            @RequestParam(defaultValue = "1") short categoryId) {
        return ResponseEntity.ok(discoveryService.getCandidates(currentUserId(auth), categoryId));
    }

    @PostMapping("/discovery/swipe")
    public ResponseEntity<SwipeResultDto> swipe(
            Authentication auth,
            @Valid @RequestBody SwipeRequestDto req) {
        return ResponseEntity.ok(discoveryService.recordSwipe(currentUserId(auth), req));
    }
}