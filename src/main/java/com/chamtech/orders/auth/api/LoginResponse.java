package com.chamtech.orders.auth.api;

import com.chamtech.orders.user.domain.UserRole;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        String username,
        UserRole role
) {
}

