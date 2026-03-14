package com.ecommerce.order.service;

import com.ecommerce.order.dto.*;
import com.ecommerce.order.exception.*;
import com.ecommerce.order.model.Order;
import com.ecommerce.order.model.OrderItem;
import com.ecommerce.order.model.OrderStatus;
import com.ecommerce.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Core business logic for the Order Processing System.
 *
 * Valid status transitions:
 *   PENDING     → PROCESSING | CANCELLED
 *   PROCESSING  → SHIPPED
 *   SHIPPED     → DELIVERED
 *   DELIVERED   → (terminal)
 *   CANCELLED   → (terminal)
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class OrderService {

    // Defines which statuses can transition to which next statuses
    private static final Map<OrderStatus, List<OrderStatus>> VALID_TRANSITIONS = Map.of(
        OrderStatus.PENDING,    List.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
        OrderStatus.PROCESSING, List.of(OrderStatus.SHIPPED),
        OrderStatus.SHIPPED,    List.of(OrderStatus.DELIVERED)
    );

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;

    // ─── Create ───────────────────────────────────────────────────────────────

    /**
     * Places a new order. All items are persisted along with a computed total.
     */
    public OrderResponse createOrder(CreateOrderRequest request) {
        log.info("Creating order for customer: {}", request.getCustomerId());

        Order order = Order.builder()
                .customerId(request.getCustomerId())
                .customerName(request.getCustomerName())
                .customerEmail(request.getCustomerEmail())
                .shippingAddress(request.getShippingAddress())
                .comments(request.getComments())
                .status(OrderStatus.PENDING)
                .build();

        // Add each item to the order (also recalculates total via Order#addItem)
        request.getItems().forEach(itemRequest -> {
            OrderItem item = OrderItem.builder()
                    .productId(itemRequest.getProductId())
                    .productName(itemRequest.getProductName())
                    .quantity(itemRequest.getQuantity())
                    .unitPrice(itemRequest.getUnitPrice())
                    .build();
            order.addItem(item);
        });

        Order saved = orderRepository.save(order);
        log.info("Order #{} created successfully with {} items, total: {}",
                 saved.getId(), saved.getItems().size(), saved.getTotalAmount());

        return orderMapper.toOrderResponse(saved);
    }

    // ─── Read ─────────────────────────────────────────────────────────────────

    /**
     * Fetches a single order by ID, including all its items.
     */
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId) {
        Order order = findOrThrow(orderId);
        return orderMapper.toOrderResponse(order);
    }

    /**
     * Returns all orders, optionally filtered by status.
     */
    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> getAllOrders(OrderStatus status) {
        List<Order> orders = (status != null)
                ? orderRepository.findByStatus(status)
                : orderRepository.findAll();

        log.debug("Found {} orders{}", orders.size(),
                  status != null ? " with status " + status : "");
        return orderMapper.toOrderSummaryList(orders);
    }

    // ─── Update ──────

    /**
     * Updates an order's status, enforcing valid transitions.
     */
    public OrderResponse updateOrderStatus(Long orderId, UpdateOrderStatusRequest request) {
        Order order = findOrThrow(orderId);
        OrderStatus newStatus = request.getStatus();

        validateTransition(order, newStatus);

        order.setStatus(newStatus);
        if (request.getComments() != null && !request.getComments().isBlank()) {
            order.setComments(request.getComments());
        }

        Order updated = orderRepository.save(order);
        log.info("Order #{} status updated: {} → {}", orderId, order.getStatus(), newStatus);

        return orderMapper.toOrderResponse(updated);
    }

    // ─── Cancel ───────

    /**
     * Cancels an order. Only PENDING orders may be cancelled.
     */
    public OrderResponse cancelOrder(Long orderId) {
        Order order = findOrThrow(orderId);

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new OrderCancellationException(orderId, order.getStatus().name());
        }

        order.setStatus(OrderStatus.CANCELLED);
        Order cancelled = orderRepository.save(order);
        log.info("Order #{} has been cancelled", orderId);

        return orderMapper.toOrderResponse(cancelled);
    }

    // ─── Scheduler support ───────────────────

    /**
     * Bulk-transitions all PENDING orders to PROCESSING.
     * Called by the scheduler — returns the count of updated rows.
     */
    public int promoteAllPendingToProcessing() {
        long pending = orderRepository.countByStatus(OrderStatus.PENDING);
        if (pending == 0) {
            log.debug("Scheduler: no PENDING orders to promote.");
            return 0;
        }

        int updated = orderRepository.bulkUpdateStatus(
                OrderStatus.PENDING,
                OrderStatus.PROCESSING,
                java.time.LocalDateTime.now()
        );

        log.info("Scheduler: promoted {} PENDING order(s) to PROCESSING", updated);
        return updated;
    }

    // ─── Private helpers ─────────────────

    private Order findOrThrow(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
    }

    private void validateTransition(Order order, OrderStatus newStatus) {
        List<OrderStatus> allowed = VALID_TRANSITIONS.getOrDefault(order.getStatus(), List.of());
        if (!allowed.contains(newStatus)) {
            throw new InvalidOrderStatusException(String.format(
                "Cannot transition order #%d from %s to %s. Allowed next statuses: %s",
                order.getId(), order.getStatus(), newStatus, allowed
            ));
        }
    }
}
