package com.chamtech.orders.api;

import com.chamtech.orders.auth.security.DatabaseUserDetailsService;
import com.chamtech.orders.auth.security.JwtAuthenticationFilter;
import com.chamtech.orders.auth.security.JwtService;
import com.chamtech.orders.auth.security.SecurityConfig;
import com.chamtech.orders.order.api.OrderController;
import com.chamtech.orders.order.api.OrderItemResponse;
import com.chamtech.orders.order.api.OrderResponse;
import com.chamtech.orders.order.application.OrderService;
import com.chamtech.orders.order.domain.OrderStatus;
import com.chamtech.orders.product.api.ProductController;
import com.chamtech.orders.product.api.ProductResponse;
import com.chamtech.orders.product.application.ProductService;
import com.chamtech.orders.shared.api.PageResponse;
import com.chamtech.orders.shared.error.GlobalExceptionHandler;
import com.chamtech.orders.shared.web.CorrelationIdFilter;
import com.chamtech.orders.shared.web.ErrorResponseWriter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {ProductController.class, OrderController.class})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        CorrelationIdFilter.class,
        ErrorResponseWriter.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class ApiSecurityAndFlowMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;
    @MockitoBean
    private OrderService orderService;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private DatabaseUserDetailsService userDetailsService;

    @Test
    @WithMockUser(username = "operator", roles = "OPERATOR")
    void allowsOperatorToConsultProductsAndPropagatesCorrelationId() throws Exception {
        when(productService.list(any())).thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, true, true));

        mockMvc.perform(get("/api/v1/products").header("X-Correlation-ID", "trace-synthetic-123"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-ID", "trace-synthetic-123"))
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @WithMockUser(username = "operator", roles = "OPERATOR")
    void deniesOperatorFromCreatingProduct() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"SYN-1","name":"Synthetic","price":19.99}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void allowsAdminToCreateProduct() throws Exception {
        UUID productId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        ProductResponse response = new ProductResponse(
                productId,
                "SYN-1",
                "Synthetic",
                null,
                new BigDecimal("19.99"),
                true,
                now,
                now
        );
        when(productService.create(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"SYN-1","name":"Synthetic","price":19.99}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(productId.toString()))
                .andExpect(jsonPath("$.price").value(19.99));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void rejectsProductPriceAboveMaximumWithSpecificValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"MAX-1","name":"Excessive","price":1000000000000.00}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.price").exists());

        verifyNoInteractions(productService);
    }

    @Test
    @WithMockUser(username = "operator", roles = "OPERATOR")
    void executesCriticalCreateOrderHttpFlow() throws Exception {
        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        OrderResponse response = new OrderResponse(
                orderId,
                customerId,
                "Synthetic Customer",
                "operator",
                OrderStatus.PENDING,
                new BigDecimal("39.98"),
                List.of(new OrderItemResponse(
                        UUID.randomUUID(),
                        productId,
                        "SYN-1",
                        "Synthetic",
                        2,
                        new BigDecimal("19.99"),
                        new BigDecimal("39.98")
                )),
                now,
                now
        );
        when(orderService.create(any(), eq("operator"))).thenReturn(response);

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "%s",
                                  "items": [{"productId": "%s", "quantity": 2}]
                                }
                                """.formatted(customerId, productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(orderId.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.total").value(39.98));

        verify(orderService).create(any(), eq("operator"));
    }

    @Test
    @WithMockUser(username = "operator", roles = "OPERATOR")
    void rejectsClientSuppliedOrderTotal() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "%s",
                                  "items": [{"productId": "%s", "quantity": 1}],
                                  "total": 0.01
                                }
                                """.formatted(UUID.randomUUID(), UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));

        verifyNoInteractions(orderService);
    }

    @Test
    void rejectsUnauthenticatedAccess() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @WithMockUser(username = "operator", roles = "OPERATOR")
    void returnsApiErrorForUnknownRoute() throws Exception {
        mockMvc.perform(get("/api/v1/does-not-exist")
                        .header("X-Correlation-ID", "trace-route-404"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("X-Correlation-ID", "trace-route-404"))
                .andExpect(jsonPath("$.code").value("ROUTE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("The requested route was not found"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/does-not-exist"))
                .andExpect(jsonPath("$.correlationId").value("trace-route-404"))
                .andExpect(jsonPath("$.fieldErrors").isMap());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void returnsApiErrorForUnsupportedMethod() throws Exception {
        mockMvc.perform(put("/api/v1/products")
                        .header("X-Correlation-ID", "trace-method-405")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("X-Correlation-ID", "trace-method-405"))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.message").value("The HTTP method is not supported for this route"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/products"))
                .andExpect(jsonPath("$.correlationId").value("trace-method-405"))
                .andExpect(jsonPath("$.fieldErrors").isMap());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void returnsApiErrorForUnsupportedContentType() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .header("X-Correlation-ID", "trace-media-415")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("not-json"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(header().string("X-Correlation-ID", "trace-media-415"))
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"))
                .andExpect(jsonPath("$.message").value("The request Content-Type is not supported"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/products"))
                .andExpect(jsonPath("$.correlationId").value("trace-media-415"))
                .andExpect(jsonPath("$.fieldErrors").isMap());
    }
}
