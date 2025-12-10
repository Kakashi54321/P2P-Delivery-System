package com.flipkart.delivery.service;

import com.flipkart.delivery.model.Driver;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for generating driver dashboards and statistics
 * Strategy Pattern: Different ranking strategies can be applied
 */
public class DashboardService {

    /**
     * Strategy interface for ranking drivers
     */
    public interface RankingStrategy {
        List<Driver> rankDrivers(List<Driver> drivers, int topN);
    }

    /**
     * Rank drivers by number of completed deliveries
     */
    public static class DeliveryCountRankingStrategy implements RankingStrategy {
        @Override
        public List<Driver> rankDrivers(List<Driver> drivers, int topN) {
            return drivers.stream()
                .sorted(Comparator.comparingInt(Driver::getTotalDeliveries).reversed())
                .limit(topN)
                .collect(Collectors.toList());
        }
    }

    /**
     * Rank drivers by average rating
     */
    public static class RatingRankingStrategy implements RankingStrategy {
        @Override
        public List<Driver> rankDrivers(List<Driver> drivers, int topN) {
            return drivers.stream()
                .filter(d -> d.getTotalRatings() > 0) // Only include rated drivers
                .sorted(Comparator.comparingDouble(Driver::getAverageRating).reversed())
                .limit(topN)
                .collect(Collectors.toList());
        }
    }

    /**
     * Rank drivers by combined score (deliveries + rating)
     */
    public static class CombinedRankingStrategy implements RankingStrategy {
        @Override
        public List<Driver> rankDrivers(List<Driver> drivers, int topN) {
            return drivers.stream()
                .sorted((d1, d2) -> {
                    // Score = deliveries * 10 + average rating
                    double score1 = d1.getTotalDeliveries() * 10.0 + d1.getAverageRating();
                    double score2 = d2.getTotalDeliveries() * 10.0 + d2.getAverageRating();
                    return Double.compare(score2, score1);
                })
                .limit(topN)
                .collect(Collectors.toList());
        }
    }

    private RankingStrategy currentStrategy;

    public DashboardService() {
        this.currentStrategy = new DeliveryCountRankingStrategy(); // Default strategy
    }

    /**
     * Set the ranking strategy
     */
    public void setRankingStrategy(RankingStrategy strategy) {
        this.currentStrategy = strategy;
    }

    /**
     * Get top N drivers based on current strategy
     */
    public List<Driver> getTopDrivers(List<Driver> allDrivers, int topN) {
        if (allDrivers == null || allDrivers.isEmpty()) {
            return new ArrayList<>();
        }
        return currentStrategy.rankDrivers(new ArrayList<>(allDrivers), topN);
    }

    /**
     * Display dashboard with driver statistics
     */
    public void displayDashboard(List<Driver> allDrivers, int topN) {
        System.out.println("\n========== DRIVER DASHBOARD ==========");
        
        // Top by deliveries
        setRankingStrategy(new DeliveryCountRankingStrategy());
        List<Driver> topByDeliveries = getTopDrivers(allDrivers, topN);
        System.out.println("\nTop " + topN + " Drivers by Deliveries:");
        for (int i = 0; i < topByDeliveries.size(); i++) {
            Driver d = topByDeliveries.get(i);
            System.out.println(String.format("%d. %s - %d deliveries", 
                i + 1, d.getName(), d.getTotalDeliveries()));
        }

        // Top by rating
        setRankingStrategy(new RatingRankingStrategy());
        List<Driver> topByRating = getTopDrivers(allDrivers, topN);
        System.out.println("\nTop " + topN + " Drivers by Rating:");
        for (int i = 0; i < topByRating.size(); i++) {
            Driver d = topByRating.get(i);
            System.out.println(String.format("%d. %s - %.2f stars (%d ratings)", 
                i + 1, d.getName(), d.getAverageRating(), d.getTotalRatings()));
        }

        // Top by combined score
        setRankingStrategy(new CombinedRankingStrategy());
        List<Driver> topByCombined = getTopDrivers(allDrivers, topN);
        System.out.println("\nTop " + topN + " Drivers by Combined Score:");
        for (int i = 0; i < topByCombined.size(); i++) {
            Driver d = topByCombined.get(i);
            double score = d.getTotalDeliveries() * 10.0 + d.getAverageRating();
            System.out.println(String.format("%d. %s - Score: %.2f (Deliveries: %d, Rating: %.2f)", 
                i + 1, d.getName(), score, d.getTotalDeliveries(), d.getAverageRating()));
        }
        
        System.out.println("======================================\n");
    }
}

