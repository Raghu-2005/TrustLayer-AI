package com.atvp.auth.application.command;

import com.atvp.auth.application.dto.TokenPair;
import com.atvp.auth.application.port.AccessTokenIssuer;
import com.atvp.auth.application.port.RefreshTokenRepository;
import com.atvp.auth.application.port.TokenHasher;
import com.atvp.auth.application.port.UserRepository;
import com.atvp.auth.domain.RefreshToken;
import com.atvp.auth.domain.User;
import com.atvp.auth.domain.exception.InvalidTokenException;
import com.atvp.auth.domain.exception.TokenReuseDetectedException;
import com.atvp.kernel.exception.NotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class RefreshTokenHandler {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final TokenHasher tokenHasher;
    private final AccessTokenIssuer accessTokenIssuer;
    private final Clock clock;
    private final Duration refreshTokenTtl;

    RefreshTokenHandler(RefreshTokenRepository refreshTokenRepository,
                         UserRepository userRepository,
                         TokenHasher tokenHasher,
                         AccessTokenIssuer accessTokenIssuer,
                         Clock clock,
                         @Value("${atvp.auth.refresh-token-ttl-days:7}") long refreshTokenTtlDays) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.tokenHasher = tokenHasher;
        this.accessTokenIssuer = accessTokenIssuer;
        this.clock = clock;
        this.refreshTokenTtl = Duration.ofDays(refreshTokenTtlDays);
    }

    @Transactional
    public TokenPair handle(RefreshTokenCommand command) {
        Instant now = Instant.now(clock);
        String presentedHash = tokenHasher.hash(command.rawRefreshToken());

        RefreshToken existing = refreshTokenRepository.findByTokenHash(presentedHash)
                .orElseThrow(() -> new InvalidTokenException("Refresh token"));

        if (existing.isRevoked()) {
            throw new InvalidTokenException("Refresh token");
        }

        if (existing.isUsed()) {
            refreshTokenRepository.revokeAllInFamily(existing.familyId());
            throw new TokenReuseDetectedException();
        }

        if (existing.isExpired(now)) {
            throw new InvalidTokenException("Refresh token");
        }

        existing.markUsed(now);
        refreshTokenRepository.save(existing);

        User user = userRepository.findById(existing.userId())
                .orElseThrow(() -> NotFoundException.of("User", existing.userId()));

        String rawNextRefresh = tokenHasher.generateOpaqueToken();
        RefreshToken next = RefreshToken.rotate(
                user.id(), tokenHasher.hash(rawNextRefresh), existing.familyId(), now, refreshTokenTtl);
        refreshTokenRepository.save(next);

        String accessToken = accessTokenIssuer.issueAccessToken(user);
        return new TokenPair(accessToken, rawNextRefresh, accessTokenIssuer.accessTokenTtlSeconds());
    }
}
