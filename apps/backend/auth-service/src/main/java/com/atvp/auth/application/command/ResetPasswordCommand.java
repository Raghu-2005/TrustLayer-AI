package com.atvp.auth.application.command;

public record ResetPasswordCommand(String rawToken, String newPassword) {
}
