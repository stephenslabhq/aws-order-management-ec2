package com.chamtech.orders.user.api;

import com.chamtech.orders.user.domain.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank(message = "username is required")
        @Size(min = 3, max = 80, message = "username must contain between 3 and 80 characters")
        @Pattern(regexp = "[A-Za-z0-9._-]+", message = "username contains invalid characters")
        String username,

        @NotBlank(message = "password is required")
        @Size(min = 12, max = 72, message = "password must contain between 12 and 72 characters")
        String password,

        @NotNull(message = "role is required")
        UserRole role
) {
}

