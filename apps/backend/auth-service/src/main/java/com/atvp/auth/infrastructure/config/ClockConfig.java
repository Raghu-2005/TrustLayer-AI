package com.atvp.auth.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * A single injectable Clock bean so every time-dependent piece of business
 * logic (token expiry, lockouts, MFA) can be deterministically controlled
 * in tests via a fixed Clock, instead of calling Instant.now() directly.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
