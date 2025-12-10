package com.flipkart.delivery.service.notification;

import java.util.ArrayList;
import java.util.List;

/**
 * Composite Pattern: Allows sending notifications through multiple channels
 * Supports Email, SMS, Push notifications etc. simultaneously
 */
public class CompositeNotificationService implements NotificationService {
    private final List<NotificationService> notificationServices;

    public CompositeNotificationService() {
        this.notificationServices = new ArrayList<>();
    }

    public void addNotificationService(NotificationService service) {
        this.notificationServices.add(service);
    }

    @Override
    public void notifyOrderCreated(String customerId, String orderId) {
        notificationServices.forEach(service -> 
            service.notifyOrderCreated(customerId, orderId));
    }

    @Override
    public void notifyOrderAssigned(String customerId, String driverId, String orderId) {
        notificationServices.forEach(service -> 
            service.notifyOrderAssigned(customerId, driverId, orderId));
    }

    @Override
    public void notifyOrderPickedUp(String customerId, String driverId, String orderId) {
        notificationServices.forEach(service -> 
            service.notifyOrderPickedUp(customerId, driverId, orderId));
    }

    @Override
    public void notifyOrderDelivered(String customerId, String driverId, String orderId) {
        notificationServices.forEach(service -> 
            service.notifyOrderDelivered(customerId, driverId, orderId));
    }

    @Override
    public void notifyOrderCancelled(String customerId, String orderId) {
        notificationServices.forEach(service -> 
            service.notifyOrderCancelled(customerId, orderId));
    }

    @Override
    public void notifyDriverAssigned(String driverId, String orderId) {
        notificationServices.forEach(service -> 
            service.notifyDriverAssigned(driverId, orderId));
    }

    @Override
    public void notifyDriverOrderCancelled(String driverId, String orderId) {
        notificationServices.forEach(service -> 
            service.notifyDriverOrderCancelled(driverId, orderId));
    }
}

