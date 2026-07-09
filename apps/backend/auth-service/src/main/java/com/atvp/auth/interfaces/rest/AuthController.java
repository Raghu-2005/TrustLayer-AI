package com.atvp.auth.interfaces.rest;

import com.atvp.auth.application.command.EnableMfaCommand;
import com.atvp.auth.application.command.EnableMfaHandler;
import com.atvp.auth.application.command.ForgotPasswordCommand;
import com.atvp.auth.application.command.ForgotPasswordHandler;
import com.atvp.auth.application.command.LoginCommand;
import com.atvp.auth.application.command.LoginHandler;
import com.atvp.auth.application.command.RefreshTokenCommand;
import com.atvp.auth.application.command.RefreshTokenHandler;
import com.atvp.auth.application.command.RegisterUserCommand;
import com.atvp.auth.application.command.RegisterUserHandler;
import com.atvp.auth.application.command.ResetPasswordCommand;
import com.atvp.auth.application.command.ResetPasswordHandler;
import com.atvp.auth.application.command.VerifyEmailCommand;
import com.atvp.auth.application.command.VerifyEmailHandler;
import com.atvp.auth.application.command.VerifyMfaCommand;
import com.atvp.auth.application.command.VerifyMfaHandler;
import com.atvp.auth.interfaces.rest.dto.ForgotPasswordRequest;
import com.atvp.auth.interfaces.rest.dto.LoginRequest;
import com.atvp.auth.interfaces.rest.dto.LoginResponse;
import com.atvp.auth.interfaces.rest.dto.MfaEnrollmentResponse;
import com.atvp.auth.interfaces.rest.dto.MfaVerifyRequest;
import com.atvp.auth.interfaces.rest.dto.RefreshRequest;
import com.atvp.auth.interfaces.rest.dto.RegisterRequest;
import com.atvp.auth.interfaces.rest.dto.ResetPasswordRequest;
import com.atvp.auth.interfaces.rest.dto.TokenPairResponse;
import com.atvp.auth.interfaces.rest.dto.VerifyEmailRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final RegisterUserHandler registerUserHandler;
    private final VerifyEmailHandler verifyEmailHandler;
    private final LoginHandler loginHandler;
    private final RefreshTokenHandler refreshTokenHandler;
    private final ForgotPasswordHandler forgotPasswordHandler;
    private final ResetPasswordHandler resetPasswordHandler;
    private final EnableMfaHandler enableMfaHandler;
    private final VerifyMfaHandler verifyMfaHandler;

    public AuthController(RegisterUserHandler registerUserHandler,
                           VerifyEmailHandler verifyEmailHandler,
                           LoginHandler loginHandler,
                           RefreshTokenHandler refreshTokenHandler,
                           ForgotPasswordHandler forgotPasswordHandler,
                           ResetPasswordHandler resetPasswordHandler,
                           EnableMfaHandler enableMfaHandler,
                           VerifyMfaHandler verifyMfaHandler) {
        this.registerUserHandler = registerUserHandler;
        this.verifyEmailHandler = verifyEmailHandler;
        this.loginHandler = loginHandler;
        this.refreshTokenHandler = refreshTokenHandler;
        this.forgotPasswordHandler = forgotPasswordHandler;
        this.resetPasswordHandler = resetPasswordHandler;
        this.enableMfaHandler = enableMfaHandler;
        this.verifyMfaHandler = verifyMfaHandler;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@Valid @RequestBody RegisterRequest request) {
        registerUserHandler.handle(new RegisterUserCommand(request.email(), request.password()));
    }

    @PostMapping("/verify-email")
    public void verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        verifyEmailHandler.handle(new VerifyEmailCommand(request.token()));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        var result = loginHandler.handle(new LoginCommand(request.email(), request.password(), request.mfaCode()));
        if (result.mfaRequired()) {
            return ResponseEntity.status(HttpStatus.PRECONDITION_REQUIRED).body(LoginResponse.from(result));
        }
        return ResponseEntity.ok(LoginResponse.from(result));
    }

    @PostMapping("/refresh")
    public TokenPairResponse refresh(@Valid @RequestBody RefreshRequest request) {
        var pair = refreshTokenHandler.handle(new RefreshTokenCommand(request.refreshToken()));
        return TokenPairResponse.from(pair);
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        forgotPasswordHandler.handle(new ForgotPasswordCommand(request.email()));
    }

    @PostMapping("/reset-password")
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        resetPasswordHandler.handle(new ResetPasswordCommand(request.token(), request.newPassword()));
    }

    @PostMapping("/mfa/enable")
    public MfaEnrollmentResponse enableMfa(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return MfaEnrollmentResponse.from(enableMfaHandler.handle(new EnableMfaCommand(userId)));
    }

    @PostMapping("/mfa/verify")
    public void verifyMfa(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody MfaVerifyRequest request) {
        UUID userId = UUID.fromString(jwt.getSubject());
        verifyMfaHandler.handle(new VerifyMfaCommand(userId, request.code()));
    }
}
