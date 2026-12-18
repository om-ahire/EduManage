package com.edumanage.dto;

import com.edumanage.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Must be a valid email address")
            String email,

            @NotBlank(message = "Password is required")
            String password
    ) {
    }

    public record AuthUser(
            Long id,
            String fullName,
            String email,
            Role role,
            String phone,
            String specialization,
            String enrollmentNumber
    ) {
    }

    public record AuthResponse(
            String token,
            AuthUser user
    ) {
    }
}
