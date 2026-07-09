package com.atvp.auth.interfaces.rest.dto;

import com.atvp.auth.application.dto.AuthResult;

public record LoginResponse(boolean mfaRequired, TokenPairResponse tokens) {
    public static LoginResponse from(AuthResult result) {
        if (result.mfaRequired()) {
            return new LoginResponse(true, null);
        }
        return new LoginResponse(false, TokenPairResponse.from(result.tokens()));
    }
}
