package com.softcode.backend.auth;

import java.util.UUID;

import com.softcode.backend.model.User;

public record UserSummary(
        UUID id,
        String name,
        String email,
        String role) {

    public static UserSummary from(User user) {
        return new UserSummary(
                user.getUserId(),
                user.getName(),
                user.getEmail(),
                user.getRole());
    }
}
