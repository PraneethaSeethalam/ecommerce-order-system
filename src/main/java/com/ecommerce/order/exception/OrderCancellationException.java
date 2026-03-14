package com.ecommerce.order.exception;

import org.springframework.http.HttpStatus;

public class OrderCancellationException extends OrderException {
    public OrderCancellationException(Long orderId, String currentStatus) {
        super(String.format(
                "Cannot cancel order #%d — only PENDING orders can be cancelled. Current status: %s",
                orderId, currentStatus),
              HttpStatus.CONFLICT,
              "ORDER_CANCELLATION_NOT_ALLOWED");
    }
}
