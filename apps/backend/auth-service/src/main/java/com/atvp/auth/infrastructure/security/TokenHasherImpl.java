package com.atvp.auth.infrastructure.security;

import com.atvp.auth.application.port.TokenHasher;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Refresh/verification/reset tokens are opaque random strings, never JWTs.
 * Only their SHA-256 hash is ever stored (see SECURITY-MODEL.md); the raw
 * value exists only transiently (in the HTTP response or the outbound
 * email) and cannot be reconstructed from the database even by someone with
 * full DB access.
 */
@Component
public class TokenHasherImpl implements TokenHasher {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Override
    public String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    @Override
    public String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
