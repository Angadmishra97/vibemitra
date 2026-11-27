package com.vibemitra.api.service;

import com.vibemitra.api.dto.ProfileResponseDto;
import com.vibemitra.api.dto.ProfileUpsertDto;
import com.vibemitra.api.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.Period;
import java.util.UUID;

@Service
public class ProfileService {

    private final UserRepository userRepository;

    public ProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public ProfileResponseDto upsertProfile(UUID userId, ProfileUpsertDto req) {
        int age = Period.between(req.dateOfBirth(), LocalDate.now()).getYears();
        if (age < 18) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User must be 18 or older");
        }

        String lang = (req.preferredLanguage() == null || req.preferredLanguage().isBlank())
                ? "en-IN"
                : req.preferredLanguage();

        userRepository.upsertProfile(
                userId,
                req.displayName(),
                req.bio(),
                req.gender(),
                req.dateOfBirth(),
                req.cityId(),
                req.locality(),
                lang,
                req.isDiscoverable());

        return getProfile(userId);
    }

    public ProfileResponseDto getProfile(UUID userId) {
        return userRepository.findProfileByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
    }
}