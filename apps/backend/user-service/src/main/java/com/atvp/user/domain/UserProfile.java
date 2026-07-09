package com.atvp.user.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Profile data owned by user-service. Deliberately does NOT own
 * authentication concerns (password, MFA, tokens) — those live in
 * auth-service. The id here is the same UUID as auth-service's User.id;
 * the two services never share a database, only that convention (see
 * HLD.md service responsibility matrix).
 */
public class UserProfile {

    private final UUID userId;
    private String displayName;
    private String timezone;
    private String preferredLocale;
    private boolean darkModeEnabled;
    private final Instant createdAt;
    private Instant updatedAt;

    private UserProfile(UUID userId, String displayName, String timezone, String preferredLocale,
                         boolean darkModeEnabled, Instant createdAt, Instant updatedAt) {
        this.userId = userId;
        this.displayName = displayName;
        this.timezone = timezone;
        this.preferredLocale = preferredLocale;
        this.darkModeEnabled = darkModeEnabled;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static UserProfile createDefault(UUID userId, String displayName, Instant now) {
        return new UserProfile(userId, displayName, "UTC", "en-US", false, now, now);
    }

    public static UserProfile reconstitute(UUID userId, String displayName, String timezone,
                                            String preferredLocale, boolean darkModeEnabled,
                                            Instant createdAt, Instant updatedAt) {
        return new UserProfile(userId, displayName, timezone, preferredLocale, darkModeEnabled, createdAt, updatedAt);
    }

    public void update(String displayName, String timezone, String preferredLocale,
                        boolean darkModeEnabled, Instant now) {
        if (displayName != null && !displayName.isBlank()) {
            this.displayName = displayName;
        }
        if (timezone != null && !timezone.isBlank()) {
            this.timezone = timezone;
        }
        if (preferredLocale != null && !preferredLocale.isBlank()) {
            this.preferredLocale = preferredLocale;
        }
        this.darkModeEnabled = darkModeEnabled;
        this.updatedAt = now;
    }

    public UUID userId() { return userId; }
    public String displayName() { return displayName; }
    public String timezone() { return timezone; }
    public String preferredLocale() { return preferredLocale; }
    public boolean darkModeEnabled() { return darkModeEnabled; }
    public Instant createdAt() { return createdAt; }
    public Instant updatedAt() { return updatedAt; }
}
