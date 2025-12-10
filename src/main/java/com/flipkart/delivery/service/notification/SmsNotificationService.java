package com.flipkart.delivery.service.notification;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Mock SMS notification service
 * In real scenario, this would integrate with SMS providers like Twilio, AWS SNS, etc.
 */
public class SmsNotificationService implements NotificationService {
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void notifyOrderCreated(String customerId, String orderId) {
        logSms(customerId, String.format("Order %s created at %s", 
            orderId, LocalDateTime.now().format(formatter)));
    }

    @Override
    public void notifyOrderAssigned(String customerId, String driverId, String orderId) {
        logSms(customerId, String.format("Order %s assigned to driver %s", orderId, driverId));
    }

    @Override
    public void notifyOrderPickedUp(String customerId, String driverId, String orderId) {
        logSms(customerId, String.format("Order %s picked up by driver %s", orderId, driverId));
    }

    @Override
    public void notifyOrderDelivered(String customerId, String driverId, String orderId) {
        logSms(customerId, String.format("Order %s delivered successfully!", orderId));
    }

    @Override
    public void notifyOrderCancelled(String customerId, String orderId) {
        logSms(customerId, String.format("Order %s cancelled", orderId));
    }

    @Override
    public void notifyDriverAssigned(String driverId, String orderId) {
        logSms(driverId, String.format("New order %s assigned to you", orderId));
    }

    @Override
    public void notifyDriverOrderCancelled(String driverId, String orderId) {
        logSms(driverId, String.format("Order %s cancelled", orderId));
    }

    private void logSms(String phoneNumber, String message) {
        System.out.println("[SMS] To: " + phoneNumber + " | Message: " + message);
    }
}

