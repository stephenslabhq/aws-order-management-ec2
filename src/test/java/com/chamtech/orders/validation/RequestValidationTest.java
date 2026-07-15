package com.chamtech.orders.validation;

import com.chamtech.orders.customer.api.CustomerRequest;
import com.chamtech.orders.order.api.CreateOrderRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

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
}

