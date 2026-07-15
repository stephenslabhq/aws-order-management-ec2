package com.chamtech.orders.customer.api;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CustomerResponse(
        UUID id,
        String name,
        String email,
        String phone,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}

