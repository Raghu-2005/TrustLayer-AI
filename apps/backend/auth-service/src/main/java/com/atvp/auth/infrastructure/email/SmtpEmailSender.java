package com.atvp.auth.infrastructure.email;

import com.atvp.auth.application.port.EmailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class SmtpEmailSender implements EmailSender {

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public SmtpEmailSender(JavaMailSender mailSender,
                            @Value("${atvp.mail.from-address:no-reply@atvp.dev}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    @Override
    public void sendVerificationEmail(String toEmail, String verificationLink) {
        send(toEmail, "Verify your AI Trust Verification Platform account",
                "Welcome! Please confirm your email address by opening this link:\n\n"
                        + verificationLink
                        + "\n\nThis link expires in 24 hours. If you didn't create this account, you can ignore this email.");
    }

    @Override
    public void sendPasswordResetEmail(String toEmail, String resetLink) {
        send(toEmail, "Reset your AI Trust Verification Platform password",
                "We received a request to reset your password. Open this link to choose a new one:\n\n"
                        + resetLink
                        + "\n\nThis link expires in 30 minutes. If you didn't request this, you can safely ignore this email — your password will not be changed.");
    }

    private void send(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }
}
