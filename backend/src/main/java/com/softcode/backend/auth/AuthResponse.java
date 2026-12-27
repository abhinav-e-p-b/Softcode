package com.softcode.backend.auth;

import java.time.Instant;

public record AuthResponse(String token, Instant expiresAt, UserSummary user) {
}
