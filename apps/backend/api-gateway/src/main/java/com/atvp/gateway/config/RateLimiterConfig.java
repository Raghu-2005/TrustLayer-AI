package com.atvp.gateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

/**
 * Resolves the rate-limit bucket key: prefer an API key header (machine
 * clients get their own independent budget per SRS FR-7), fall back to the
 * validated JWT subject, then to remote address for genuinely anonymous
 * traffic (e.g. hitting /register itself).
 */
@Configuration
public class RateLimiterConfig {

    @Bean
    public KeyResolver rateLimiterKeyResolver() {
        return exchange -> {
            String apiKey = exchange.getRequest().getHeaders().getFirst("X-Api-Key");
            if (apiKey != null && !apiKey.isBlank()) {
                return Mono.just("apikey:" + apiKey);
            }
            return exchange.getPrincipal()
                    .map(principal -> "user:" + principal.getName())
                    .switchIfEmpty(Mono.just("anon:" +
                            (exchange.getRequest().getRemoteAddress() != null
                                    ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                                    : "unknown")));
        };
    }
}
