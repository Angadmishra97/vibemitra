package com.vibemitra.api.repository;

import com.vibemitra.api.dto.MatchSummaryDto;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class MatchRepository {

    private final JdbcClient jdbc;

    public MatchRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<MatchSummaryDto> findActiveMatchesByUserId(UUID currentUserId) {
        return jdbc.sql("""
                SELECT m.id::text AS match_id_str,
                       c.id::text AS conv_id_str,
                       other_u.id::text AS other_user_id_str,
                       p.display_name,
                       p.bio,
                       p.locality,
                       m.category_id,
                       dc.code AS category_code,
                       dc.label AS category_label,
                       m.status,
                       m.matched_at
                FROM matches m
                JOIN users other_u
                  ON other_u.id = CASE
                       WHEN m.user_a_id = :currentUserId THEN m.user_b_id
                       ELSE m.user_a_id
                     END
                LEFT JOIN profiles p ON p.user_id = other_u.id
                LEFT JOIN conversations c ON c.match_id = m.id
                LEFT JOIN discovery_categories dc ON dc.id = m.category_id
                WHERE (m.user_a_id = :currentUserId OR m.user_b_id = :currentUserId)
                  AND m.status = 'active'
                  AND other_u.deleted_at IS NULL
                  AND NOT EXISTS (
                      SELECT 1 FROM blocks b
                      WHERE (b.blocker_user_id = :currentUserId AND b.blocked_user_id = other_u.id)
                         OR (b.blocker_user_id = other_u.id AND b.blocked_user_id = :currentUserId)
                  )
                ORDER BY m.matched_at DESC
                """)
                .param("currentUserId", currentUserId)
                .query((rs, rowNum) -> {
                    String convStr = rs.getString("conv_id_str");
                    UUID conversationId = (convStr != null && !convStr.isBlank())
                            ? UUID.fromString(convStr)
                            : null;
                    Timestamp ts = rs.getTimestamp("matched_at");
                    Instant matchedAt = ts != null ? ts.toInstant() : null;

                    return new MatchSummaryDto(
                            UUID.fromString(rs.getString("match_id_str")),
                            conversationId,
                            UUID.fromString(rs.getString("other_user_id_str")),
                            rs.getString("display_name"),
                            rs.getString("bio"),
                            rs.getString("locality"),
                            rs.getShort("category_id"),
                            rs.getString("category_code"),
                            rs.getString("category_label"),
                            rs.getString("status"),
                            matchedAt
                    );
                })
                .list();
    }
}