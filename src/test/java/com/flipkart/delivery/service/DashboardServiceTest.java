package com.flipkart.delivery.service;

import com.flipkart.delivery.model.Driver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DashboardServiceTest {
    private DashboardService dashboardService;
    private List<Driver> drivers;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardService();
        drivers = new ArrayList<>();
        
        // Create drivers with different stats
        Driver driver1 = new Driver("D001", "Driver One");
        driver1.incrementDeliveries();
        driver1.incrementDeliveries();
        driver1.incrementDeliveries();
        driver1.addRating(5.0);
        driver1.addRating(4.5);
        
        Driver driver2 = new Driver("D002", "Driver Two");
        driver2.incrementDeliveries();
        driver2.incrementDeliveries();
        driver2.addRating(4.0);
        driver2.addRating(4.0);
        
        Driver driver3 = new Driver("D003", "Driver Three");
        driver3.incrementDeliveries();
        driver3.addRating(5.0);
        driver3.addRating(5.0);
        driver3.addRating(5.0);
        
        drivers.add(driver1);
        drivers.add(driver2);
        drivers.add(driver3);
    }

    @Test
    void testGetTopDriversByDeliveryCount() {
        dashboardService.setRankingStrategy(new DashboardService.DeliveryCountRankingStrategy());
        
        List<Driver> topDrivers = dashboardService.getTopDrivers(drivers, 2);
        
        assertEquals(2, topDrivers.size());
        assertEquals("Driver One", topDrivers.get(0).getName()); // 3 deliveries
        assertEquals("Driver Two", topDrivers.get(1).getName()); // 2 deliveries
    }

    @Test
    void testGetTopDriversByRating() {
        dashboardService.setRankingStrategy(new DashboardService.RatingRankingStrategy());
        
        List<Driver> topDrivers = dashboardService.getTopDrivers(drivers, 2);
        
        assertEquals(2, topDrivers.size());
        assertEquals("Driver Three", topDrivers.get(0).getName()); // 5.0 rating
        assertEquals("Driver One", topDrivers.get(1).getName()); // 4.75 rating
    }

    @Test
    void testGetTopDriversByCombinedScore() {
        dashboardService.setRankingStrategy(new DashboardService.CombinedRankingStrategy());
        
        List<Driver> topDrivers = dashboardService.getTopDrivers(drivers, 3);
        
        assertEquals(3, topDrivers.size());
        // Combined score = deliveries * 10 + rating
        // Driver One: 3*10 + 4.75 = 34.75
        // Driver Two: 2*10 + 4.0 = 24.0
        // Driver Three: 1*10 + 5.0 = 15.0
        assertEquals("Driver One", topDrivers.get(0).getName());
    }

    @Test
    void testGetTopDriversWithEmptyList() {
        List<Driver> topDrivers = dashboardService.getTopDrivers(new ArrayList<>(), 5);
        
        assertTrue(topDrivers.isEmpty());
    }

    @Test
    void testGetTopDriversWithNull() {
        List<Driver> topDrivers = dashboardService.getTopDrivers(null, 5);
        
        assertTrue(topDrivers.isEmpty());
    }

    @Test
    void testDisplayDashboard() {
        // Should not throw exception
        assertDoesNotThrow(() -> dashboardService.displayDashboard(drivers, 3));
    }

    @Test
    void testRatingRankingStrategyFiltersUnratedDrivers() {
        Driver unratedDriver = new Driver("D004", "Unrated Driver");
        unratedDriver.incrementDeliveries();
        drivers.add(unratedDriver);
        
        dashboardService.setRankingStrategy(new DashboardService.RatingRankingStrategy());
        List<Driver> topDrivers = dashboardService.getTopDrivers(drivers, 5);
        
        assertEquals(3, topDrivers.size()); // Should not include unrated driver
        assertFalse(topDrivers.contains(unratedDriver));
    }
}

