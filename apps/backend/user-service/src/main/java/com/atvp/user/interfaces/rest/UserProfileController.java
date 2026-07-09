package com.atvp.user.interfaces.rest;

import com.atvp.user.application.GetOrCreateProfileHandler;
import com.atvp.user.application.UpdateProfileHandler;
import com.atvp.user.application.UpdateProfileRequestData;
import com.atvp.user.interfaces.rest.dto.ProfileResponse;
import com.atvp.user.interfaces.rest.dto.UpdateProfileRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
public class UserProfileController {

    private final GetOrCreateProfileHandler getOrCreateProfileHandler;
    private final UpdateProfileHandler updateProfileHandler;

    public UserProfileController(GetOrCreateProfileHandler getOrCreateProfileHandler,
                                  UpdateProfileHandler updateProfileHandler) {
        this.getOrCreateProfileHandler = getOrCreateProfileHandler;
        this.updateProfileHandler = updateProfileHandler;
    }

    @GetMapping("/me")
    public ProfileResponse me(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        String email = jwt.getClaimAsString("email");
        String fallbackName = email != null ? email.split("@")[0] : "user";
        return ProfileResponse.from(getOrCreateProfileHandler.handle(userId, fallbackName));
    }

    @PutMapping("/me")
    public ProfileResponse updateMe(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateProfileRequest request) {
        UUID userId = UUID.fromString(jwt.getSubject());
        // Ensure a profile exists before updating (idempotent lazy-create, see GetOrCreateProfileHandler).
        String email = jwt.getClaimAsString("email");
        getOrCreateProfileHandler.handle(userId, email != null ? email.split("@")[0] : "user");

        var updated = updateProfileHandler.handle(userId, new UpdateProfileRequestData(
                request.displayName(), request.timezone(), request.preferredLocale(), request.darkModeEnabled()));
        return ProfileResponse.from(updated);
    }
}
