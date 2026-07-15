package com.chamtech.orders.order.application;

import com.chamtech.orders.customer.persistence.CustomerEntity;
import com.chamtech.orders.customer.persistence.CustomerRepository;
import com.chamtech.orders.order.api.CreateOrderRequest;
import com.chamtech.orders.order.api.OrderItemRequest;
import com.chamtech.orders.order.api.OrderResponse;
import com.chamtech.orders.order.domain.OrderStatus;
import com.chamtech.orders.order.persistence.OrderEntity;
import com.chamtech.orders.order.persistence.OrderRepository;
import com.chamtech.orders.product.persistence.ProductEntity;
import com.chamtech.orders.product.persistence.ProductRepository;
import com.chamtech.orders.shared.error.BusinessRuleException;
import com.chamtech.orders.shared.error.ResourceNotFoundException;
import com.chamtech.orders.user.domain.UserRole;
import com.chamtech.orders.user.persistence.UserEntity;
import com.chamtech.orders.user.persistence.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private UserRepository userRepository;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, customerRepository, productRepository, userRepository);
    }

    @Test
    void createsValidOrderAndCalculatesTotalOnServer() {
        UUID customerId = UUID.randomUUID();
        UUID firstProductId = UUID.randomUUID();
        UUID secondProductId = UUID.randomUUID();
        CustomerEntity customer = activeCustomer();
        UserEntity operator = activeOperator();
        ProductEntity first = new ProductEntity("SYN-1", "Synthetic One", null, new BigDecimal("12.50"));
        ProductEntity second = new ProductEntity("SYN-2", "Synthetic Two", null, new BigDecimal("5.25"));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(userRepository.findByUsernameIgnoreCase("operator")).thenReturn(Optional.of(operator));
        when(productRepository.findById(firstProductId)).thenReturn(Optional.of(first));
        when(productRepository.findById(secondProductId)).thenReturn(Optional.of(second));
        when(orderRepository.save(org.mockito.ArgumentMatchers.any(OrderEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.create(
                new CreateOrderRequest(customerId, List.of(
                        new OrderItemRequest(firstProductId, 2),
                        new OrderItemRequest(secondProductId, 3)
                )),
                "operator"
        );

        assertThat(response.total()).isEqualByComparingTo("40.75");
        assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.items()).hasSize(2);
        ArgumentCaptor<OrderEntity> captor = ArgumentCaptor.forClass(OrderEntity.class);
        verify(orderRepository).save(captor.capture());
        assertThat(captor.getValue().getTotal()).isEqualByComparingTo("40.75");
    }

    @Test
    void rejectsOrderWithoutItems() {
        CreateOrderRequest request = new CreateOrderRequest(UUID.randomUUID(), List.of());

        assertThatThrownBy(() -> orderService.create(request, "operator"))
                .isInstanceOfSatisfying(BusinessRuleException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("ORDER_REQUIRES_ITEMS")
                );
        verify(orderRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsMoreThanOneHundredItemsBeforeRepositoryAccess() {
        List<OrderItemRequest> items = IntStream.range(0, 101)
                .mapToObj(index -> new OrderItemRequest(UUID.randomUUID(), 1))
                .toList();

        assertThatThrownBy(() -> orderService.create(
                new CreateOrderRequest(UUID.randomUUID(), items),
                "operator"
        )).isInstanceOfSatisfying(BusinessRuleException.class, exception ->
                assertThat(exception.getCode()).isEqualTo("ORDER_ITEM_LIMIT_EXCEEDED")
        );
        verify(orderRepository, never()).save(org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(customerRepository, productRepository, userRepository);
    }

    @Test
    void rejectsUnknownProduct() {
        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(activeCustomer()));
        when(userRepository.findByUsernameIgnoreCase("operator")).thenReturn(Optional.of(activeOperator()));
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.create(
                new CreateOrderRequest(customerId, List.of(new OrderItemRequest(productId, 1))),
                "operator"
        )).isInstanceOfSatisfying(ResourceNotFoundException.class, exception ->
                assertThat(exception.getCode()).isEqualTo("PRODUCT_NOT_FOUND")
        );
    }

    @Test
    void rejectsInactiveProduct() {
        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        ProductEntity product = new ProductEntity("SYN-X", "Inactive Synthetic", null, new BigDecimal("8.00"));
        product.deactivate();
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(activeCustomer()));
        when(userRepository.findByUsernameIgnoreCase("operator")).thenReturn(Optional.of(activeOperator()));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> orderService.create(
                new CreateOrderRequest(customerId, List.of(new OrderItemRequest(productId, 1))),
                "operator"
        )).isInstanceOfSatisfying(BusinessRuleException.class, exception ->
                assertThat(exception.getCode()).isEqualTo("PRODUCT_INACTIVE")
        );
    }

    @Test
    void rejectsTransitionFromTerminalStatus() {
        OrderEntity order = new OrderEntity(activeCustomer(), activeOperator());
        order.addItem(new ProductEntity("SYN-1", "Synthetic", null, new BigDecimal("10.00")), 1);
        order.changeStatus(OrderStatus.CONFIRMED);
        UUID orderId = UUID.randomUUID();
        when(orderRepository.findDetailedById(orderId)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.changeStatus(orderId, OrderStatus.CANCELLED))
                .isInstanceOfSatisfying(BusinessRuleException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("INVALID_ORDER_STATUS_TRANSITION")
                );
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
    }

    private CustomerEntity activeCustomer() {
        return new CustomerEntity("Synthetic Customer", "customer@example.test", null);
    }

    private UserEntity activeOperator() {
        return new UserEntity("operator", "encoded", UserRole.OPERATOR);
    }
}
