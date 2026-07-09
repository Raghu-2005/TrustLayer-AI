package com.atvp.auth.application.command;

public record RegisterUserCommand(String email, String rawPassword) {
}
