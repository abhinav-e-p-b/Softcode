package com.softcode.backend.auth;

public record AuthResponse(String token, UserSummary user) {
}
