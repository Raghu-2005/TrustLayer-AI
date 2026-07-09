package com.atvp.auth.application.command;

import com.atvp.auth.application.port.EmailSender;
import com.atvp.auth.application.port.OneTimeTokenStore;
import com.atvp.auth.application.port.TokenHasher;
import com.atvp.auth.application.port.UserRepository;
import com.atvp.auth.domain.User;
import com.atvp.auth.domain.exception.UserAlreadyExistsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class RegisterUserHandler {

    private static final Duration VERIFICATION_TOKEN_TTL = Duration.ofHours(24);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailSender emailSender;
    private final TokenHasher tokenHasher;
    private final OneTimeTokenStore tokenStore;
    private final Clock clock;
    private final String publicBaseUrl;

    RegisterUserHandler(UserRepository userRepository,
                         PasswordEncoder passwordEncoder,
                         EmailSender emailSender,
                         TokenHasher tokenHasher,
                         OneTimeTokenStore tokenStore,
                         Clock clock,
                         @Value("${atvp.public-base-url}") String publicBaseUrl) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailSender = emailSender;
        this.tokenHasher = tokenHasher;
        this.tokenStore = tokenStore;
        this.clock = clock;
        this.publicBaseUrl = publicBaseUrl;
    }

    @Transactional
    public User handle(RegisterUserCommand command) {
        String normalizedEmail = command.email().toLowerCase().trim();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new UserAlreadyExistsException(normalizedEmail);
        }

        String hash = passwordEncoder.encode(command.rawPassword());
        User user = User.registerLocal(normalizedEmail, hash, Instant.now(clock));
        User saved = userRepository.save(user);

        String rawToken = tokenHasher.generateOpaqueToken();
        tokenStore.store(saved.id(), tokenHasher.hash(rawToken),
                OneTimeTokenStore.Purpose.EMAIL_VERIFICATION, Instant.now(clock).plus(VERIFICATION_TOKEN_TTL));

        String link = publicBaseUrl + "/verify-email?token=" + rawToken;
        emailSender.sendVerificationEmail(saved.email(), link);

        return saved;
    }
}
