package com.atvp.auth.infrastructure.security;

import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;

/**
 * Holds the RSA key pair used to sign access tokens and expose the JWKS
 * endpoint (see JwksController). In production the key MUST be provided via
 * {@code atvp.jwt.private-key-pem} / {@code atvp.jwt.public-key-pem} (sourced
 * from the secrets manager per SECURITY-MODEL.md) so keys survive restarts
 * and are shared correctly if this service ever scales beyond one replica
 * with sticky key material. If unset, a fresh key pair is generated at
 * startup — convenient for local development only.
 */
@Component
public class JwtSigningKey {

    private final RSAPrivateKey privateKey;
    private final RSAPublicKey publicKey;
    private final String keyId;

    public JwtSigningKey(@Value("${atvp.jwt.private-key-pem:}") String privateKeyPem,
                          @Value("${atvp.jwt.public-key-pem:}") String publicKeyPem,
                          @Value("${atvp.jwt.key-id:atvp-dev-key-1}") String keyId) {
        this.keyId = keyId;
        if (!privateKeyPem.isBlank() && !publicKeyPem.isBlank()) {
            this.privateKey = PemUtils.parsePrivateKey(privateKeyPem);
            this.publicKey = PemUtils.parsePublicKey(publicKeyPem);
        } else {
            KeyPair pair = generateEphemeralKeyPair();
            this.privateKey = (RSAPrivateKey) pair.getPrivate();
            this.publicKey = (RSAPublicKey) pair.getPublic();
        }
    }

    private KeyPair generateEphemeralKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate ephemeral RSA key pair for local dev", e);
        }
    }

    public RSAPrivateKey privateKey() {
        return privateKey;
    }

    public RSAPublicKey publicKey() {
        return publicKey;
    }

    public String keyId() {
        return keyId;
    }

    public RSAKey toJwk() {
        return new RSAKey.Builder(publicKey)
                .keyID(keyId)
                .build();
    }

    /** Utility for parsing PEM-encoded keys from config/secret manager. */
    static final class PemUtils {
        private PemUtils() {
        }

        static RSAPrivateKey parsePrivateKey(String pem) {
            try {
                String cleaned = pem
                        .replace("-----BEGIN PRIVATE KEY-----", "")
                        .replace("-----END PRIVATE KEY-----", "")
                        .replaceAll("\\s", "");
                byte[] decoded = Base64.getDecoder().decode(cleaned);
                var spec = new java.security.spec.PKCS8EncodedKeySpec(decoded);
                var factory = java.security.KeyFactory.getInstance("RSA");
                return (RSAPrivateKey) factory.generatePrivate(spec);
            } catch (Exception e) {
                throw new IllegalStateException("Invalid RSA private key PEM configuration", e);
            }
        }

        static RSAPublicKey parsePublicKey(String pem) {
            try {
                String cleaned = pem
                        .replace("-----BEGIN PUBLIC KEY-----", "")
                        .replace("-----END PUBLIC KEY-----", "")
                        .replaceAll("\\s", "");
                byte[] decoded = Base64.getDecoder().decode(cleaned);
                var spec = new java.security.spec.X509EncodedKeySpec(decoded);
                var factory = java.security.KeyFactory.getInstance("RSA");
                return (RSAPublicKey) factory.generatePublic(spec);
            } catch (Exception e) {
                throw new IllegalStateException("Invalid RSA public key PEM configuration", e);
            }
        }
    }
}
