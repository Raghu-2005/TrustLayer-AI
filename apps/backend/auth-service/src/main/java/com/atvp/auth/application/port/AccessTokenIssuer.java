package com.atvp.auth.application.port;

import com.atvp.auth.domain.User;

/** Issues signed JWT access tokens. Implemented by infrastructure.security.JwtTokenProvider. */
public interface AccessTokenIssuer {
    String issueAccessToken(User user);
    long accessTokenTtlSeconds();
}
