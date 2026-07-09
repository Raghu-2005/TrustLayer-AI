package com.atvp.auth.domain.exception;

import com.atvp.kernel.exception.ConflictException;

public class UserAlreadyExistsException extends ConflictException {
    public UserAlreadyExistsException(String email) {
        super("USER_ALREADY_EXISTS", "An account with email [" + email + "] already exists");
    }
}
