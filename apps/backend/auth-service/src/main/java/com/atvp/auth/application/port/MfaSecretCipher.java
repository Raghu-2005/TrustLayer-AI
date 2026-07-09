package com.atvp.auth.application.port;

/** Encrypts/decrypts TOTP secrets at rest (AES-256-GCM, see SECURITY-MODEL.md). */
public interface MfaSecretCipher {
    String encrypt(String plainSecret);
    String decrypt(String cipherText);
}
