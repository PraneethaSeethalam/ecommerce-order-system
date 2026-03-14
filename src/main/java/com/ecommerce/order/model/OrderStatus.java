package com.ecommerce.order.model;

/**
 * Represents the lifecycle states of an order.
 *
 * Transitions:
 *   PENDING → PROCESSING  (via scheduled job, every 5 minutes)
 *   PROCESSING → SHIPPED  (manual update)
 *   SHIPPED → DELIVERED   (manual update)
 *   PENDING → CANCELLED   (customer cancellation - only allowed in PENDING)
 */
public enum OrderStatus {
    PENDING,
    PROCESSING,
    SHIPPED,
    DELIVERED,
    CANCELLED
}
