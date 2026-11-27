package com.vibemitra.api.service;

import com.vibemitra.api.repository.SafetyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;

@Service
public class SafetyService {

    private final SafetyRepository safetyRepository;

    public SafetyService(SafetyRepository safetyRepository) {
        this.safetyRepository = safetyRepository;
    }

    private void validateTargetUser(UUID actorUserId, UUID targetUserId) {
        if (targetUserId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "targetUserId is required");
        }
        if (actorUserId.equals(targetUserId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot target your own account");
        }
        if (!safetyRepository.userExists(targetUserId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Target user not found");
        }
    }

    public Map<String, Object> blockUser(UUID actorUserId, UUID targetUserId) {
        validateTargetUser(actorUserId, targetUserId);
        safetyRepository.blockUser(actorUserId, targetUserId);
        return Map.of(
                "blockedUserId", targetUserId,
                "status", "blocked"
        );
    }

    public Map<String, Object> reportUser(UUID actorUserId, UUID targetUserId, String reason, String details) {
        validateTargetUser(actorUserId, targetUserId);
        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reason is required");
        }
        String normalizedDetails = (details == null || details.isBlank()) ? null : details.trim();
        UUID reportId = safetyRepository.createReport(actorUserId, targetUserId, reason.trim(), normalizedDetails);
        return Map.of(
                "reportId", reportId,
                "reportedUserId", targetUserId,
                "status", "open"
        );
    }
}