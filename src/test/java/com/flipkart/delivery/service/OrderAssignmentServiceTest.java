package com.flipkart.delivery.service;

import com.flipkart.delivery.model.*;
import com.flipkart.delivery.service.notification.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OrderAssignmentServiceTest {
    @Mock
    private NotificationService notificationService;
    
    private OrderAssignmentService assignmentService;
    private Customer customer;
    private Item item;
    private Driver driver;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        assignmentService = new OrderAssignmentService(notificationService);
        customer = new Customer("C001", "Test Customer");
        item = new Item("I001", "Test Item", "Description");
        driver = new Driver("D001", "Test Driver");
    }

    @Test
    void testAddToPendingQueue() {
        Order order = new Order(customer, item);
        
        assignmentService.addToPendingQueue(order);
        
        assertEquals(1, assignmentService.getPendingOrderCount());
    }

    @Test
    void testAddNullToPendingQueue() {
        assignmentService.addToPendingQueue(null);
        
        assertEquals(0, assignmentService.getPendingOrderCount());
    }

    @Test
    void testAssignOrderToDriver() {
        Order order = new Order(customer, item);
        
        boolean assigned = assignmentService.assignOrderToDriver(order, driver);
        
        assertTrue(assigned);
        assertEquals(OrderStatus.ASSIGNED, order.getStatus());
        assertEquals(DriverStatus.BUSY, driver.getStatus());
        verify(notificationService).notifyOrderAssigned(any(), any(), any());
        verify(notificationService).notifyDriverAssigned(any(), any());
    }

    @Test
    void testAssignOrderToBusyDriver() {
        Order order1 = new Order(customer, item);
        Order order2 = new Order(customer, item);
        
        assignmentService.assignOrderToDriver(order1, driver);
        boolean assigned = assignmentService.assignOrderToDriver(order2, driver);
        
        assertFalse(assigned);
        assertEquals(OrderStatus.CREATED, order2.getStatus());
    }

    @Test
    void testAssignPendingOrdersToDriver() {
        Order order = new Order(customer, item);
        assignmentService.addToPendingQueue(order);
        
        int assigned = assignmentService.assignPendingOrdersToDriver(driver);
        
        assertEquals(1, assigned);
        assertEquals(OrderStatus.ASSIGNED, order.getStatus());
        assertEquals(0, assignmentService.getPendingOrderCount());
    }

    @Test
    void testAssignPendingOrdersSkipsCancelledOrders() {
        Order order1 = new Order(customer, item);
        Order order2 = new Order(customer, item);
        
        order1.cancel();
        assignmentService.addToPendingQueue(order1);
        assignmentService.addToPendingQueue(order2);
        
        int assigned = assignmentService.assignPendingOrdersToDriver(driver);
        
        assertEquals(1, assigned);
        assertEquals(OrderStatus.CANCELLED, order1.getStatus());
        assertEquals(OrderStatus.ASSIGNED, order2.getStatus());
    }

    @Test
    void testRemoveCancelledOrder() {
        Order order = new Order(customer, item);
        assignmentService.addToPendingQueue(order);
        
        assignmentService.removeCancelledOrder(order);
        
        assertEquals(0, assignmentService.getPendingOrderCount());
    }
}

