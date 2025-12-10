package com.flipkart.delivery;

import com.flipkart.delivery.exception.InvalidOperationException;
import com.flipkart.delivery.exception.ResourceNotFoundException;
import com.flipkart.delivery.model.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeliverySystemTest {
    private DeliverySystem system;

    @BeforeEach
    void setUp() {
        system = new DeliverySystem(3600); // 1 hour timeout for tests
    }

    @AfterEach
    void tearDown() {
        system.shutdown();
    }

    @Test
    void testOnboardCustomer() {
        Customer customer = system.onboardCustomer("C001", "John Doe");
        
        assertNotNull(customer);
        assertEquals("C001", customer.getId());
        assertEquals("John Doe", customer.getName());
    }

    @Test
    void testOnboardDuplicateCustomer() {
        system.onboardCustomer("C001", "John Doe");
        
        assertThrows(InvalidOperationException.class, () -> {
            system.onboardCustomer("C001", "Jane Doe");
        });
    }

    @Test
    void testOnboardDriver() {
        Driver driver = system.onboardDriver("D001", "Driver One");
        
        assertNotNull(driver);
        assertEquals("D001", driver.getId());
        assertEquals("Driver One", driver.getName());
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
    }

    @Test
    void testOnboardDuplicateDriver() {
        system.onboardDriver("D001", "Driver One");
        
        assertThrows(InvalidOperationException.class, () -> {
            system.onboardDriver("D001", "Driver Two");
        });
    }

    @Test
    void testCreateOrderWithAutoAssignment() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        
        Order order = system.createOrder("C001", "ITEM001");
        
        assertNotNull(order);
        assertEquals(OrderStatus.ASSIGNED, order.getStatus());
        assertNotNull(order.getAssignedDriver());
    }

    @Test
    void testCreateOrderWithNonExistentCustomer() {
        assertThrows(ResourceNotFoundException.class, () -> {
            system.createOrder("C999", "ITEM001");
        });
    }

    @Test
    void testCreateOrderWithNonExistentItem() {
        system.onboardCustomer("C001", "Customer One");
        
        assertThrows(ResourceNotFoundException.class, () -> {
            system.createOrder("C001", "ITEM999");
        });
    }

    @Test
    void testCreateOrderGoesToQueueWhenNoDriverAvailable() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardCustomer("C002", "Customer Two");
        system.onboardDriver("D001", "Driver One");
        
        // First order takes the only driver
        Order order1 = system.createOrder("C001", "ITEM001");
        assertEquals(OrderStatus.ASSIGNED, order1.getStatus());
        
        // Second order goes to queue
        Order order2 = system.createOrder("C002", "ITEM002");
        assertEquals(OrderStatus.CREATED, order2.getStatus());
        assertEquals(1, system.getPendingOrderCount());
    }

    @Test
    void testPickupOrder() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        Order order = system.createOrder("C001", "ITEM001");
        
        system.pickupOrder("D001", order.getId());
        
        assertEquals(OrderStatus.PICKED_UP, order.getStatus());
    }

    @Test
    void testPickupOrderByWrongDriver() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        system.onboardDriver("D002", "Driver Two");
        Order order = system.createOrder("C001", "ITEM001");
        
        // Get which driver was actually assigned
        Driver assignedDriver = order.getAssignedDriver();
        String wrongDriverId = assignedDriver.getId().equals("D001") ? "D002" : "D001";
        
        assertThrows(InvalidOperationException.class, () -> {
            system.pickupOrder(wrongDriverId, order.getId());
        });
    }

    @Test
    void testPickupCancelledOrder() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        Order order = system.createOrder("C001", "ITEM001");
        
        system.cancelOrder(order.getId());
        
        assertThrows(InvalidOperationException.class, () -> {
            system.pickupOrder("D001", order.getId());
        });
    }

    @Test
    void testCompleteOrder() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        Order order = system.createOrder("C001", "ITEM001");
        
        system.pickupOrder("D001", order.getId());
        system.completeOrder("D001", order.getId());
        
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        
        Driver driver = system.getDrivers().get("D001");
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        assertEquals(1, driver.getTotalDeliveries());
    }

    @Test
    void testCompleteOrderAutoAssignsNextOrder() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardCustomer("C002", "Customer Two");
        system.onboardDriver("D001", "Driver One");
        
        Order order1 = system.createOrder("C001", "ITEM001");
        Order order2 = system.createOrder("C002", "ITEM002");
        
        assertEquals(OrderStatus.ASSIGNED, order1.getStatus());
        assertEquals(OrderStatus.CREATED, order2.getStatus());
        
        system.pickupOrder("D001", order1.getId());
        system.completeOrder("D001", order1.getId());
        
        // order2 should now be assigned
        assertEquals(OrderStatus.ASSIGNED, order2.getStatus());
        assertEquals(0, system.getPendingOrderCount());
    }

    @Test
    void testCancelOrderBeforePickup() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        Order order = system.createOrder("C001", "ITEM001");
        
        system.cancelOrder(order.getId());
        
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        
        Driver driver = system.getDrivers().get("D001");
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
    }

    @Test
    void testCancelOrderAfterPickup() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        Order order = system.createOrder("C001", "ITEM001");
        
        system.pickupOrder("D001", order.getId());
        
        assertThrows(InvalidOperationException.class, () -> {
            system.cancelOrder(order.getId());
        });
    }

    @Test
    void testCancelNonExistentOrder() {
        assertThrows(ResourceNotFoundException.class, () -> {
            system.cancelOrder("ORDER999");
        });
    }

    @Test
    void testMultipleOrdersFromSameCustomer() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        system.onboardDriver("D002", "Driver Two");
        
        Order order1 = system.createOrder("C001", "ITEM001");
        Order order2 = system.createOrder("C001", "ITEM002");
        
        assertNotNull(order1);
        assertNotNull(order2);
        assertEquals("C001", order1.getCustomer().getId());
        assertEquals("C001", order2.getCustomer().getId());
    }

    @Test
    void testRateDriver() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        Order order = system.createOrder("C001", "ITEM001");
        
        system.pickupOrder("D001", order.getId());
        system.completeOrder("D001", order.getId());
        
        system.rateDriver(order.getId(), 4.5);
        
        Driver driver = system.getDrivers().get("D001");
        assertEquals(4.5, driver.getAverageRating(), 0.01);
        assertEquals(1, driver.getTotalRatings());
    }

    @Test
    void testRateDriverBeforeDelivery() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        Order order = system.createOrder("C001", "ITEM001");
        
        assertThrows(InvalidOperationException.class, () -> {
            system.rateDriver(order.getId(), 4.5);
        });
    }

    @Test
    void testRateDriverTwice() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        Order order = system.createOrder("C001", "ITEM001");
        
        system.pickupOrder("D001", order.getId());
        system.completeOrder("D001", order.getId());
        
        system.rateDriver(order.getId(), 4.5);
        
        assertThrows(InvalidOperationException.class, () -> {
            system.rateDriver(order.getId(), 5.0);
        });
    }

    @Test
    void testGetOrderStatus() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        Order order = system.createOrder("C001", "ITEM001");
        
        String status = system.getOrderStatus(order.getId());
        
        assertNotNull(status);
        assertTrue(status.contains(order.getId()));
        assertTrue(status.contains("ASSIGNED"));
    }

    @Test
    void testGetDriverStatus() {
        system.onboardDriver("D001", "Driver One");
        
        String status = system.getDriverStatus("D001");
        
        assertNotNull(status);
        assertTrue(status.contains("D001"));
        assertTrue(status.contains("AVAILABLE"));
    }

    @Test
    void testGetSystemStatus() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        system.createOrder("C001", "ITEM001");
        
        String status = system.getSystemStatus();
        
        assertNotNull(status);
        assertTrue(status.contains("Total Orders: 1"));
        assertTrue(status.contains("Total Drivers: 1"));
        assertTrue(status.contains("Total Customers: 1"));
    }

    @Test
    void testConcurrentOrderCreation() throws InterruptedException {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        system.onboardDriver("D002", "Driver Two");
        
        Thread[] threads = new Thread[10];
        for (int i = 0; i < 10; i++) {
            threads[i] = new Thread(() -> {
                system.createOrder("C001", "ITEM001");
            });
            threads[i].start();
        }
        
        for (Thread thread : threads) {
            thread.join();
        }
        
        assertEquals(10, system.getOrders().size());
    }

    @Test
    void testDriverDashboard() {
        system.onboardCustomer("C001", "Customer One");
        system.onboardDriver("D001", "Driver One");
        system.onboardDriver("D002", "Driver Two");
        
        Order order = system.createOrder("C001", "ITEM001");
        
        // Get which driver was actually assigned (could be D001 or D002 in concurrent scenario)
        Driver assignedDriver = order.getAssignedDriver();
        String assignedDriverId = assignedDriver.getId();
        
        system.pickupOrder(assignedDriverId, order.getId());
        system.completeOrder(assignedDriverId, order.getId());
        system.rateDriver(order.getId(), 5.0);
        
        // Should not throw exception
        assertDoesNotThrow(() -> system.showDriverDashboard(2));
    }

    @Test
    void testGetAvailableItems() {
        var items = system.getAvailableItems();
        
        assertNotNull(items);
        assertFalse(items.isEmpty());
        assertTrue(items.size() >= 7); // At least 7 predefined items
    }
}

