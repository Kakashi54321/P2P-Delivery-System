package com.flipkart.delivery.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DriverTest {
    private Driver driver;

    @BeforeEach
    void setUp() {
        driver = new Driver("D001", "Test Driver");
    }

    @Test
    void testDriverCreation() {
        assertNotNull(driver);
        assertEquals("D001", driver.getId());
        assertEquals("Test Driver", driver.getName());
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        assertNull(driver.getCurrentOrderId());
        assertEquals(0, driver.getTotalDeliveries());
        assertEquals(0.0, driver.getAverageRating());
    }

    @Test
    void testDriverCreationWithNullId() {
        assertThrows(IllegalArgumentException.class, () -> {
            new Driver(null, "Test Driver");
        });
    }

    @Test
    void testDriverCreationWithEmptyName() {
        assertThrows(IllegalArgumentException.class, () -> {
            new Driver("D001", "");
        });
    }

    @Test
    void testAssignOrder() {
        boolean assigned = driver.assignOrder("ORDER001");
        
        assertTrue(assigned);
        assertEquals(DriverStatus.BUSY, driver.getStatus());
        assertEquals("ORDER001", driver.getCurrentOrderId());
    }

    @Test
    void testAssignOrderWhenBusy() {
        driver.assignOrder("ORDER001");
        
        boolean assigned = driver.assignOrder("ORDER002");
        
        assertFalse(assigned);
        assertEquals("ORDER001", driver.getCurrentOrderId());
    }

    @Test
    void testMarkAvailable() {
        driver.assignOrder("ORDER001");
        driver.markAvailable();
        
        assertEquals(DriverStatus.AVAILABLE, driver.getStatus());
        assertNull(driver.getCurrentOrderId());
    }

    @Test
    void testIncrementDeliveries() {
        assertEquals(0, driver.getTotalDeliveries());
        
        driver.incrementDeliveries();
        assertEquals(1, driver.getTotalDeliveries());
        
        driver.incrementDeliveries();
        assertEquals(2, driver.getTotalDeliveries());
    }

    @Test
    void testAddRating() {
        driver.addRating(5.0);
        
        assertEquals(1, driver.getTotalRatings());
        assertEquals(5.0, driver.getAverageRating(), 0.01);
    }

    @Test
    void testAddMultipleRatings() {
        driver.addRating(5.0);
        driver.addRating(4.0);
        driver.addRating(3.0);
        
        assertEquals(3, driver.getTotalRatings());
        assertEquals(4.0, driver.getAverageRating(), 0.01);
    }

    @Test
    void testAddInvalidRating() {
        assertThrows(IllegalArgumentException.class, () -> {
            driver.addRating(0.5);
        });
        
        assertThrows(IllegalArgumentException.class, () -> {
            driver.addRating(5.5);
        });
    }
}

