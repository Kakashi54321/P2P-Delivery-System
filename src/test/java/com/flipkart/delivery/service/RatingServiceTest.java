package com.flipkart.delivery.service;

import com.flipkart.delivery.exception.InvalidOperationException;
import com.flipkart.delivery.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RatingServiceTest {
    private RatingService ratingService;
    private Customer customer;
    private Item item;
    private Driver driver;

    @BeforeEach
    void setUp() {
        ratingService = new RatingService();
        customer = new Customer("C001", "Test Customer");
        item = new Item("I001", "Test Item", "Description");
        driver = new Driver("D001", "Test Driver");
    }

    @Test
    void testRateDriver() {
        Order order = new Order(customer, item);
        order.assignDriver(driver);
        order.markPickedUp();
        order.markDelivered();
        
        ratingService.rateDriver(order, 4.5);
        
        assertEquals(4.5, driver.getAverageRating(), 0.01);
        assertEquals(1, driver.getTotalRatings());
        assertTrue(ratingService.isOrderRated(order.getId()));
    }

    @Test
    void testRateDriverWithNullOrder() {
        assertThrows(InvalidOperationException.class, () -> {
            ratingService.rateDriver(null, 5.0);
        });
    }

    @Test
    void testRateDriverForNonDeliveredOrder() {
        Order order = new Order(customer, item);
        
        assertThrows(InvalidOperationException.class, () -> {
            ratingService.rateDriver(order, 4.5);
        });
    }

    @Test
    void testRateDriverWithInvalidRating() {
        Order order = new Order(customer, item);
        order.assignDriver(driver);
        order.markPickedUp();
        order.markDelivered();
        
        assertThrows(InvalidOperationException.class, () -> {
            ratingService.rateDriver(order, 0.5);
        });
        
        assertThrows(InvalidOperationException.class, () -> {
            ratingService.rateDriver(order, 5.5);
        });
    }

    @Test
    void testRateDriverTwice() {
        Order order = new Order(customer, item);
        order.assignDriver(driver);
        order.markPickedUp();
        order.markDelivered();
        
        ratingService.rateDriver(order, 4.5);
        
        assertThrows(InvalidOperationException.class, () -> {
            ratingService.rateDriver(order, 5.0);
        });
    }

    @Test
    void testIsOrderRated() {
        Order order = new Order(customer, item);
        order.assignDriver(driver);
        order.markPickedUp();
        order.markDelivered();
        
        assertFalse(ratingService.isOrderRated(order.getId()));
        
        ratingService.rateDriver(order, 4.5);
        
        assertTrue(ratingService.isOrderRated(order.getId()));
    }
}

