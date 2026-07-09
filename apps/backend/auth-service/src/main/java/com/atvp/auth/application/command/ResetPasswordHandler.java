package com.atvp.auth.application.command;

import com.atvp.auth.application.port.OneTimeTokenStore;
import com.atvp.auth.application.port.RefreshTokenRepository;
import com.atvp.auth.application.port.TokenHasher;
import com.atvp.auth.application.port.UserRepository;
import com.atvp.auth.domain.exception.InvalidTokenException;
import com.atvp.kernel.exception.NotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class ResetPasswordHandler {

    private final OneTimeTokenStore tokenStore;
    private final TokenHasher tokenHasher;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;

    ResetPasswordHandler(OneTimeTokenStore tokenStore, TokenHasher tokenHasher,
                          UserRepository userRepository, PasswordEncoder passwordEncoder,
                          RefreshTokenRepository refreshTokenRepository, Clock clock) {
        this.tokenStore = tokenStore;
        this.tokenHasher = tokenHasher;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenRepository = refreshTokenRepository;
        this.clock = clock;
    }

    @Transactional
    public void handle(ResetPasswordCommand command) {
        String hash = tokenHasher.hash(command.rawToken());
        var userId = tokenStore.consume(hash, OneTimeTokenStore.Purpose.PASSWORD_RESET, Instant.now(clock))
                .orElseThrow(() -> new InvalidTokenException("Password reset token"));

        var user = userRepository.findById(userId)
                .orElseThrow(() -> NotFoundException.of("User", userId));

        user.changePasswordHash(passwordEncoder.encode(command.newPassword()), Instant.now(clock));
        userRepository.save(user);

        refreshTokenRepository.revokeAllForUser(user.id());
    }
}
