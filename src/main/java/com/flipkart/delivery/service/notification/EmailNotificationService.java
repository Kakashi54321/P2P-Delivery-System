package com.flipkart.delivery.service.notification;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Mock email notification service
 * In real scenario, this would integrate with email service providers like SendGrid, AWS SES, etc.
 */
public class EmailNotificationService implements NotificationService {
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void notifyOrderCreated(String customerId, String orderId) {
        logEmail(customerId, "Order Created", 
            String.format("Your order %s has been created successfully at %s", 
                orderId, LocalDateTime.now().format(formatter)));
    }

    @Override
    public void notifyOrderAssigned(String customerId, String driverId, String orderId) {
        logEmail(customerId, "Order Assigned", 
            String.format("Your order %s has been assigned to driver %s at %s", 
                orderId, driverId, LocalDateTime.now().format(formatter)));
    }

    @Override
    public void notifyOrderPickedUp(String customerId, String driverId, String orderId) {
        logEmail(customerId, "Order Picked Up", 
            String.format("Your order %s has been picked up by driver %s at %s", 
                orderId, driverId, LocalDateTime.now().format(formatter)));
    }

    @Override
    public void notifyOrderDelivered(String customerId, String driverId, String orderId) {
        logEmail(customerId, "Order Delivered", 
            String.format("Your order %s has been delivered by driver %s at %s. Please rate your experience!", 
                orderId, driverId, LocalDateTime.now().format(formatter)));
    }

    @Override
    public void notifyOrderCancelled(String customerId, String orderId) {
        logEmail(customerId, "Order Cancelled", 
            String.format("Your order %s has been cancelled at %s", 
                orderId, LocalDateTime.now().format(formatter)));
    }

    @Override
    public void notifyDriverAssigned(String driverId, String orderId) {
        logEmail(driverId, "New Order Assigned", 
            String.format("You have been assigned order %s at %s. Please pick it up soon!", 
                orderId, LocalDateTime.now().format(formatter)));
    }

    @Override
    public void notifyDriverOrderCancelled(String driverId, String orderId) {
        logEmail(driverId, "Order Cancelled", 
            String.format("Order %s has been cancelled at %s", 
                orderId, LocalDateTime.now().format(formatter)));
    }

    private void logEmail(String recipient, String subject, String body) {
        System.out.println("[EMAIL] To: " + recipient + " | Subject: " + subject + " | Body: " + body);
    }
}

