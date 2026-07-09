package com.atvp.auth.infrastructure.security;

import com.atvp.auth.application.dto.TokenPair;
import com.atvp.auth.application.port.AccessTokenIssuer;
import com.atvp.auth.application.port.RefreshTokenRepository;
import com.atvp.auth.application.port.TokenHasher;
import com.atvp.auth.application.port.UserRepository;
import com.atvp.auth.domain.AuthProvider;
import com.atvp.auth.domain.RefreshToken;
import com.atvp.auth.domain.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * On successful OAuth2 login (Google/GitHub/Microsoft), finds-or-creates the
 * local User record keyed by the provider-verified email, then issues our
 * own JWT pair exactly as a password login would — downstream services
 * never need to know or care which identity provider was used (HLD.md §2).
 *
 * Redirects back to the SPA with the token pair as a URL fragment so tokens
 * never land in server access logs or browser history via query string.
 */
@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final AccessTokenIssuer accessTokenIssuer;
    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenHasher tokenHasher;
    private final Clock clock;
    private final Duration refreshTokenTtl;
    private final String frontendRedirectBaseUrl;

    public OAuth2LoginSuccessHandler(UserRepository userRepository,
                                      AccessTokenIssuer accessTokenIssuer,
                                      RefreshTokenRepository refreshTokenRepository,
                                      TokenHasher tokenHasher,
                                      Clock clock,
                                      @Value("${atvp.auth.refresh-token-ttl-days:7}") long refreshTokenTtlDays,
                                      @Value("${atvp.frontend-base-url}") String frontendRedirectBaseUrl) {
        this.userRepository = userRepository;
        this.accessTokenIssuer = accessTokenIssuer;
        this.refreshTokenRepository = refreshTokenRepository;
        this.tokenHasher = tokenHasher;
        this.clock = clock;
        this.refreshTokenTtl = Duration.ofDays(refreshTokenTtlDays);
        this.frontendRedirectBaseUrl = frontendRedirectBaseUrl;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                         Authentication authentication) throws IOException {
        OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
        OAuth2User oAuth2User = oauthToken.getPrincipal();

        String email = extractEmail(oauthToken.getAuthorizedClientRegistrationId(), oAuth2User);
        AuthProvider provider = mapProvider(oauthToken.getAuthorizedClientRegistrationId());

        Instant now = Instant.now(clock);
        User user = userRepository.findByEmail(email)
                .orElseGet(() -> userRepository.save(User.registerOAuth(email, provider, now)));

        String accessToken = accessTokenIssuer.issueAccessToken(user);
        String rawRefresh = tokenHasher.generateOpaqueToken();
        RefreshToken refreshToken = RefreshToken.issueNewFamily(user.id(), tokenHasher.hash(rawRefresh), now, refreshTokenTtl);
        refreshTokenRepository.save(refreshToken);

        TokenPair tokens = new TokenPair(accessToken, rawRefresh, accessTokenIssuer.accessTokenTtlSeconds());

        String redirectUrl = frontendRedirectBaseUrl + "/oauth/callback#access_token=" + tokens.accessToken()
                + "&refresh_token=" + tokens.refreshToken()
                + "&expires_in=" + tokens.expiresIn();
        response.sendRedirect(redirectUrl);
    }

    private String extractEmail(String registrationId, OAuth2User oAuth2User) {
        Map<String, Object> attrs = oAuth2User.getAttributes();
        Object email = attrs.get("email");
        if (email == null) {
            // GitHub's primary email may require a secondary /user/emails call in a fuller
            // implementation; for accounts with a public email this attribute is present directly.
            throw new IllegalStateException(
                    "OAuth provider [" + registrationId + "] did not return an email attribute; "
                            + "ensure the 'email' scope is requested and the account has a verified public email");
        }
        return email.toString().toLowerCase().trim();
    }

    private AuthProvider mapProvider(String registrationId) {
        return switch (registrationId.toLowerCase()) {
            case "google" -> AuthProvider.GOOGLE;
            case "github" -> AuthProvider.GITHUB;
            case "microsoft", "azure" -> AuthProvider.MICROSOFT;
            default -> throw new IllegalArgumentException("Unknown OAuth registration id: " + registrationId);
        };
    }
}
