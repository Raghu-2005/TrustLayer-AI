package com.atvp.auth.application.command;

import com.atvp.auth.application.port.EmailSender;
import com.atvp.auth.application.port.OneTimeTokenStore;
import com.atvp.auth.application.port.TokenHasher;
import com.atvp.auth.application.port.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class ForgotPasswordHandler {

    private static final Duration RESET_TOKEN_TTL = Duration.ofMinutes(30);

    private final UserRepository userRepository;
    private final OneTimeTokenStore tokenStore;
    private final TokenHasher tokenHasher;
    private final EmailSender emailSender;
    private final Clock clock;
    private final String publicBaseUrl;

    ForgotPasswordHandler(UserRepository userRepository, OneTimeTokenStore tokenStore,
                          TokenHasher tokenHasher, EmailSender emailSender, Clock clock,
                          @Value("${atvp.public-base-url}") String publicBaseUrl) {
        this.userRepository = userRepository;
        this.tokenStore = tokenStore;
        this.tokenHasher = tokenHasher;
        this.emailSender = emailSender;
        this.clock = clock;
        this.publicBaseUrl = publicBaseUrl;
    }

    @Transactional
    public void handle(ForgotPasswordCommand command) {
        userRepository.findByEmail(command.email().toLowerCase().trim()).ifPresent(user -> {
            String rawToken = tokenHasher.generateOpaqueToken();
            tokenStore.store(user.id(), tokenHasher.hash(rawToken),
                    OneTimeTokenStore.Purpose.PASSWORD_RESET, Instant.now(clock).plus(RESET_TOKEN_TTL));
            String link = publicBaseUrl + "/reset-password?token=" + rawToken;
            emailSender.sendPasswordResetEmail(user.email(), link);
        });
    }
}
