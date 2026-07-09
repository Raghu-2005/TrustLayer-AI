package com.atvp.auth.application.command;

public record LoginCommand(String email, String rawPassword, String mfaCode) {
}
