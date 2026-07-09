package com.atvp.kernel.web;

import com.atvp.kernel.exception.ConflictException;
import com.atvp.kernel.exception.DomainException;
import com.atvp.kernel.exception.NotFoundException;
import com.atvp.kernel.exception.UnauthorizedException;
import com.atvp.kernel.exception.ValidationException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.net.URI;
import java.time.Instant;
import java.util.stream.Collectors;

/**
 * Shared RFC 7807 (application/problem+json) mapping logic. Each service's
 * {@code @RestControllerAdvice} class extends this and only needs to add
 * service-specific exception mappings on top.
 *
 * Deliberately never includes stack traces or internal exception messages for
 * unexpected errors in the response body (see SECURITY-MODEL.md, Information
 * Disclosure).
 */
public abstract class GlobalExceptionHandlerSupport {

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException ex, HttpServletRequest req) {
        return build(HttpStatus.NOT_FOUND, ex.errorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException ex, HttpServletRequest req) {
        return build(HttpStatus.CONFLICT, ex.errorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ProblemDetail handleUnauthorized(UnauthorizedException ex, HttpServletRequest req) {
        return build(HttpStatus.UNAUTHORIZED, ex.errorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(ValidationException.class)
    public ProblemDetail handleValidation(ValidationException ex, HttpServletRequest req) {
        ProblemDetail pd = build(HttpStatus.BAD_REQUEST, ex.errorCode(), ex.getMessage(), req);
        pd.setProperty("violations", ex.violations());
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleBeanValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        var violations = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.toList());
        ProblemDetail pd = build(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                "Request failed validation", req);
        pd.setProperty("violations", violations);
        return pd;
    }

    @ExceptionHandler(DomainException.class)
    public ProblemDetail handleGenericDomain(DomainException ex, HttpServletRequest req) {
        return build(HttpStatus.UNPROCESSABLE_ENTITY, ex.errorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest req) {
        // Intentionally generic message: never leak internal exception detail to clients.
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "An unexpected error occurred. Reference the X-Request-Id header when contacting support.", req);
    }

    private ProblemDetail build(HttpStatus status, String errorCode, String message, HttpServletRequest req) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, message);
        pd.setTitle(errorCode);
        pd.setType(URI.create("https://docs.atvp.dev/errors/" + errorCode.toLowerCase()));
        pd.setProperty("errorCode", errorCode);
        pd.setProperty("timestamp", Instant.now());
        pd.setProperty("path", req.getRequestURI());
        String requestId = req.getHeader("X-Request-Id");
        if (requestId != null) {
            pd.setProperty("requestId", requestId);
        }
        return pd;
    }
}
