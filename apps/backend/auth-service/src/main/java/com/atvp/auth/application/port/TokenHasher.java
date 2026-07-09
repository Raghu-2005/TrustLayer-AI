package com.atvp.auth.application.port;

/** One-way hashing for opaque refresh/reset/verification tokens before storage/comparison. */
public interface TokenHasher {
    String hash(String rawToken);
    String generateOpaqueToken();
}
