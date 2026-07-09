package com.atvp.auth.infrastructure.security;

import com.atvp.auth.domain.AuthProvider;
import com.atvp.auth.domain.User;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider provider;
    private final Instant fixedNow = Instant.parse("2026-01-01T00:00:00Z");

    @BeforeEach
    void setUp() {
        JwtSigningKey signingKey = new JwtSigningKey("", "", "test-key-1");
        Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);
        provider = new JwtTokenProvider(signingKey, fixedClock, 900, "https://auth.atvp.dev");
    }

    @Test
    void issueAccessToken_producesAValidSignedJwtWithExpectedClaims() throws Exception {
        User user = User.registerOAuth("jwt-test@example.com", AuthProvider.GOOGLE, fixedNow);

        String token = provider.issueAccessToken(user);
        SignedJWT parsed = SignedJWT.parse(token);
        var claims = parsed.getJWTClaimsSet();

        assertThat(parsed.getHeader().getKeyID()).isEqualTo("test-key-1");
        assertThat(claims.getSubject()).isEqualTo(user.id().toString());
        assertThat(claims.getIssuer()).isEqualTo("https://auth.atvp.dev");
        assertThat(claims.getStringClaim("email")).isEqualTo("jwt-test@example.com");
        assertThat(claims.getExpirationTime().toInstant()).isEqualTo(fixedNow.plusSeconds(900));
    }

    @Test
    void accessTokenTtlSeconds_returnsConfiguredValue() {
        assertThat(provider.accessTokenTtlSeconds()).isEqualTo(900);
    }
}
