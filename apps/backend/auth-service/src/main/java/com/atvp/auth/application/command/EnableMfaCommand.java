package com.atvp.auth.application.command;

import java.util.UUID;

public record EnableMfaCommand(UUID userId) {
}
