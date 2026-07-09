package com.atvp.auth.application.command;

import com.atvp.auth.application.dto.AuthResult;
import com.atvp.auth.application.dto.TokenPair;
import com.atvp.auth.application.port.AccessTokenIssuer;
import com.atvp.auth.application.port.MfaSecretCipher;
import com.atvp.auth.application.port.RefreshTokenRepository;
import com.atvp.auth.application.port.TokenHasher;
import com.atvp.auth.application.port.TotpVerifier;
import com.atvp.auth.application.port.UserRepository;
import com.atvp.auth.domain.RefreshToken;
import com.atvp.auth.domain.User;
import com.atvp.auth.domain.UserStatus;
import com.atvp.auth.domain.exception.InvalidCredentialsException;
import com.atvp.auth.domain.exception.InvalidMfaCodeException;
import com.atvp.kernel.exception.UnauthorizedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class LoginHandler {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenIssuer accessTokenIssuer;
    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenHasher tokenHasher;
    private final MfaSecretCipher mfaSecretCipher;
    private final TotpVerifier totpVerifier;
    private final Clock clock;
    private final Duration refreshTokenTtl;

    LoginHandler(UserRepository userRepository,
                 PasswordEncoder passwordEncoder,
                 AccessTokenIssuer accessTokenIssuer,
                 RefreshTokenRepository refreshTokenRepository,
                 TokenHasher tokenHasher,
                 MfaSecretCipher mfaSecretCipher,
                 TotpVerifier totpVerifier,
                 Clock clock,
                 @Value("${atvp.auth.refresh-token-ttl-days:7}") long refreshTokenTtlDays) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.accessTokenIssuer = accessTokenIssuer;
        this.refreshTokenRepository = refreshTokenRepository;
        this.tokenHasher = tokenHasher;
        this.mfaSecretCipher = mfaSecretCipher;
        this.totpVerifier = totpVerifier;
        this.clock = clock;
        this.refreshTokenTtl = Duration.ofDays(refreshTokenTtlDays);
    }

    @Transactional
    public AuthResult handle(LoginCommand command) {
        Instant now = Instant.now(clock);
        User user = userRepository.findByEmail(command.email().toLowerCase().trim())
                .orElseThrow(InvalidCredentialsException::new);

        if (user.isLocked(now)) {
            throw new UnauthorizedException("ACCOUNT_LOCKED",
                    "Account is temporarily locked due to repeated failed login attempts. Try again later.");
        }

        if (user.passwordHash() == null || !passwordEncoder.matches(command.rawPassword(), user.passwordHash())) {
            user.registerFailedLogin(now, MAX_FAILED_ATTEMPTS, LOCKOUT_DURATION);
            userRepository.save(user);
            throw new InvalidCredentialsException();
        }

        if (user.status() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("EMAIL_NOT_VERIFIED", "Please verify your email before logging in");
        }

        if (user.mfaEnabled()) {
            if (command.mfaCode() == null || command.mfaCode().isBlank()) {
                return AuthResult.mfaChallenge();
            }
            String plainSecret = mfaSecretCipher.decrypt(user.mfaSecretEncrypted());
            if (!totpVerifier.verifyCode(plainSecret, command.mfaCode())) {
                throw new InvalidMfaCodeException();
            }
        }

        user.registerSuccessfulLogin(now);
        userRepository.save(user);

        return AuthResult.success(issueTokenPair(user, now));
    }

    private TokenPair issueTokenPair(User user, Instant now) {
        String accessToken = accessTokenIssuer.issueAccessToken(user);
        String rawRefresh = tokenHasher.generateOpaqueToken();
        RefreshToken refreshToken = RefreshToken.issueNewFamily(
                user.id(), tokenHasher.hash(rawRefresh), now, refreshTokenTtl);
        refreshTokenRepository.save(refreshToken);
        return new TokenPair(accessToken, rawRefresh, accessTokenIssuer.accessTokenTtlSeconds());
    }
}
