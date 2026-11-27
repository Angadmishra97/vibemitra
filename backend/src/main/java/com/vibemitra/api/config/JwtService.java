package com.vibemitra.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
public class JwtService {

    private static final String HMAC_ALGO = "HmacSHA256";
    private final byte[] secretKey;
    private final long ttlSeconds;

    public JwtService(
            @Value("${app.jwt.secret:vibemitra-local-dev-secret-key-change-in-prod-2026}") String secret,
            @Value("${app.jwt.ttl-seconds:86400}") long ttlSeconds) {
        this.secretKey = secret.getBytes(StandardCharsets.UTF_8);
        this.ttlSeconds = ttlSeconds;
    }

    public String generateToken(UUID userId) {
        long exp = Instant.now().getEpochSecond() + ttlSeconds;
        String headerJson = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
        String payloadJson = "{\"sub\":\"" + userId + "\",\"exp\":" + exp + "}";

        String header = b64Url(headerJson.getBytes(StandardCharsets.UTF_8));
        String payload = b64Url(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = header + "." + payload;
        String signature = b64Url(sign(signingInput.getBytes(StandardCharsets.UTF_8)));

        return signingInput + "." + signature;
    }

    public UUID extractUserId(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Missing token");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Malformed token");
        }

        String signingInput = parts[0] + "." + parts[1];
        byte[] expectedSig = sign(signingInput.getBytes(StandardCharsets.UTF_8));
        byte[] actualSig = Base64.getUrlDecoder().decode(parts[2]);

        if (!MessageDigest.isEqual(expectedSig, actualSig)) {
            throw new IllegalArgumentException("Invalid token signature");
        }

        String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        long now = Instant.now().getEpochSecond();
        long exp = extractLongField(payloadJson, "exp");
        if (exp > 0 && now > exp) {
            throw new IllegalArgumentException("Token expired");
        }

        String sub = extractStringField(payloadJson, "sub");
        return UUID.fromString(sub);
    }

    private byte[] sign(byte[] data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGO);
            mac.init(new SecretKeySpec(secretKey, HMAC_ALGO));
            return mac.doFinal(data);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign JWT", e);
        }
    }

    private static String b64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String extractStringField(String json, String key) {
        String search = "\"" + key + "\":\"";
        int start = json.indexOf(search);
        if (start < 0) {
            throw new IllegalArgumentException("Missing claim: " + key);
        }
        int valStart = start + search.length();
        int valEnd = json.indexOf("\"", valStart);
        if (valEnd < 0) {
            throw new IllegalArgumentException("Invalid claim format: " + key);
        }
        return json.substring(valStart, valEnd);
    }

    private static long extractLongField(String json, String key) {
        String search = "\"" + key + "\":";
        int start = json.indexOf(search);
        if (start < 0) {
            return -1L;
        }
        int valStart = start + search.length();
        int valEnd = valStart;
        while (valEnd < json.length() && Character.isDigit(json.charAt(valEnd))) {
            valEnd++;
        }
        if (valEnd == valStart) {
            return -1L;
        }
        return Long.parseLong(json.substring(valStart, valEnd));
    }
}