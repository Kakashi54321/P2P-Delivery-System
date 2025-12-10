package com.flipkart.delivery.service;

import com.flipkart.delivery.exception.InvalidOperationException;
import com.flipkart.delivery.model.Driver;
import com.flipkart.delivery.model.Order;
import com.flipkart.delivery.model.OrderStatus;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for managing driver ratings
 * Thread-safe using ConcurrentHashMap
 */
public class RatingService {
    // Track which orders have been rated to prevent duplicate ratings
    private final Map<String, Boolean> ratedOrders;

    public RatingService() {
        this.ratedOrders = new ConcurrentHashMap<>();
    }

    /**
     * Rate a driver for a completed order
     * @param order The completed order
     * @param rating Rating value (1.0 to 5.0)
     * @throws InvalidOperationException if order is not delivered or already rated
     */
    public void rateDriver(Order order, double rating) {
        if (order == null) {
            throw new InvalidOperationException("Order cannot be null");
        }

        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new InvalidOperationException(
                "Can only rate driver for delivered orders. Current status: " + order.getStatus()
            );
        }

        Driver driver = order.getAssignedDriver();
        if (driver == null) {
            throw new InvalidOperationException("No driver assigned to this order");
        }

        if (rating < 1.0 || rating > 5.0) {
            throw new InvalidOperationException("Rating must be between 1.0 and 5.0");
        }

        // Check if already rated
        if (ratedOrders.putIfAbsent(order.getId(), true) != null) {
            throw new InvalidOperationException("Order has already been rated");
        }

        // Add rating to driver
        driver.addRating(rating);
        
        System.out.println(String.format("[RATING] Order %s rated %.1f stars for driver %s. New average: %.2f", 
            order.getId(), rating, driver.getName(), driver.getAverageRating()));
    }

    /**
     * Check if an order has been rated
     */
    public boolean isOrderRated(String orderId) {
        return ratedOrders.containsKey(orderId);
    }
}

