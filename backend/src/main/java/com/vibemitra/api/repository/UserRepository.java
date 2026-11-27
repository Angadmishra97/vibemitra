package com.vibemitra.api.repository;

import com.vibemitra.api.dto.CandidateCardDto;
import com.vibemitra.api.dto.ProfileResponseDto;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.Period;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class UserRepository {

    private final JdbcClient jdbc;

    public UserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.trim().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to hash value", e);
        }
    }

    private byte[] encodeDob(LocalDate dob) {
        return dob.toString().getBytes(StandardCharsets.UTF_8);
    }

    private int decodeAgeFromDobBytes(byte[] dobBytes) {
        if (dobBytes == null || dobBytes.length == 0) {
            return 0;
        }
        try {
            String raw = new String(dobBytes, StandardCharsets.UTF_8).trim();
            LocalDate dob = LocalDate.parse(raw);
            return Period.between(dob, LocalDate.now()).getYears();
        } catch (Exception ignored) {
            return 0;
        }
    }

    public Optional<UUID> findUserIdByPhone(String phoneE164) {
        String lookupHash = sha256Hex(phoneE164);
        return jdbc.sql("""
                SELECT id FROM users
                WHERE phone_lookup_hash = :hash
                  AND deleted_at IS NULL
                """)
                .param("hash", lookupHash)
                .query(UUID.class)
                .optional();
    }

    public UUID createUser(String phoneE164, LocalDate dateOfBirth, boolean isAdult) {
        UUID id = UUID.randomUUID();
        String lookupHash = sha256Hex(phoneE164);
        byte[] phoneBytes = phoneE164.trim().getBytes(StandardCharsets.UTF_8);

        jdbc.sql("""
                INSERT INTO users (id, phone_lookup_hash, phone_e164, account_status)
                VALUES (:id, :lookupHash, :phoneBytes, 'active')
                """)
                .param("id", id)
                .param("lookupHash", lookupHash)
                .param("phoneBytes", phoneBytes)
                .update();

        jdbc.sql("""
                INSERT INTO age_verifications (user_id, date_of_birth, method, is_adult)
                VALUES (:userId, :dobBytes, 'self_declared', :isAdult)
                ON CONFLICT (user_id) DO UPDATE SET
                    date_of_birth = EXCLUDED.date_of_birth,
                    is_adult = EXCLUDED.is_adult,
                    verified_at = NOW()
                """)
                .param("userId", id)
                .param("dobBytes", encodeDob(dateOfBirth))
                .param("isAdult", isAdult)
                .update();

        return id;
    }

    public boolean hasCompletedProfile(UUID userId) {
        Integer count = jdbc.sql("""
                SELECT COUNT(*) FROM profiles WHERE user_id = :userId
                """)
                .param("userId", userId)
                .query(Integer.class)
                .single();
        return count != null && count > 0;
    }

    public void upsertProfile(
            UUID userId,
            String displayName,
            String bio,
            String gender,
            LocalDate dateOfBirth,
            short cityId,
            String locality,
            String preferredLanguage,
            boolean isDiscoverable) {

        boolean isAdult = Period.between(dateOfBirth, LocalDate.now()).getYears() >= 18;

        jdbc.sql("""
                INSERT INTO age_verifications (user_id, date_of_birth, method, is_adult)
                VALUES (:userId, :dobBytes, 'self_declared', :isAdult)
                ON CONFLICT (user_id) DO UPDATE SET
                    date_of_birth = EXCLUDED.date_of_birth,
                    is_adult = EXCLUDED.is_adult,
                    verified_at = NOW()
                """)
                .param("userId", userId)
                .param("dobBytes", encodeDob(dateOfBirth))
                .param("isAdult", isAdult)
                .update();

        String normalizedLang = (preferredLanguage == null || preferredLanguage.isBlank())
                ? "en-IN"
                : preferredLanguage.trim();

        jdbc.sql("""
                INSERT INTO profiles (
                    user_id, display_name, bio, gender, city_id, locality, preferred_language, is_discoverable
                ) VALUES (
                    :userId, :displayName, :bio, :gender, :cityId, :locality, :lang, :discoverable
                )
                ON CONFLICT (user_id) DO UPDATE SET
                    display_name = EXCLUDED.display_name,
                    bio = EXCLUDED.bio,
                    gender = EXCLUDED.gender,
                    city_id = EXCLUDED.city_id,
                    locality = EXCLUDED.locality,
                    preferred_language = EXCLUDED.preferred_language,
                    is_discoverable = EXCLUDED.is_discoverable,
                    updated_at = NOW()
                """)
                .param("userId", userId)
                .param("displayName", displayName)
                .param("bio", bio)
                .param("gender", gender)
                .param("cityId", cityId)
                .param("locality", locality)
                .param("lang", normalizedLang)
                .param("discoverable", isDiscoverable)
                .update();
    }

    public Optional<ProfileResponseDto> findProfileByUserId(UUID userId) {
        return jdbc.sql("""
                SELECT p.user_id, p.display_name, p.bio, p.gender,
                       av.date_of_birth, p.city_id, p.locality,
                       p.preferred_language, p.is_discoverable
                FROM profiles p
                JOIN users u ON u.id = p.user_id
                LEFT JOIN age_verifications av ON av.user_id = p.user_id
                WHERE p.user_id = :userId
                """)
                .param("userId", userId)
                .query((rs, rowNum) -> {
                    int age = decodeAgeFromDobBytes(rs.getBytes("date_of_birth"));
                    return new ProfileResponseDto(
                            rs.getObject("user_id", UUID.class),
                            rs.getString("display_name"),
                            rs.getString("bio"),
                            rs.getString("gender"),
                            age,
                            rs.getShort("city_id"),
                            rs.getString("locality"),
                            rs.getString("preferred_language"),
                            rs.getBoolean("is_discoverable")
                    );
                })
                .optional();
    }

    public List<CandidateCardDto> findCandidateCards(UUID currentUserId, short categoryId) {
        return jdbc.sql("""
                SELECT u.id::text AS id_str, p.display_name, p.bio, av.date_of_birth,
                       p.locality, c.name AS city_name
                FROM users u
                JOIN profiles p ON p.user_id = u.id
                LEFT JOIN age_verifications av ON av.user_id = u.id
                LEFT JOIN cities c ON c.id = p.city_id
                WHERE u.id <> :currentUserId
                  AND u.account_status = 'active'
                  AND u.deleted_at IS NULL
                  AND COALESCE(av.is_adult, false) = true
                  AND p.is_discoverable = true
                  AND NOT EXISTS (
                      SELECT 1 FROM swipe_actions s
                      WHERE s.actor_user_id = :currentUserId
                        AND s.target_user_id = u.id
                        AND s.category_id = :categoryId
                  )
                  AND NOT EXISTS (
                      SELECT 1 FROM blocks b
                      WHERE (b.blocker_user_id = :currentUserId AND b.blocked_user_id = u.id)
                         OR (b.blocker_user_id = u.id AND b.blocked_user_id = :currentUserId)
                  )
                LIMIT 20
                """)
                .param("currentUserId", currentUserId)
                .param("categoryId", categoryId)
                .query((rs, rowNum) -> {
                    int age = decodeAgeFromDobBytes(rs.getBytes("date_of_birth"));
                    return new CandidateCardDto(
                            UUID.fromString(rs.getString("id_str")),
                            rs.getString("display_name"),
                            rs.getString("bio"),
                            age,
                            rs.getString("locality"),
                            rs.getString("city_name"),
                            categoryId
                    );
                })
                .list();
    }

    public void saveSwipe(UUID swiperId, UUID targetUserId, short categoryId, String action) {
        jdbc.sql("""
                INSERT INTO swipe_actions (actor_user_id, target_user_id, category_id, action)
                VALUES (:actorId, :targetId, :categoryId, :action)
                ON CONFLICT (actor_user_id, target_user_id, category_id)
                DO UPDATE SET action = EXCLUDED.action
                """)
                .param("actorId", swiperId)
                .param("targetId", targetUserId)
                .param("categoryId", categoryId)
                .param("action", action)
                .update();
    }

    public boolean hasMutualLike(UUID currentUserId, UUID targetUserId, short categoryId) {
        Integer count = jdbc.sql("""
                SELECT COUNT(*) FROM swipe_actions sa
                WHERE sa.actor_user_id = :targetId
                  AND sa.target_user_id = :currentUserId
                  AND sa.category_id = :categoryId
                  AND sa.action IN ('like', 'super_like')
                  AND NOT EXISTS (
                      SELECT 1 FROM blocks b
                      WHERE (b.blocker_user_id = :currentUserId AND b.blocked_user_id = :targetId)
                         OR (b.blocker_user_id = :targetId AND b.blocked_user_id = :currentUserId)
                  )
                """)
                .param("targetId", targetUserId)
                .param("currentUserId", currentUserId)
                .param("categoryId", categoryId)
                .query(Integer.class)
                .single();
        return count != null && count > 0;
    }

    public UUID createOrGetMatch(UUID userA, UUID userB, short categoryId) {
        UUID first = userA.compareTo(userB) < 0 ? userA : userB;
        UUID second = userA.compareTo(userB) < 0 ? userB : userA;

        Optional<UUID> existing = jdbc.sql("""
                SELECT id FROM matches
                WHERE user_a_id = :first AND user_b_id = :second AND category_id = :categoryId
                """)
                .param("first", first)
                .param("second", second)
                .param("categoryId", categoryId)
                .query(UUID.class)
                .optional();

        UUID matchId;
        if (existing.isPresent()) {
            matchId = existing.get();
        } else {
            matchId = UUID.randomUUID();
            jdbc.sql("""
                    INSERT INTO matches (id, user_a_id, user_b_id, category_id, status)
                    VALUES (:id, :first, :second, :categoryId, 'active')
                    """)
                    .param("id", matchId)
                    .param("first", first)
                    .param("second", second)
                    .param("categoryId", categoryId)
                    .update();
        }

        ensureConversationForMatch(matchId);
        return matchId;
    }

    public UUID ensureConversationForMatch(UUID matchId) {
        UUID newConvId = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO conversations (id, match_id)
                VALUES (:id, :matchId)
                ON CONFLICT (match_id) DO NOTHING
                """)
                .param("id", newConvId)
                .param("matchId", matchId)
                .update();

        return jdbc.sql("""
                SELECT id FROM conversations WHERE match_id = :matchId
                """)
                .param("matchId", matchId)
                .query(UUID.class)
                .single();
    }
}