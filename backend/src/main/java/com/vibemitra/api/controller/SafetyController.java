package com.vibemitra.api.controller;

import com.vibemitra.api.dto.BlockUserRequest;
import com.vibemitra.api.dto.ReportUserRequest;
import com.vibemitra.api.service.SafetyService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class SafetyController {

    private final SafetyService safetyService;

    public SafetyController(SafetyService safetyService) {
        this.safetyService = safetyService;
    }

    private UUID extractUserId(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        return (principal instanceof UUID uuid) ? uuid : UUID.fromString(principal.toString());
    }

    @PostMapping("/blocks")
    public ResponseEntity<?> blockUser(
            @RequestBody BlockUserRequest request,
            Authentication authentication) {
        UUID userId = extractUserId(authentication);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Unauthorized");
        }
        UUID targetId = request != null ? request.targetUserId() : null;
        return ResponseEntity.ok(safetyService.blockUser(userId, targetId));
    }

    @PostMapping("/reports")
    public ResponseEntity<?> reportUser(
            @RequestBody ReportUserRequest request,
            Authentication authentication) {
        UUID userId = extractUserId(authentication);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Unauthorized");
        }
        if (request == null) {
            return ResponseEntity.badRequest().body("Request body is required");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(safetyService.reportUser(userId, request.targetUserId(), request.reason(), request.details()));
    }
}