package com.flipkart.delivery.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderTest {
    private Customer customer;
    private Item item;
    private Driver driver;

    @BeforeEach
    void setUp() {
        customer = new Customer("C001", "Test Customer");
        item = new Item("I001", "Test Item", "Description");
        driver = new Driver("D001", "Test Driver");
    }

    @Test
    void testOrderCreation() {
        Order order = new Order(customer, item);
        
        assertNotNull(order.getId());
        assertEquals(customer, order.getCustomer());
        assertEquals(item, order.getItem());
        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertNotNull(order.getCreatedAt());
        assertNull(order.getAssignedDriver());
    }

    @Test
    void testOrderCreationWithNullCustomer() {
        assertThrows(IllegalArgumentException.class, () -> {
            new Order(null, item);
        });
    }

    @Test
    void testOrderCreationWithNullItem() {
        assertThrows(IllegalArgumentException.class, () -> {
            new Order(customer, null);
        });
    }

    @Test
    void testAssignDriver() {
        Order order = new Order(customer, item);
        
        boolean assigned = order.assignDriver(driver);
        
        assertTrue(assigned);
        assertEquals(OrderStatus.ASSIGNED, order.getStatus());
        assertEquals(driver, order.getAssignedDriver());
        assertNotNull(order.getAssignedAt());
    }

    @Test
    void testAssignDriverWhenAlreadyAssigned() {
        Order order = new Order(customer, item);
        Driver driver2 = new Driver("D002", "Driver 2");
        
        order.assignDriver(driver);
        boolean reassigned = order.assignDriver(driver2);
        
        assertFalse(reassigned);
        assertEquals(driver, order.getAssignedDriver());
    }

    @Test
    void testMarkPickedUp() {
        Order order = new Order(customer, item);
        order.assignDriver(driver);
        
        boolean pickedUp = order.markPickedUp();
        
        assertTrue(pickedUp);
        assertEquals(OrderStatus.PICKED_UP, order.getStatus());
        assertNotNull(order.getPickedUpAt());
    }

    @Test
    void testMarkPickedUpWhenNotAssigned() {
        Order order = new Order(customer, item);
        
        boolean pickedUp = order.markPickedUp();
        
        assertFalse(pickedUp);
        assertEquals(OrderStatus.CREATED, order.getStatus());
    }

    @Test
    void testMarkDelivered() {
        Order order = new Order(customer, item);
        order.assignDriver(driver);
        order.markPickedUp();
        
        boolean delivered = order.markDelivered();
        
        assertTrue(delivered);
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        assertNotNull(order.getDeliveredAt());
    }

    @Test
    void testMarkDeliveredWhenNotPickedUp() {
        Order order = new Order(customer, item);
        order.assignDriver(driver);
        
        boolean delivered = order.markDelivered();
        
        assertFalse(delivered);
        assertEquals(OrderStatus.ASSIGNED, order.getStatus());
    }

    @Test
    void testCancelCreatedOrder() {
        Order order = new Order(customer, item);
        
        boolean cancelled = order.cancel();
        
        assertTrue(cancelled);
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertNotNull(order.getCancelledAt());
    }

    @Test
    void testCancelAssignedOrder() {
        Order order = new Order(customer, item);
        order.assignDriver(driver);
        
        boolean cancelled = order.cancel();
        
        assertTrue(cancelled);
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    @Test
    void testCannotCancelPickedUpOrder() {
        Order order = new Order(customer, item);
        order.assignDriver(driver);
        order.markPickedUp();
        
        boolean cancelled = order.cancel();
        
        assertFalse(cancelled);
        assertEquals(OrderStatus.PICKED_UP, order.getStatus());
    }

    @Test
    void testCannotCancelDeliveredOrder() {
        Order order = new Order(customer, item);
        order.assignDriver(driver);
        order.markPickedUp();
        order.markDelivered();
        
        boolean cancelled = order.cancel();
        
        assertFalse(cancelled);
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
    }

    @Test
    void testCanBeCancelled() {
        Order order = new Order(customer, item);
        assertTrue(order.canBeCancelled());
        
        order.assignDriver(driver);
        assertTrue(order.canBeCancelled());
        
        order.markPickedUp();
        assertFalse(order.canBeCancelled());
    }
}

