package com.softcode.backend.auth;

import java.time.Instant;
import java.util.UUID;

import com.softcode.backend.model.User;

public record UserSummary(
        UUID userId,
        String name,
        String email,
        String role,
        Instant createdAt) {

    public static UserSummary from(User user) {
        return new UserSummary(
                user.getUserId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt());
    }
}
