package com.vibemitra.api.repository;

import com.vibemitra.api.dto.MessageDto;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MessageRepository {

    private final JdbcClient jdbc;

    public MessageRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Boolean> isUserMemberOfConversation(UUID conversationId, UUID userId) {
        return jdbc.sql("""
                SELECT CASE
                         WHEN m.user_a_id = :userId OR m.user_b_id = :userId THEN true
                         ELSE false
                       END AS is_member
                FROM conversations c
                JOIN matches m ON m.id = c.match_id
                WHERE c.id = :conversationId
                  AND m.status = 'active'
                """)
                .param("conversationId", conversationId)
                .param("userId", userId)
                .query(Boolean.class)
                .optional();
    }

    public List<MessageDto> findMessagesByConversationId(UUID conversationId) {
        return jdbc.sql("""
                SELECT id::text AS id_str,
                       conversation_id::text AS conv_id_str,
                       sender_user_id::text AS sender_id_str,
                       body_ciphertext,
                       sent_at
                FROM messages
                WHERE conversation_id = :conversationId
                  AND deleted_at IS NULL
                ORDER BY sent_at ASC
                """)
                .param("conversationId", conversationId)
                .query((rs, rowNum) -> {
                    byte[] rawBytes = rs.getBytes("body_ciphertext");
                    String decodedBody = rawBytes != null
                            ? new String(rawBytes, StandardCharsets.UTF_8)
                            : "";
                    Timestamp ts = rs.getTimestamp("sent_at");
                    Instant sentAt = ts != null ? ts.toInstant() : Instant.now();

                    return new MessageDto(
                            UUID.fromString(rs.getString("id_str")),
                            UUID.fromString(rs.getString("conv_id_str")),
                            UUID.fromString(rs.getString("sender_id_str")),
                            decodedBody,
                            sentAt
                    );
                })
                .list();
    }

    public MessageDto insertMessage(UUID conversationId, UUID senderUserId, String body) {
        UUID messageId = UUID.randomUUID();
        Instant now = Instant.now();
        byte[] cipherBytes = body.getBytes(StandardCharsets.UTF_8);

        jdbc.sql("""
                INSERT INTO messages (id, conversation_id, sender_user_id, body_ciphertext, sent_at)
                VALUES (:id, :conversationId, :senderUserId, :bodyCiphertext, :sentAt)
                """)
                .param("id", messageId)
                .param("conversationId", conversationId)
                .param("senderUserId", senderUserId)
                .param("bodyCiphertext", cipherBytes)
                .param("sentAt", Timestamp.from(now))
                .update();

        return new MessageDto(messageId, conversationId, senderUserId, body, now);
    }
}