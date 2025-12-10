package com.flipkart.delivery.model;

/**
 * Represents the lifecycle states of an order
 */
public enum OrderStatus {
    CREATED,        // Order created, waiting for assignment
    ASSIGNED,       // Order assigned to a driver
    PICKED_UP,      // Driver has picked up the order
    DELIVERED,      // Order successfully delivered
    CANCELLED       // Order cancelled by customer or system
}

