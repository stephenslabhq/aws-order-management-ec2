package com.chamtech.orders.order.application;

import com.chamtech.orders.customer.persistence.CustomerEntity;
import com.chamtech.orders.customer.persistence.CustomerRepository;
import com.chamtech.orders.order.api.CreateOrderRequest;
import com.chamtech.orders.order.api.OrderItemRequest;
import com.chamtech.orders.order.api.OrderItemResponse;
import com.chamtech.orders.order.api.OrderResponse;
import com.chamtech.orders.order.domain.OrderLimits;
import com.chamtech.orders.order.domain.OrderStatus;
import com.chamtech.orders.order.persistence.OrderEntity;
import com.chamtech.orders.order.persistence.OrderItemEntity;
import com.chamtech.orders.order.persistence.OrderRepository;
import com.chamtech.orders.product.persistence.ProductEntity;
import com.chamtech.orders.product.persistence.ProductRepository;
import com.chamtech.orders.shared.api.PageResponse;
import com.chamtech.orders.shared.error.BusinessRuleException;
import com.chamtech.orders.shared.error.ResourceNotFoundException;
import com.chamtech.orders.user.persistence.UserEntity;
import com.chamtech.orders.user.persistence.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public OrderService(
            OrderRepository orderRepository,
            CustomerRepository customerRepository,
            ProductRepository productRepository,
            UserRepository userRepository
    ) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request, String operatorUsername) {
        if (request.items() == null || request.items().isEmpty()) {
            throw new BusinessRuleException("ORDER_REQUIRES_ITEMS", "An order must contain at least one item");
        }
        if (request.items().size() > OrderLimits.MAX_ITEMS) {
            throw new BusinessRuleException(
                    "ORDER_ITEM_LIMIT_EXCEEDED",
                    "An order must contain at most 100 items"
            );
        }

        CustomerEntity customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("CUSTOMER_NOT_FOUND", "Customer was not found"));
        if (!customer.isActive()) {
            throw new BusinessRuleException("CUSTOMER_INACTIVE", "Orders cannot be created for an inactive customer");
        }

        UserEntity operator = userRepository.findByUsernameIgnoreCase(operatorUsername)
                .filter(UserEntity::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "Authenticated user was not found"));

        OrderEntity order = new OrderEntity(customer, operator);
        for (OrderItemRequest itemRequest : request.items()) {
            ProductEntity product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "PRODUCT_NOT_FOUND",
                            "Product " + itemRequest.productId() + " was not found"
                    ));
            if (!product.isActive()) {
                throw new BusinessRuleException(
                        "PRODUCT_INACTIVE",
                        "Product " + product.getSku() + " is inactive"
                );
            }
            order.addItem(product, itemRequest.quantity());
        }
        return toResponse(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse get(UUID id) {
        return toResponse(findDetailed(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> list(OrderStatus status, UUID customerId, Pageable pageable) {
        Page<OrderResponse> page = orderRepository.search(status, customerId, pageable).map(this::toResponse);
        return PageResponse.from(page);
    }

    @Transactional
    public OrderResponse changeStatus(UUID id, OrderStatus target) {
        OrderEntity order = findDetailed(id);
        if (!order.getStatus().canTransitionTo(target)) {
            throw new BusinessRuleException(
                    "INVALID_ORDER_STATUS_TRANSITION",
                    "Order cannot transition from " + order.getStatus() + " to " + target
            );
        }
        order.changeStatus(target);
        return toResponse(order);
    }

    private OrderEntity findDetailed(UUID id) {
        return orderRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ORDER_NOT_FOUND", "Order was not found"));
    }

    private OrderResponse toResponse(OrderEntity order) {
        List<OrderItemResponse> items = order.getItems().stream().map(this::toItemResponse).toList();
        return new OrderResponse(
                order.getId(),
                order.getCustomer().getId(),
                order.getCustomer().getName(),
                order.getCreatedBy().getUsername(),
                order.getStatus(),
                order.getTotal(),
                items,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }

    private OrderItemResponse toItemResponse(OrderItemEntity item) {
        return new OrderItemResponse(
                item.getId(),
                item.getProduct().getId(),
                item.getProductSku(),
                item.getProductName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getSubtotal()
        );
    }
}
