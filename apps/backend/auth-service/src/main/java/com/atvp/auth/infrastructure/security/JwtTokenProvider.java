package com.atvp.auth.infrastructure.security;

import com.atvp.auth.application.port.AccessTokenIssuer;
import com.atvp.auth.domain.User;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.stream.Collectors;

@Component
public class JwtTokenProvider implements AccessTokenIssuer {

    private final JwtSigningKey signingKey;
    private final Clock clock;
    private final long ttlSeconds;
    private final String issuer;

    public JwtTokenProvider(JwtSigningKey signingKey, Clock clock,
                             @Value("${atvp.jwt.access-token-ttl-seconds:900}") long ttlSeconds,
                             @Value("${atvp.jwt.issuer:https://auth.atvp.dev}") String issuer) {
        this.signingKey = signingKey;
        this.clock = clock;
        this.ttlSeconds = ttlSeconds;
        this.issuer = issuer;
    }

    @Override
    public String issueAccessToken(User user) {
        try {
            Instant now = Instant.now(clock);
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject(user.id().toString())
                    .issuer(issuer)
                    .issueTime(Date.from(now))
                    .expirationTime(Date.from(now.plusSeconds(ttlSeconds)))
                    .claim("email", user.email())
                    .claim("roles", user.roles().stream().map(Enum::name).collect(Collectors.toList()))
                    .claim("mfa", user.mfaEnabled())
                    .build();

            JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.RS256)
                    .keyID(signingKey.keyId())
                    .type(com.nimbusds.jose.JOSEObjectType.JWT)
                    .build();

            SignedJWT signedJWT = new SignedJWT(header, claims);
            signedJWT.sign(new RSASSASigner(signingKey.privateKey()));
            return signedJWT.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Failed to sign access token", e);
        }
    }

    @Override
    public long accessTokenTtlSeconds() {
        return ttlSeconds;
    }
}
