package com.chamtech.orders.order.persistence;

import com.chamtech.orders.customer.persistence.CustomerEntity;
import com.chamtech.orders.product.persistence.ProductEntity;
import com.chamtech.orders.shared.error.BusinessRuleException;
import com.chamtech.orders.user.domain.UserRole;
import com.chamtech.orders.user.persistence.UserEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderEntityTest {

    @Test
    void calculatesTotalFromCurrentProductPricesAndQuantities() {
        CustomerEntity customer = new CustomerEntity("Synthetic Customer", "customer@example.test", null);
        UserEntity operator = new UserEntity("operator", "encoded", UserRole.OPERATOR);
        ProductEntity firstProduct = new ProductEntity("SYN-1", "Synthetic One", null, new BigDecimal("12.50"));
        ProductEntity secondProduct = new ProductEntity("SYN-2", "Synthetic Two", null, new BigDecimal("5.25"));
        OrderEntity order = new OrderEntity(customer, operator);

        order.addItem(firstProduct, 2);
        order.addItem(secondProduct, 3);

        assertThat(order.getTotal()).isEqualByComparingTo("40.75");
        assertThat(order.getItems()).hasSize(2);
        assertThat(order.getItems().getFirst().getUnitPrice()).isEqualByComparingTo("12.50");
        assertThat(order.getItems().getFirst().getSubtotal()).isEqualByComparingTo("25.00");
    }

    @Test
    void acceptsTheoreticalMaximumTotalWithinNumeric19Scale2() {
        ProductEntity product = new ProductEntity(
                "MAX-1",
                "Maximum",
                null,
                new BigDecimal("999999999999.99")
        );
        OrderEntity order = new OrderEntity(activeCustomer(), activeOperator());

        for (int line = 0; line < 100; line++) {
            order.addItem(product, 1000);
        }

        assertThat(order.getTotal()).isEqualByComparingTo("99999999999999000.00");
        assertThat(order.getTotal().precision()).isEqualTo(19);
        assertThat(order.getTotal().scale()).isEqualTo(2);
    }

    @Test
    void rejectsInvalidMonetaryAndOrderBoundariesBeforePersistence() {
        ProductEntity product = new ProductEntity("MAX-2", "Maximum", null, new BigDecimal("10.00"));
        OrderEntity order = new OrderEntity(activeCustomer(), activeOperator());

        assertThatThrownBy(() -> order.addItem(product, 1001))
                .isInstanceOfSatisfying(BusinessRuleException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("ORDER_ITEM_QUANTITY_OUT_OF_RANGE")
                );
        assertThatThrownBy(() -> new ProductEntity(
                "MAX-3",
                "Excessive",
                null,
                new BigDecimal("1000000000000.00")
        )).isInstanceOfSatisfying(BusinessRuleException.class, exception ->
                assertThat(exception.getCode()).isEqualTo("PRODUCT_PRICE_OUT_OF_RANGE")
        );

        for (int line = 0; line < 100; line++) {
            order.addItem(product, 1);
        }
        assertThatThrownBy(() -> order.addItem(product, 1))
                .isInstanceOfSatisfying(BusinessRuleException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("ORDER_ITEM_LIMIT_EXCEEDED")
                );
    }

    private CustomerEntity activeCustomer() {
        return new CustomerEntity("Synthetic Customer", "customer@example.test", null);
    }

    private UserEntity activeOperator() {
        return new UserEntity("operator", "encoded", UserRole.OPERATOR);
    }
}
