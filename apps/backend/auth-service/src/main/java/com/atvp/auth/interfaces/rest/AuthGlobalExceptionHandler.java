package com.atvp.auth.interfaces.rest;

import com.atvp.kernel.web.GlobalExceptionHandlerSupport;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class AuthGlobalExceptionHandler extends GlobalExceptionHandlerSupport {
    // No auth-specific overrides needed yet; all mappings come from the shared base.
}
