package com.chamtech.orders.order.api;

import com.chamtech.orders.order.domain.OrderLimits;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(
        @NotNull(message = "customerId is required") UUID customerId,
        @NotEmpty(message = "an order must contain at least one item")
        @Size(max = OrderLimits.MAX_ITEMS, message = "an order must contain at most 100 items")
        List<@Valid OrderItemRequest> items
) {
}
