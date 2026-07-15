package com.chamtech.orders.order.api;

import com.chamtech.orders.order.domain.OrderLimits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record OrderItemRequest(
        @NotNull(message = "productId is required") UUID productId,
        @NotNull(message = "quantity is required")
        @Min(value = 1, message = "quantity must be at least 1")
        @Max(value = OrderLimits.MAX_QUANTITY, message = "quantity must not exceed 1000")
        Integer quantity
) {
}
