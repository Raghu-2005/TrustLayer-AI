package com.atvp.user.interfaces.rest.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(max = 100) String displayName,
        @Size(max = 50) String timezone,
        @Size(max = 20) String preferredLocale,
        boolean darkModeEnabled
) {
}
