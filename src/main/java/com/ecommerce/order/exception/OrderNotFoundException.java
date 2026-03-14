package com.ecommerce.order.exception;

import org.springframework.http.HttpStatus;

public class OrderNotFoundException extends OrderException {
    public OrderNotFoundException(Long orderId) {
        super("Order not found with ID: " + orderId,
              HttpStatus.NOT_FOUND,
              "ORDER_NOT_FOUND");
    }
}
