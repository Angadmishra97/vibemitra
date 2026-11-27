package com.vibemitra.api.service;

import com.vibemitra.api.dto.MatchSummaryDto;
import com.vibemitra.api.repository.MatchRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class MatchService {

    private final MatchRepository matchRepository;

    public MatchService(MatchRepository matchRepository) {
        this.matchRepository = matchRepository;
    }

    public List<MatchSummaryDto> getMatchesForUser(UUID userId) {
        return matchRepository.findActiveMatchesByUserId(userId);
    }
}