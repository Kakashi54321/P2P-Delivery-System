package com.flipkart.delivery.service;

import com.flipkart.delivery.model.Driver;
import com.flipkart.delivery.model.Order;
import com.flipkart.delivery.model.OrderStatus;
import com.flipkart.delivery.service.notification.NotificationService;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Service responsible for assigning orders to available drivers
 * Uses FIFO queue for pending orders and thread-safe operations
 * 
 * Design Pattern: Producer-Consumer pattern using BlockingQueue
 * Thread Safety: Uses ReentrantLock for atomic assignment operations
 */
public class OrderAssignmentService {
    // FIFO queue for pending orders (thread-safe)
    private final BlockingQueue<Order> pendingOrders;
    private final NotificationService notificationService;
    private final ReentrantLock assignmentLock;

    public OrderAssignmentService(NotificationService notificationService) {
        this.pendingOrders = new LinkedBlockingQueue<>();
        this.notificationService = notificationService;
        this.assignmentLock = new ReentrantLock();
    }

    /**
     * Add an order to the pending queue
     */
    public void addToPendingQueue(Order order) {
        if (order != null && order.getStatus() == OrderStatus.CREATED) {
            pendingOrders.offer(order);
        }
    }

    /**
     * Try to assign an order to a specific driver
     * Thread-safe operation with lock
     */
    public boolean assignOrderToDriver(Order order, Driver driver) {
        assignmentLock.lock();
        try {
            // Double-check order status and driver availability
            if (order.getStatus() == OrderStatus.CREATED && driver.assignOrder(order.getId())) {
                boolean assigned = order.assignDriver(driver);
                if (assigned) {
                    // Send notifications
                    notificationService.notifyOrderAssigned(
                        order.getCustomer().getId(), 
                        driver.getId(), 
                        order.getId()
                    );
                    notificationService.notifyDriverAssigned(driver.getId(), order.getId());
                    return true;
                } else {
                    // Rollback driver assignment if order assignment failed
                    driver.markAvailable();
                }
            }
            return false;
        } finally {
            assignmentLock.unlock();
        }
    }

    /**
     * Attempt to assign pending orders to an available driver
     * Returns the number of orders assigned
     */
    public int assignPendingOrdersToDriver(Driver driver) {
        assignmentLock.lock();
        try {
            int assignedCount = 0;
            
            // Driver can only handle one order at a time
            if (driver.getStatus().name().equals("AVAILABLE")) {
                Order order = null;
                
                // Find first non-cancelled order in queue
                while ((order = pendingOrders.poll()) != null) {
                    // Skip cancelled orders
                    if (order.getStatus() == OrderStatus.CANCELLED) {
                        continue;
                    }
                    
                    // Try to assign this order
                    if (assignOrderToDriver(order, driver)) {
                        assignedCount++;
                        break; // Driver now busy, stop
                    } else {
                        // Order couldn't be assigned, put it back (should be rare)
                        if (order.getStatus() == OrderStatus.CREATED) {
                            pendingOrders.offer(order);
                        }
                        break;
                    }
                }
            }
            
            return assignedCount;
        } finally {
            assignmentLock.unlock();
        }
    }

    /**
     * Get the number of pending orders
     */
    public int getPendingOrderCount() {
        return pendingOrders.size();
    }

    /**
     * Remove cancelled order from pending queue if present
     */
    public void removeCancelledOrder(Order order) {
        pendingOrders.remove(order);
    }
}

