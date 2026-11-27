package com.vibemitra.api.controller;

import com.vibemitra.api.dto.MatchSummaryDto;
import com.vibemitra.api.service.MatchService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/matches")
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping
    public ResponseEntity<?> getMyMatches(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Unauthorized");
        }

        UUID userId;
        Object principal = authentication.getPrincipal();
        if (principal instanceof UUID uuid) {
            userId = uuid;
        } else {
            userId = UUID.fromString(principal.toString());
        }

        List<MatchSummaryDto> matches = matchService.getMatchesForUser(userId);
        return ResponseEntity.ok(matches);
    }
}