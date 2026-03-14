package com.ecommerce.order.exception;

import org.springframework.http.HttpStatus;

public class InvalidOrderStatusException extends OrderException {
    public InvalidOrderStatusException(String message) {
        super(message, HttpStatus.BAD_REQUEST, "INVALID_STATUS_TRANSITION");
    }
}
