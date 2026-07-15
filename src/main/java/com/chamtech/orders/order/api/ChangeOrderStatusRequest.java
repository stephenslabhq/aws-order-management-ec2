package com.chamtech.orders.order.api;

import com.chamtech.orders.order.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeOrderStatusRequest(
        @NotNull(message = "status is required") OrderStatus status
) {
}

