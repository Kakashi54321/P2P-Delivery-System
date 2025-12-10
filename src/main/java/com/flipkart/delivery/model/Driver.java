package com.flipkart.delivery.model;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Represents a driver in the delivery system
 * Thread-safe using atomic operations and synchronization
 */
public class Driver {
    private final String id;
    private final String name;
    
    // Thread-safe fields using atomic types
    private final AtomicReference<DriverStatus> status;
    private final AtomicReference<String> currentOrderId;
    
    // Statistics for bonus features
    private final AtomicInteger totalDeliveries;
    private volatile double averageRating;  // volatile for visibility across threads
    private final AtomicInteger totalRatings;
    private volatile double totalRatingSum;

    public Driver(String id, String name) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Driver ID cannot be null or empty");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Driver name cannot be null or empty");
        }
        this.id = id;
        this.name = name;
        this.status = new AtomicReference<>(DriverStatus.AVAILABLE);
        this.currentOrderId = new AtomicReference<>(null);
        this.totalDeliveries = new AtomicInteger(0);
        this.averageRating = 0.0;
        this.totalRatings = new AtomicInteger(0);
        this.totalRatingSum = 0.0;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public DriverStatus getStatus() {
        return status.get();
    }

    public String getCurrentOrderId() {
        return currentOrderId.get();
    }

    public int getTotalDeliveries() {
        return totalDeliveries.get();
    }

    public double getAverageRating() {
        return averageRating;
    }

    public int getTotalRatings() {
        return totalRatings.get();
    }

    /**
     * Atomically assign an order to the driver if available
     * @return true if assignment was successful, false otherwise
     */
    public synchronized boolean assignOrder(String orderId) {
        if (status.get() == DriverStatus.AVAILABLE) {
            currentOrderId.set(orderId);
            status.set(DriverStatus.BUSY);
            return true;
        }
        return false;
    }

    /**
     * Mark driver as available and clear current order
     */
    public synchronized void markAvailable() {
        currentOrderId.set(null);
        status.set(DriverStatus.AVAILABLE);
    }

    /**
     * Increment delivery count (called when order is delivered)
     */
    public void incrementDeliveries() {
        totalDeliveries.incrementAndGet();
    }

    /**
     * Add a rating for the driver
     * Thread-safe rating calculation
     */
    public synchronized void addRating(double rating) {
        if (rating < 1.0 || rating > 5.0) {
            throw new IllegalArgumentException("Rating must be between 1.0 and 5.0");
        }
        totalRatings.incrementAndGet();
        totalRatingSum += rating;
        averageRating = totalRatingSum / totalRatings.get();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Driver driver = (Driver) o;
        return Objects.equals(id, driver.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Driver{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", status=" + status.get() +
                ", currentOrderId='" + currentOrderId.get() + '\'' +
                ", totalDeliveries=" + totalDeliveries.get() +
                ", averageRating=" + String.format("%.2f", averageRating) +
                '}';
    }
}

