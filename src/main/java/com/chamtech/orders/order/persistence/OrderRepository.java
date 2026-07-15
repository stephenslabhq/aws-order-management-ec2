package com.chamtech.orders.order.persistence;

import com.chamtech.orders.order.domain.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {

    @Query("""
            select distinct o from OrderEntity o
            left join fetch o.items
            left join fetch o.customer
            left join fetch o.createdBy
            where o.id = :id
            """)
    Optional<OrderEntity> findDetailedById(@Param("id") UUID id);

    @Query(
            value = """
                    select o from OrderEntity o
                    where (:status is null or o.status = :status)
                      and (:customerId is null or o.customer.id = :customerId)
                    """,
            countQuery = """
                    select count(o) from OrderEntity o
                    where (:status is null or o.status = :status)
                      and (:customerId is null or o.customer.id = :customerId)
                    """
    )
    Page<OrderEntity> search(
            @Param("status") OrderStatus status,
            @Param("customerId") UUID customerId,
            Pageable pageable
    );
}

