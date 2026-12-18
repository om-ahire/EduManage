package com.edumanage.dto;

import com.edumanage.domain.Role;
import com.edumanage.domain.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class UserDtos {
    private UserDtos() {
    }

    public record CreateUserRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 120)
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Must be a valid email")
            @Size(max = 160)
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
            String password,

            @NotNull(message = "Role is required")
            Role role,

            @Size(max = 30)
            String phone,

            @Size(max = 160)
            String specialization,

            @Size(max = 40)
            String enrollmentNumber
    ) {
    }

    public record UpdateUserRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 120)
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Must be a valid email")
            @Size(max = 160)
            String email,

            @Size(min = 6, max = 100, message = "Password must be at least 6 characters when provided")
            String password,

            @Size(max = 30)
            String phone,

            @Size(max = 160)
            String specialization,

            @Size(max = 40)
            String enrollmentNumber,

            Boolean active
    ) {
    }

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            Role role,
            String phone,
            String specialization,
            String enrollmentNumber,
            boolean active,
            LocalDateTime createdAt
    ) {
        public static UserResponse from(User user) {
            return new UserResponse(
                    user.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getRole(),
                    user.getPhone(),
                    user.getSpecialization(),
                    user.getEnrollmentNumber(),
                    user.isActive(),
                    user.getCreatedAt()
            );
        }
    }
}
