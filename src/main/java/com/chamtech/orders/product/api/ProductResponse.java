package com.chamtech.orders.product.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String sku,
        String name,
        String description,
        BigDecimal price,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}

