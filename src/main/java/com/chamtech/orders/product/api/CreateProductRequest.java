package com.chamtech.orders.product.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateProductRequest(
        @NotBlank(message = "sku is required")
        @Size(max = 50, message = "sku must not exceed 50 characters")
        @Pattern(regexp = "[A-Za-z0-9_-]+", message = "sku contains invalid characters")
        String sku,

        @NotBlank(message = "name is required")
        @Size(max = 120, message = "name must not exceed 120 characters")
        String name,

        @Size(max = 500, message = "description must not exceed 500 characters")
        String description,

        @NotNull(message = "price is required")
        @DecimalMin(value = "0.01", message = "price must be greater than zero")
        @Digits(integer = 17, fraction = 2, message = "price must contain at most two decimal places")
        BigDecimal price
) {
}

