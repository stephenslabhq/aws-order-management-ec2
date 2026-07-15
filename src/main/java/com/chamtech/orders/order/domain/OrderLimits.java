package com.chamtech.orders.order.domain;

import com.chamtech.orders.shared.domain.MonetaryLimits;

import java.math.BigDecimal;

public final class OrderLimits {

    public static final int MAX_ITEMS = 100;
    public static final int MAX_QUANTITY = 1000;
    public static final BigDecimal MAX_SUBTOTAL = MonetaryLimits.MAX_PRODUCT_PRICE
            .multiply(BigDecimal.valueOf(MAX_QUANTITY));
    public static final BigDecimal MAX_TOTAL = MAX_SUBTOTAL.multiply(BigDecimal.valueOf(MAX_ITEMS));

    private OrderLimits() {
    }
}
