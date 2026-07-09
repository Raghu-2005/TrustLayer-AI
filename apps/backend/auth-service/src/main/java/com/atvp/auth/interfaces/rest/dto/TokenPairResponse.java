package com.atvp.auth.interfaces.rest.dto;

import com.atvp.auth.application.dto.TokenPair;

public record TokenPairResponse(String accessToken, String refreshToken, long expiresIn) {
    public static TokenPairResponse from(TokenPair pair) {
        return new TokenPairResponse(pair.accessToken(), pair.refreshToken(), pair.expiresIn());
    }
}
