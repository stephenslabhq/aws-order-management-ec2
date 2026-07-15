package com.chamtech.orders.shared.error;

import java.time.OffsetDateTime;
import java.util.Map;

public record ApiError(
        String code,
        String message,
        OffsetDateTime timestamp,
        String path,
        String correlationId,
        Map<String, String> fieldErrors
) {
}

