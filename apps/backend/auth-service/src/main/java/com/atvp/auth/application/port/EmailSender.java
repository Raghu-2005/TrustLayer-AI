package com.atvp.auth.application.port;

public interface EmailSender {
    void sendVerificationEmail(String toEmail, String verificationLink);
    void sendPasswordResetEmail(String toEmail, String resetLink);
}
