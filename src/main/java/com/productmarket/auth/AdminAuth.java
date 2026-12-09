package com.productmarket.auth;

import com.productmarket.service.PostgresDatabaseService;

import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Stateless HMAC-SHA256 admin authentication and DB-backed password management.
 */
public final class AdminAuth {
    private static final String ADMIN_USERNAME = getEnvOrDefault("ADMIN_USERNAME", "admin");
    private static final String DEFAULT_ADMIN_PASSWORD = getEnvOrDefault("ADMIN_PASSWORD", "admin123");
    private static final String PASSWORD_SETTING_KEY = "ADMIN_PASSWORD_HASH";
    private static final byte[] SECRET_BYTES = resolveSecretBytes();
    private static final long TOKEN_TTL_MS = 24L * 60L * 60L * 1000L; // 24 hours
    private static final int PBKDF2_ITERATIONS = 65536;
    private static final int PBKDF2_KEY_BITS = 256;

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
        if (!userMatch || !verifyPassword(password)) {
            return null;
        }

        long expiresAt = System.currentTimeMillis() + TOKEN_TTL_MS;
        String payload = ADMIN_USERNAME + ":" + expiresAt;
        String payloadB64 = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String sigB64 = sign(payloadB64);
        return payloadB64 + "." + sigB64;
    }

    public static String changePassword(String username, String currentPassword, String newPassword) {
        if (username == null || !MessageDigest.isEqual(
                username.trim().getBytes(StandardCharsets.UTF_8),
                ADMIN_USERNAME.getBytes(StandardCharsets.UTF_8))) {
            return "Unauthorized admin user.";
        }
        if (currentPassword == null || !verifyPassword(currentPassword)) {
            return "Current password is incorrect.";
        }
        if (newPassword == null || newPassword.length() < 6) {
            return "New password must be at least 6 characters.";
        }
        if (currentPassword.equals(newPassword)) {
            return "New password must be different from the current password.";
        }

        try {
            String hashed = hashPassword(newPassword);
            PostgresDatabaseService.upsertSystemSetting(
                    PASSWORD_SETTING_KEY,
                    hashed,
                    "Hashed admin portal login password"
            );
            return null;
        } catch (Exception e) {
            return "Failed to save new password: " + e.getMessage();
        }
    }

    private static boolean verifyPassword(String rawPassword) {
        String stored = PostgresDatabaseService.getSystemSetting(PASSWORD_SETTING_KEY);
        if (stored != null && stored.startsWith("pbkdf2$")) {
            String[] parts = stored.split("\\$");
            if (parts.length == 3) {
                try {
                    byte[] salt = Base64.getDecoder().decode(parts[1]);
                    byte[] expectedHash = Base64.getDecoder().decode(parts[2]);
                    byte[] actualHash = pbkdf2(rawPassword, salt);
                    return MessageDigest.isEqual(actualHash, expectedHash);
                } catch (Exception ignored) {
                    return false;
                }
            }
        }
        return MessageDigest.isEqual(
                rawPassword.getBytes(StandardCharsets.UTF_8),
                DEFAULT_ADMIN_PASSWORD.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static String hashPassword(String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        byte[] hash = pbkdf2(password, salt);
        return "pbkdf2$"
                + Base64.getEncoder().encodeToString(salt)
                + "$"
                + Base64.getEncoder().encodeToString(hash);
    }

    private static byte[] pbkdf2(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException("PBKDF2 hashing failed", e);
        }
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
