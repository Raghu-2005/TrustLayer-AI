package com.atvp.auth.application.command;

import com.atvp.auth.application.port.OneTimeTokenStore;
import com.atvp.auth.application.port.TokenHasher;
import com.atvp.auth.application.port.UserRepository;
import com.atvp.auth.domain.exception.InvalidTokenException;
import com.atvp.kernel.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class VerifyEmailHandler {

    private final OneTimeTokenStore tokenStore;
    private final TokenHasher tokenHasher;
    private final UserRepository userRepository;
    private final Clock clock;

    VerifyEmailHandler(OneTimeTokenStore tokenStore, TokenHasher tokenHasher,
                        UserRepository userRepository, Clock clock) {
        this.tokenStore = tokenStore;
        this.tokenHasher = tokenHasher;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional
    public void handle(VerifyEmailCommand command) {
        String hash = tokenHasher.hash(command.rawToken());
        var userId = tokenStore.consume(hash, OneTimeTokenStore.Purpose.EMAIL_VERIFICATION, Instant.now(clock))
                .orElseThrow(() -> new InvalidTokenException("Email verification token"));

        var user = userRepository.findById(userId)
                .orElseThrow(() -> NotFoundException.of("User", userId));
        user.markEmailVerified(Instant.now(clock));
        userRepository.save(user);
    }
}
