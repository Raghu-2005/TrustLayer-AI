package com.atvp.auth.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class PasswordEncoderConfig {

    /**
     * Argon2id, tuned per OWASP Password Storage Cheat Sheet guidance:
     * saltLength=16, hashLength=32, parallelism=1, memory=19MB (19456 KiB),
     * iterations=2. These are the OWASP-recommended minimums for Argon2id;
     * raise memory/iterations further if server headroom allows.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new Argon2PasswordEncoder(16, 32, 1, 19456, 2);
    }
}
