package com.flipkart.delivery;

import com.flipkart.delivery.model.Customer;
import com.flipkart.delivery.model.Driver;
import com.flipkart.delivery.model.Item;
import com.flipkart.delivery.model.Order;

import java.util.List;

/**
 * Main driver class to demonstrate the P2P Delivery System
 * Contains comprehensive test scenarios
 */
public class Main {
    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("P2P DELIVERY SYSTEM - DEMO");
        System.out.println("========================================\n");

        // Initialize system with 5 seconds timeout for demo (instead of 30 minutes)
        DeliverySystem system = new DeliverySystem(5);

        try {
            // Test Case 1: Onboarding
            System.out.println("\n===== TEST CASE 1: ONBOARDING =====");
            Customer customer1 = system.onboardCustomer("C001", "Alice Johnson");
            Customer customer2 = system.onboardCustomer("C002", "Bob Smith");
            Customer customer3 = system.onboardCustomer("C003", "Charlie Brown");

            Driver driver1 = system.onboardDriver("D001", "David Driver");
            Driver driver2 = system.onboardDriver("D002", "Eve Transporter");
            Driver driver3 = system.onboardDriver("D003", "Frank Courier");

            // Show available items
            System.out.println("\n----- Available Items -----");
            List<Item> items = system.getAvailableItems();
            for (Item item : items) {
                System.out.println("  " + item);
            }

            // Test Case 2: Create orders with auto-assignment
            System.out.println("\n\n===== TEST CASE 2: CREATE ORDERS WITH AUTO-ASSIGNMENT =====");
            Order order1 = system.createOrder("C001", "ITEM001"); // Should auto-assign to D001
            Order order2 = system.createOrder("C002", "ITEM002"); // Should auto-assign to D002
            Order order3 = system.createOrder("C003", "ITEM003"); // Should auto-assign to D003

            Thread.sleep(500); // Small delay for clarity

            // Test Case 3: Create order when no driver available (goes to queue)
            System.out.println("\n\n===== TEST CASE 3: CREATE ORDER WHEN NO DRIVER AVAILABLE =====");
            Order order4 = system.createOrder("C001", "ITEM004"); // Should go to pending queue
            Order order5 = system.createOrder("C002", "ITEM005"); // Should go to pending queue

            System.out.println("\nCurrent Pending Orders: " + system.getPendingOrderCount());

            // Test Case 4: Driver pickup and complete
            System.out.println("\n\n===== TEST CASE 4: DRIVER PICKUP AND DELIVERY =====");
            system.pickupOrder("D001", order1.getId());
            system.completeOrder("D001", order1.getId());
            // After D001 completes, order4 should auto-assign to D001

            Thread.sleep(500);

            // Test Case 5: Check order and driver status
            System.out.println("\n\n===== TEST CASE 5: CHECK STATUS =====");
            System.out.println(system.getOrderStatus(order1.getId()));
            System.out.println(system.getDriverStatus("D001"));

            // Test Case 6: Cancel order before pickup
            System.out.println("\n\n===== TEST CASE 6: CANCEL ORDER BEFORE PICKUP =====");
            Order order6 = system.createOrder("C003", "ITEM006");
            Thread.sleep(200);
            system.cancelOrder(order6.getId());
            System.out.println(system.getOrderStatus(order6.getId()));

            // Test Case 7: Try to cancel after pickup (should fail)
            System.out.println("\n\n===== TEST CASE 7: TRY TO CANCEL AFTER PICKUP (SHOULD FAIL) =====");
            system.pickupOrder("D002", order2.getId());
            try {
                system.cancelOrder(order2.getId());
            } catch (Exception e) {
                System.out.println("[EXPECTED ERROR] " + e.getMessage());
            }

            // Complete remaining orders
            system.completeOrder("D002", order2.getId());
            system.pickupOrder("D003", order3.getId());
            system.completeOrder("D003", order3.getId());

            // Complete the auto-assigned orders
            if (order4.getAssignedDriver() != null) {
                system.pickupOrder(order4.getAssignedDriver().getId(), order4.getId());
                system.completeOrder(order4.getAssignedDriver().getId(), order4.getId());
            }

            if (order5.getAssignedDriver() != null) {
                system.pickupOrder(order5.getAssignedDriver().getId(), order5.getId());
                system.completeOrder(order5.getAssignedDriver().getId(), order5.getId());
            }

            // Test Case 8: Multiple orders from same customer
            System.out.println("\n\n===== TEST CASE 8: MULTIPLE ORDERS FROM SAME CUSTOMER =====");
            Order order7 = system.createOrder("C001", "ITEM007");
            Order order8 = system.createOrder("C001", "ITEM002");
            Order order9 = system.createOrder("C001", "ITEM003");

            Thread.sleep(300);

            // Complete these orders
            if (order7.getAssignedDriver() != null) {
                system.pickupOrder(order7.getAssignedDriver().getId(), order7.getId());
                system.completeOrder(order7.getAssignedDriver().getId(), order7.getId());
            }
            if (order8.getAssignedDriver() != null) {
                system.pickupOrder(order8.getAssignedDriver().getId(), order8.getId());
                system.completeOrder(order8.getAssignedDriver().getId(), order8.getId());
            }
            if (order9.getAssignedDriver() != null) {
                system.pickupOrder(order9.getAssignedDriver().getId(), order9.getId());
                system.completeOrder(order9.getAssignedDriver().getId(), order9.getId());
            }

            // Test Case 9: Bonus - Rating System
            System.out.println("\n\n===== TEST CASE 9: RATING SYSTEM =====");
            system.rateDriver(order1.getId(), 5.0);
            system.rateDriver(order2.getId(), 4.5);
            system.rateDriver(order3.getId(), 4.0);
            system.rateDriver(order7.getId(), 5.0);
            system.rateDriver(order8.getId(), 4.5);

            // Test Case 10: Try to rate same order twice (should fail)
            System.out.println("\n\n===== TEST CASE 10: TRY TO RATE SAME ORDER TWICE (SHOULD FAIL) =====");
            try {
                system.rateDriver(order1.getId(), 3.0);
            } catch (Exception e) {
                System.out.println("[EXPECTED ERROR] " + e.getMessage());
            }

            // Test Case 11: Bonus - Dashboard
            System.out.println("\n\n===== TEST CASE 11: DRIVER DASHBOARD =====");
            system.showDriverDashboard(3);

            // Test Case 12: System Status
            System.out.println("\n\n===== TEST CASE 12: SYSTEM STATUS =====");
            System.out.println(system.getSystemStatus());

            // Test Case 13: Concurrency Test
            System.out.println("\n\n===== TEST CASE 13: CONCURRENCY TEST =====");
            System.out.println("Creating multiple orders concurrently...");
            
            Thread[] threads = new Thread[10];
            for (int i = 0; i < 10; i++) {
                final int index = i;
                threads[i] = new Thread(() -> {
                    try {
                        String customerId = "C00" + ((index % 3) + 1);
                        String itemId = "ITEM00" + ((index % 7) + 1);
                        Order order = system.createOrder(customerId, itemId);
                        System.out.println("[CONCURRENT] Created order: " + order.getId());
                    } catch (Exception e) {
                        System.err.println("[CONCURRENT ERROR] " + e.getMessage());
                    }
                });
                threads[i].start();
            }

            // Wait for all threads to complete
            for (Thread thread : threads) {
                thread.join();
            }

            Thread.sleep(1000);
            System.out.println("\nSystem status after concurrent operations:");
            System.out.println(system.getSystemStatus());

            // Test Case 14: Bonus - Auto-cancel after timeout
            System.out.println("\n\n===== TEST CASE 14: AUTO-CANCEL AFTER TIMEOUT =====");
            
            // Create orders when all drivers are busy
            Order timeoutOrder1 = system.createOrder("C001", "ITEM001");
            Order timeoutOrder2 = system.createOrder("C002", "ITEM002");
            
            System.out.println("Created orders that will timeout in 5 seconds...");
            System.out.println("Order " + timeoutOrder1.getId() + " created at " + timeoutOrder1.getCreatedAt());
            System.out.println("Order " + timeoutOrder2.getId() + " created at " + timeoutOrder2.getCreatedAt());
            System.out.println("Waiting for timeout...");
            
            // Wait for timeout
            Thread.sleep(6000);
            
            System.out.println("\nAfter timeout:");
            System.out.println(system.getOrderStatus(timeoutOrder1.getId()));
            System.out.println(system.getOrderStatus(timeoutOrder2.getId()));

            // Final system status
            System.out.println("\n\n===== FINAL SYSTEM STATUS =====");
            System.out.println(system.getSystemStatus());

            System.out.println("\n\n========================================");
            System.out.println("DEMO COMPLETED SUCCESSFULLY!");
            System.out.println("========================================");

        } catch (Exception e) {
            System.err.println("\n[ERROR] " + e.getMessage());
            e.printStackTrace();
        } finally {
            // Cleanup
            system.shutdown();
        }
    }
}

