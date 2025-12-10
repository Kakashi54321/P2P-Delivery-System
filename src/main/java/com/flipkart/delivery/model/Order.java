package com.flipkart.delivery.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Represents an order in the delivery system
 * Thread-safe using atomic operations and synchronization
 */
public class Order {
    private final String id;
    private final Customer customer;
    private final Item item;
    private final LocalDateTime createdAt;
    
    // Thread-safe mutable fields
    private final AtomicReference<OrderStatus> status;
    private final AtomicReference<Driver> assignedDriver;
    private final AtomicReference<LocalDateTime> assignedAt;
    private final AtomicReference<LocalDateTime> pickedUpAt;
    private final AtomicReference<LocalDateTime> deliveredAt;
    private final AtomicReference<LocalDateTime> cancelledAt;

    public Order(Customer customer, Item item) {
        if (customer == null) {
            throw new IllegalArgumentException("Customer cannot be null");
        }
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null");
        }
        this.id = UUID.randomUUID().toString();
        this.customer = customer;
        this.item = item;
        this.createdAt = LocalDateTime.now();
        this.status = new AtomicReference<>(OrderStatus.CREATED);
        this.assignedDriver = new AtomicReference<>(null);
        this.assignedAt = new AtomicReference<>(null);
        this.pickedUpAt = new AtomicReference<>(null);
        this.deliveredAt = new AtomicReference<>(null);
        this.cancelledAt = new AtomicReference<>(null);
    }

    public String getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Item getItem() {
        return item;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public OrderStatus getStatus() {
        return status.get();
    }

    public Driver getAssignedDriver() {
        return assignedDriver.get();
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt.get();
    }

    public LocalDateTime getPickedUpAt() {
        return pickedUpAt.get();
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt.get();
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt.get();
    }

    /**
     * Assign a driver to this order
     * Thread-safe state transition
     */
    public synchronized boolean assignDriver(Driver driver) {
        if (status.get() == OrderStatus.CREATED) {
            this.assignedDriver.set(driver);
            this.assignedAt.set(LocalDateTime.now());
            this.status.set(OrderStatus.ASSIGNED);
            return true;
        }
        return false;
    }

    /**
     * Mark order as picked up by driver
     * Thread-safe state transition
     */
    public synchronized boolean markPickedUp() {
        if (status.get() == OrderStatus.ASSIGNED) {
            this.pickedUpAt.set(LocalDateTime.now());
            this.status.set(OrderStatus.PICKED_UP);
            return true;
        }
        return false;
    }

    /**
     * Mark order as delivered
     * Thread-safe state transition
     */
    public synchronized boolean markDelivered() {
        if (status.get() == OrderStatus.PICKED_UP) {
            this.deliveredAt.set(LocalDateTime.now());
            this.status.set(OrderStatus.DELIVERED);
            return true;
        }
        return false;
    }

    /**
     * Cancel the order (only if not picked up)
     * Thread-safe state transition
     */
    public synchronized boolean cancel() {
        OrderStatus currentStatus = status.get();
        if (currentStatus == OrderStatus.CREATED || currentStatus == OrderStatus.ASSIGNED) {
            this.cancelledAt.set(LocalDateTime.now());
            this.status.set(OrderStatus.CANCELLED);
            return true;
        }
        return false;
    }

    /**
     * Check if order can be cancelled
     */
    public boolean canBeCancelled() {
        OrderStatus currentStatus = status.get();
        return currentStatus == OrderStatus.CREATED || currentStatus == OrderStatus.ASSIGNED;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Order order = (Order) o;
        return Objects.equals(id, order.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Order{" +
                "id='" + id + '\'' +
                ", customer=" + customer.getName() +
                ", item=" + item.getName() +
                ", status=" + status.get() +
                ", assignedDriver=" + (assignedDriver.get() != null ? assignedDriver.get().getName() : "None") +
                ", createdAt=" + createdAt +
                '}';
    }
}

