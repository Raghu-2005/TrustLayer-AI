package com.atvp.user.application;

public record UpdateProfileRequestData(String displayName, String timezone, String preferredLocale, boolean darkModeEnabled) {
}
