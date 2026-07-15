package com.chamtech.orders.order.persistence;

import com.chamtech.orders.customer.persistence.CustomerEntity;
import com.chamtech.orders.order.domain.OrderLimits;
import com.chamtech.orders.order.domain.OrderStatus;
import com.chamtech.orders.product.persistence.ProductEntity;
import com.chamtech.orders.shared.domain.MonetaryLimits;
import com.chamtech.orders.shared.error.BusinessRuleException;
import com.chamtech.orders.user.persistence.UserEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "customer_orders")
public class OrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private CustomerEntity customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private UserEntity createdBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal total;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItemEntity> items = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected OrderEntity() {
    }

    public OrderEntity(CustomerEntity customer, UserEntity createdBy) {
        this.customer = customer;
        this.createdBy = createdBy;
        this.status = OrderStatus.PENDING;
        this.total = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
    }

    public void addItem(ProductEntity product, int quantity) {
        if (items.size() >= OrderLimits.MAX_ITEMS) {
            throw new BusinessRuleException(
                    "ORDER_ITEM_LIMIT_EXCEEDED",
                    "An order must contain at most 100 items"
            );
        }
        if (quantity < 1 || quantity > OrderLimits.MAX_QUANTITY) {
            throw new BusinessRuleException(
                    "ORDER_ITEM_QUANTITY_OUT_OF_RANGE",
                    "Order item quantity must be between 1 and 1000"
            );
        }
        if (product.getPrice().compareTo(MonetaryLimits.MAX_PRODUCT_PRICE) > 0) {
            throw new BusinessRuleException(
                    "PRODUCT_PRICE_OUT_OF_RANGE",
                    "Product price must not exceed 999999999999.99"
            );
        }
        OrderItemEntity item = new OrderItemEntity(this, product, quantity);
        if (item.getSubtotal().compareTo(OrderLimits.MAX_SUBTOTAL) > 0) {
            throw new BusinessRuleException(
                    "ORDER_SUBTOTAL_LIMIT_EXCEEDED",
                    "Order item subtotal exceeds the supported monetary limit"
            );
        }
        BigDecimal updatedTotal = total.add(item.getSubtotal()).setScale(2, RoundingMode.UNNECESSARY);
        if (updatedTotal.compareTo(OrderLimits.MAX_TOTAL) > 0
                || updatedTotal.compareTo(MonetaryLimits.NUMERIC_19_2_MAX) > 0) {
            throw new BusinessRuleException(
                    "ORDER_TOTAL_LIMIT_EXCEEDED",
                    "Order total exceeds the supported monetary limit"
            );
        }
        items.add(item);
        total = updatedTotal;
    }

    public void changeStatus(OrderStatus target) {
        this.status = target;
    }

    @PrePersist
    void prePersist() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public UUID getId() {
        return id;
    }

    public CustomerEntity getCustomer() {
        return customer;
    }

    public UserEntity getCreatedBy() {
        return createdBy;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public List<OrderItemEntity> getItems() {
        return Collections.unmodifiableList(items);
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
}
