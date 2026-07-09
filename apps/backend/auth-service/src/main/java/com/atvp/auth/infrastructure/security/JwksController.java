package com.atvp.auth.infrastructure.security;

import com.nimbusds.jose.jwk.JWKSet;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Exposes the public signing key as a standard JWK Set so the API Gateway
 * and any downstream resource server can validate access tokens via
 * {@code spring.security.oauth2.resourceserver.jwt.jwk-set-uri} without ever
 * holding a shared secret (see HLD.md service topology, SECURITY-MODEL.md).
 */
@RestController
public class JwksController {

    private final JwtSigningKey signingKey;

    public JwksController(JwtSigningKey signingKey) {
        this.signingKey = signingKey;
    }

    @GetMapping("/api/v1/auth/.well-known/jwks.json")
    public Map<String, Object> jwks() {
        return new JWKSet(signingKey.toJwk()).toJSONObject();
    }
}
