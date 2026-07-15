package com.chamtech.orders.user.api;

import com.chamtech.orders.user.domain.UserRole;

import java.time.OffsetDateTime;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        UserRole role,
        boolean active,
        OffsetDateTime createdAt
) {
}

