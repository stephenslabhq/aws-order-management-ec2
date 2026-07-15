package com.chamtech.orders.validation;

import com.chamtech.orders.customer.api.CustomerRequest;
import com.chamtech.orders.order.api.CreateOrderRequest;
import com.chamtech.orders.order.api.OrderItemRequest;
import com.chamtech.orders.product.api.CreateProductRequest;
import com.chamtech.orders.product.api.UpdateProductRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class RequestValidationTest {

    private static jakarta.validation.ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void rejectsEmptyOrderAtRequestBoundary() {
        CreateOrderRequest request = new CreateOrderRequest(UUID.randomUUID(), List.of());

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("items");
    }

    @Test
    void rejectsInvalidCustomerInput() {
        CustomerRequest request = new CustomerRequest("", "not-an-email", "abc");

        assertThat(validator.validate(request))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("name", "email", "phone");
    }

    @Test
    void acceptsMaximumProductPriceQuantityAndOrderLineCount() {
        BigDecimal maximumPrice = new BigDecimal("999999999999.99");
        CreateProductRequest createProduct = new CreateProductRequest("MAX-1", "Maximum", null, maximumPrice);
        UpdateProductRequest updateProduct = new UpdateProductRequest("Maximum", null, maximumPrice);
        List<OrderItemRequest> items = IntStream.range(0, 100)
                .mapToObj(index -> new OrderItemRequest(UUID.randomUUID(), 1000))
                .toList();

        assertThat(validator.validate(createProduct)).isEmpty();
        assertThat(validator.validate(updateProduct)).isEmpty();
        assertThat(validator.validate(new CreateOrderRequest(UUID.randomUUID(), items))).isEmpty();
    }

    @Test
    void rejectsProductPricesAboveTheMaximum() {
        BigDecimal excessivePrice = new BigDecimal("1000000000000.00");
        CreateProductRequest createProduct = new CreateProductRequest("MAX-2", "Excessive", null, excessivePrice);
        UpdateProductRequest updateProduct = new UpdateProductRequest("Excessive", null, excessivePrice);

        assertThat(validator.validate(createProduct))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("price");
        assertThat(validator.validate(updateProduct))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("price");
    }

    @Test
    void rejectsQuantityAndOrderLineCountAboveTheirMaximums() {
        OrderItemRequest excessiveQuantity = new OrderItemRequest(UUID.randomUUID(), 1001);
        List<OrderItemRequest> excessiveItems = IntStream.range(0, 101)
                .mapToObj(index -> new OrderItemRequest(UUID.randomUUID(), 1))
                .toList();

        assertThat(validator.validate(excessiveQuantity))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("quantity");
        assertThat(validator.validate(new CreateOrderRequest(UUID.randomUUID(), excessiveItems)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .contains("items");
    }
}
