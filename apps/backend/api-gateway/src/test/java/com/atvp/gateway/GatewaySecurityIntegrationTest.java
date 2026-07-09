package com.atvp.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Verifies the Gateway's authorization boundary: public auth endpoints are
 * reachable without a token, everything else demands one. The JWKS decoder
 * fetches lazily on first token validation, so this test never needs a live
 * Auth Service — no request in this test presents a token to validate.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewaySecurityIntegrationTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void publicAuthRoutesAreReachableWithoutTokenEvenIfDownstreamIsUnavailable() {
        // The downstream auth-service isn't running in this test, so we
        // expect a gateway timeout/bad-gateway rather than 401 — the point
        // being proven is that Spring Security let the request through to
        // the routing layer at all, instead of rejecting it for missing auth.
        webTestClient.post()
                .uri("/api/v1/auth/login")
                .exchange()
                .expectStatus().is5xxServerError();
    }

    @Test
    void protectedRouteWithoutTokenIsRejected() {
        webTestClient.get()
                .uri("/api/v1/users/me")
                .exchange()
                .expectStatus().isUnauthorized();
    }
}
