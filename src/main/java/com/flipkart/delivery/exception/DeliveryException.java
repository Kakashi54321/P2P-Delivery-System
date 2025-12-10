package com.flipkart.delivery.exception;

/**
 * Base exception for delivery system
 */
public class DeliveryException extends RuntimeException {
    public DeliveryException(String message) {
        super(message);
    }

    public DeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}

