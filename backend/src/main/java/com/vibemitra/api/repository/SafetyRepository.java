package com.vibemitra.api.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class SafetyRepository {

    private final JdbcClient jdbc;

    public SafetyRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean userExists(UUID userId) {
        Integer count = jdbc.sql("""
                SELECT COUNT(*) FROM users
                WHERE id = :userId
                  AND deleted_at IS NULL
                """)
                .param("userId", userId)
                .query(Integer.class)
                .single();
        return count != null && count > 0;
    }

    public void blockUser(UUID blockerUserId, UUID blockedUserId) {
        jdbc.sql("""
                INSERT INTO blocks (blocker_user_id, blocked_user_id)
                VALUES (:blockerId, :blockedId)
                ON CONFLICT (blocker_user_id, blocked_user_id) DO NOTHING
                """)
                .param("blockerId", blockerUserId)
                .param("blockedId", blockedUserId)
                .update();

        UUID first = blockerUserId.compareTo(blockedUserId) < 0 ? blockerUserId : blockedUserId;
        UUID second = blockerUserId.compareTo(blockedUserId) < 0 ? blockedUserId : blockerUserId;

        jdbc.sql("""
                UPDATE matches
                SET status = 'blocked'
                WHERE user_a_id = :first
                  AND user_b_id = :second
                  AND status = 'active'
                """)
                .param("first", first)
                .param("second", second)
                .update();
    }

    public UUID createReport(UUID reporterUserId, UUID reportedUserId, String reason, String details) {
        UUID reportId = UUID.randomUUID();
        jdbc.sql("""
                INSERT INTO reports (id, reporter_user_id, reported_user_id, reason, details, status)
                VALUES (:id, :reporterId, :reportedId, :reason, :details, 'open')
                """)
                .param("id", reportId)
                .param("reporterId", reporterUserId)
                .param("reportedId", reportedUserId)
                .param("reason", reason)
                .param("details", details)
                .update();
        return reportId;
    }
}