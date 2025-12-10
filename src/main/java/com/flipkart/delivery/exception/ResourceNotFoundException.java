package com.flipkart.delivery.exception;

/**
 * Exception thrown when a requested resource is not found
 */
public class ResourceNotFoundException extends DeliveryException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}

