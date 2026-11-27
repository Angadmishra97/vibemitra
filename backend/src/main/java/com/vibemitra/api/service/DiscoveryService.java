package com.vibemitra.api.service;

import com.vibemitra.api.dto.CandidateCardDto;
import com.vibemitra.api.dto.SwipeRequestDto;
import com.vibemitra.api.dto.SwipeResultDto;
import com.vibemitra.api.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class DiscoveryService {

    private final UserRepository userRepository;

    public DiscoveryService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<CandidateCardDto> getCandidates(UUID currentUserId, short categoryId) {
        return userRepository.findCandidateCards(currentUserId, categoryId);
    }

    public SwipeResultDto recordSwipe(UUID currentUserId, SwipeRequestDto req) {
        if (currentUserId.equals(req.targetUserId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot swipe on yourself");
        }

        String normalizedAction = req.action().trim().toLowerCase();
        if (!List.of("like", "pass", "super_like").contains(normalizedAction)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid swipe action");
        }

        userRepository.saveSwipe(currentUserId, req.targetUserId(), req.categoryId(), normalizedAction);

        boolean isLike = "like".equals(normalizedAction) || "super_like".equals(normalizedAction);
        if (isLike && userRepository.hasMutualLike(currentUserId, req.targetUserId(), req.categoryId())) {
            UUID matchId = userRepository.createOrGetMatch(currentUserId, req.targetUserId(), req.categoryId());
            return new SwipeResultDto(true, matchId, "matched");
        }

        return new SwipeResultDto(false, null, normalizedAction);
    }
}