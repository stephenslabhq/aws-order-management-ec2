package com.chamtech.orders.order.persistence;

import com.chamtech.orders.customer.persistence.CustomerEntity;
import com.chamtech.orders.product.persistence.ProductEntity;
import com.chamtech.orders.user.domain.UserRole;
import com.chamtech.orders.user.persistence.UserEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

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
}

