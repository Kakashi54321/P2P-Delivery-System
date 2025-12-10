package com.flipkart.delivery.service.notification;

/**
 * Interface for notification service
 * Strategy Pattern: Allows different notification strategies (Email, SMS, Push, etc.)
 */
public interface NotificationService {
    void notifyOrderCreated(String customerId, String orderId);
    void notifyOrderAssigned(String customerId, String driverId, String orderId);
    void notifyOrderPickedUp(String customerId, String driverId, String orderId);
    void notifyOrderDelivered(String customerId, String driverId, String orderId);
    void notifyOrderCancelled(String customerId, String orderId);
    void notifyDriverAssigned(String driverId, String orderId);
    void notifyDriverOrderCancelled(String driverId, String orderId);
}

