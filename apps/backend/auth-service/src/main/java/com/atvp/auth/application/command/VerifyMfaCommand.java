package com.atvp.auth.application.command;

import java.util.UUID;

public record VerifyMfaCommand(UUID userId, String code) {
}
