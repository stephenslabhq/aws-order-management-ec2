package com.chamtech.orders.shared.domain;

import java.math.BigDecimal;

public final class MonetaryLimits {

    public static final String MAX_PRODUCT_PRICE_VALUE = "999999999999.99";
    public static final int MAX_PRODUCT_PRICE_INTEGER_DIGITS = 12;
    public static final BigDecimal MIN_PRODUCT_PRICE = new BigDecimal("0.01");
    public static final BigDecimal MAX_PRODUCT_PRICE = new BigDecimal(MAX_PRODUCT_PRICE_VALUE);
    public static final BigDecimal NUMERIC_19_2_MAX = new BigDecimal("99999999999999999.99");

    private MonetaryLimits() {
    }
}
