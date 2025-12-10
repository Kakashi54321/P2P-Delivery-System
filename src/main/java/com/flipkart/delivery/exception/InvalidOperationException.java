package com.flipkart.delivery.exception;

/**
 * Exception thrown when an invalid operation is attempted
 */
public class InvalidOperationException extends DeliveryException {
    public InvalidOperationException(String message) {
        super(message);
    }
}

