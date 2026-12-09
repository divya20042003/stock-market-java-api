package com.productmarket.auth;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Stateless HMAC-SHA256 admin authentication helper.
 */
public final class AdminAuth {
    private static final String ADMIN_USERNAME = getEnvOrDefault("ADMIN_USERNAME", "admin");
    private static final String ADMIN_PASSWORD = getEnvOrDefault("ADMIN_PASSWORD", "admin123");
    private static final byte[] SECRET_BYTES = resolveSecretBytes();
    private static final long TOKEN_TTL_MS = 24L * 60L * 60L * 1000L; // 24 hours

    private AdminAuth() {}

    private static String getEnvOrDefault(String key, String fallback) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }

    private static byte[] resolveSecretBytes() {
        String envSecret = System.getenv("AUTH_SECRET");
        if (envSecret != null && !envSecret.isBlank()) {
            return envSecret.trim().getBytes(StandardCharsets.UTF_8);
        }
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        return random;
    }

    public static String authenticate(String username, String password) {
        if (username == null || password == null) {
            return null;
        }
        boolean userMatch = MessageDigest.isEqual(
                username.trim().getBytes(StandardCharsets.UTF_8),
                ADMIN_USERNAME.getBytes(StandardCharsets.UTF_8)
        );
        boolean passMatch = MessageDigest.isEqual(
                password.getBytes(StandardCharsets.UTF_8),
                ADMIN_PASSWORD.getBytes(StandardCharsets.UTF_8)
        );
        if (!userMatch || !passMatch) {
            return null;
        }

        long expiresAt = System.currentTimeMillis() + TOKEN_TTL_MS;
        String payload = ADMIN_USERNAME + ":" + expiresAt;
        String payloadB64 = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String sigB64 = sign(payloadB64);
        return payloadB64 + "." + sigB64;
    }

    public static String verifyAuthorizationHeader(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authHeader.substring(7).trim();
        int dot = token.indexOf('.');
        if (dot <= 0 || dot >= token.length() - 1) {
            return null;
        }
        String payloadB64 = token.substring(0, dot);
        String sigB64 = token.substring(dot + 1);
        String expectedSig = sign(payloadB64);

        if (!MessageDigest.isEqual(
                sigB64.getBytes(StandardCharsets.UTF_8),
                expectedSig.getBytes(StandardCharsets.UTF_8))) {
            return null;
        }

        try {
            String payload = new String(Base64.getUrlDecoder().decode(payloadB64), StandardCharsets.UTF_8);
            int colon = payload.lastIndexOf(':');
            if (colon <= 0) {
                return null;
            }
            String user = payload.substring(0, colon);
            long expiresAt = Long.parseLong(payload.substring(colon + 1));
            if (System.currentTimeMillis() > expiresAt) {
                return null;
            }
            return user;
        } catch (Exception e) {
            return null;
        }
    }

    private static String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET_BYTES, "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign auth token", e);
        }
    }
}
