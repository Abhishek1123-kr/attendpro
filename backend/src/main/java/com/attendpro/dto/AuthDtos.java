package com.attendpro.dto;

import com.attendpro.entity.Enums.Role;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
        @NotBlank(message = "Username or email is required") String usernameOrEmail,
        @NotBlank(message = "Password is required") String password,
        String deviceInfo
    ) {}

    public record RefreshRequest(
        @NotBlank(message = "Refresh token is required") String refreshToken,
        String deviceInfo
    ) {}

    public record LogoutRequest(String refreshToken) {}

    public record UserSummary(
        Long id,
        Long institutionId,
        String institutionName,
        String username,
        String email,
        String fullName,
        String phone,
        Role role,
        boolean active,
        Long studentId,
        Long facultyId,
        Long assignedClassId,
        String assignedClassName,
        Instant lastLoginAt
    ) {}

    public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        UserSummary user
    ) {}
}
