package com.flipkart.delivery.service;

import com.flipkart.delivery.model.Order;
import com.flipkart.delivery.model.OrderStatus;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.*;

/**
 * Service to handle automatic order cancellation after timeout
 * Bonus Feature: Cancels orders if not picked up within specified time
 * 
 * Uses ScheduledExecutorService for time-based operations
 */
public class OrderTimeoutService {
    private final ScheduledExecutorService scheduler;
    private final Map<String, ScheduledFuture<?>> scheduledCancellations;
    private final long timeoutSeconds;
    private final CancelOrderCallback cancelCallback;

    /**
     * Callback interface for order cancellation
     */
    public interface CancelOrderCallback {
        void cancelOrder(Order order);
    }

    public OrderTimeoutService(long timeoutSeconds, CancelOrderCallback cancelCallback) {
        this.scheduler = Executors.newScheduledThreadPool(2);
        this.scheduledCancellations = new ConcurrentHashMap<>();
        this.timeoutSeconds = timeoutSeconds;
        this.cancelCallback = cancelCallback;
    }

    /**
     * Schedule an order for automatic cancellation if not picked up in time
     */
    public void scheduleOrderTimeout(Order order) {
        if (order == null) {
            return;
        }

        ScheduledFuture<?> future = scheduler.schedule(() -> {
            // Check if order still needs to be cancelled
            OrderStatus status = order.getStatus();
            if (status == OrderStatus.CREATED || status == OrderStatus.ASSIGNED) {
                System.out.println("[TIMEOUT] Order " + order.getId() + 
                    " not picked up within " + timeoutSeconds + " seconds. Auto-cancelling...");
                cancelCallback.cancelOrder(order);
            }
            // Remove from tracking map
            scheduledCancellations.remove(order.getId());
        }, timeoutSeconds, TimeUnit.SECONDS);

        scheduledCancellations.put(order.getId(), future);
    }

    /**
     * Cancel the timeout schedule for an order (called when order is picked up)
     */
    public void cancelTimeout(String orderId) {
        ScheduledFuture<?> future = scheduledCancellations.remove(orderId);
        if (future != null && !future.isDone()) {
            future.cancel(false);
        }
    }

    /**
     * Shutdown the timeout service
     */
    public void shutdown() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Check if an order should be timed out (for testing without waiting)
     */
    public boolean shouldTimeout(Order order) {
        if (order == null || order.getCreatedAt() == null) {
            return false;
        }
        Duration duration = Duration.between(order.getCreatedAt(), LocalDateTime.now());
        return duration.getSeconds() >= timeoutSeconds;
    }
}

