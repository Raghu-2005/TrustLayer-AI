package com.atvp.verification.application.command;

import java.util.UUID;

public record SubmitVerificationCommand(UUID ownerId, UUID orgId, String text, String sourceModel) {
}
