package com.atvp.user.interfaces.rest.dto;

import com.atvp.user.domain.UserProfile;

public record ProfileResponse(String userId, String displayName, String timezone,
                               String preferredLocale, boolean darkModeEnabled) {
    public static ProfileResponse from(UserProfile profile) {
        return new ProfileResponse(profile.userId().toString(), profile.displayName(),
                profile.timezone(), profile.preferredLocale(), profile.darkModeEnabled());
    }
}
