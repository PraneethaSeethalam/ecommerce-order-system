package com.ecommerce.order.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Base exception for all Order-related business errors.
 */
@Getter
public class OrderException extends RuntimeException {

    private final HttpStatus httpStatus;
    private final String errorCode;

    public OrderException(String message, HttpStatus httpStatus, String errorCode) {
        super(message);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
    }

}
