package com.ecommerce.order.repository;

import com.ecommerce.order.model.Order;
import com.ecommerce.order.model.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // Find all orders by status
    List<Order> findByStatus(OrderStatus status);

    // Find all orders by customer
    List<Order> findByCustomerId(String customerId);

    // Find orders by customer and status
    List<Order> findByCustomerIdAndStatus(String customerId, OrderStatus status);

    // Count orders by status
    long countByStatus(OrderStatus status);

    // Bulk update PENDING → PROCESSING (used by the scheduler)
    @Modifying
    @Query("UPDATE Order o SET o.status = :newStatus, o.updatedAt = :now " +
           "WHERE o.status = :currentStatus")
    int bulkUpdateStatus(
        @Param("currentStatus") OrderStatus currentStatus,
        @Param("newStatus") OrderStatus newStatus,
        @Param("now") LocalDateTime now
    );

}
