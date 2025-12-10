package com.flipkart.delivery;

import com.flipkart.delivery.exception.InvalidOperationException;
import com.flipkart.delivery.exception.ResourceNotFoundException;
import com.flipkart.delivery.model.*;
import com.flipkart.delivery.service.*;
import com.flipkart.delivery.service.notification.CompositeNotificationService;
import com.flipkart.delivery.service.notification.EmailNotificationService;
import com.flipkart.delivery.service.notification.NotificationService;
import com.flipkart.delivery.service.notification.SmsNotificationService;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

/**
 * Main Facade for the P2P Delivery System
 * Facade Pattern: Provides simplified interface to complex subsystems
 * Thread-safe using ConcurrentHashMap and ReadWriteLocks
 */
public class DeliverySystem {
    // Thread-safe data stores using ConcurrentHashMap
    private final Map<String, Customer> customers;
    private final Map<String, Driver> drivers;
    private final Map<String, Item> items;
    private final Map<String, Order> orders;

    // Services
    private final OrderAssignmentService assignmentService;
    private final NotificationService notificationService;
    private final RatingService ratingService;
    private final DashboardService dashboardService;
    private final OrderTimeoutService timeoutService;

    // Lock for driver list operations
    private final ReentrantReadWriteLock driverLock;

    public DeliverySystem() {
        this(30 * 60); // Default 30 minutes timeout
    }

    public DeliverySystem(long timeoutSeconds) {
        this.customers = new ConcurrentHashMap<>();
        this.drivers = new ConcurrentHashMap<>();
        this.items = new ConcurrentHashMap<>();
        this.orders = new ConcurrentHashMap<>();
        this.driverLock = new ReentrantReadWriteLock();

        // Initialize notification service with multiple channels
        CompositeNotificationService compositeNotification = new CompositeNotificationService();
        compositeNotification.addNotificationService(new EmailNotificationService());
        compositeNotification.addNotificationService(new SmsNotificationService());
        this.notificationService = compositeNotification;

        this.assignmentService = new OrderAssignmentService(notificationService);
        this.ratingService = new RatingService();
        this.dashboardService = new DashboardService();
        
        // Initialize timeout service with callback
        this.timeoutService = new OrderTimeoutService(timeoutSeconds, this::cancelOrderInternal);

        // Initialize with predefined items
        initializePredefinedItems();
    }

    /**
     * Initialize predefined items that can be delivered
     */
    private void initializePredefinedItems() {
        addItem(new Item("ITEM001", "Documents", "Important documents and papers"));
        addItem(new Item("ITEM002", "Small Package", "Small parcel up to 2kg"));
        addItem(new Item("ITEM003", "Food", "Food delivery"));
        addItem(new Item("ITEM004", "Medicine", "Medicine and medical supplies"));
        addItem(new Item("ITEM005", "Electronics", "Small electronic items"));
        addItem(new Item("ITEM006", "Clothes", "Clothing items"));
        addItem(new Item("ITEM007", "Books", "Books and magazines"));
    }

    private void addItem(Item item) {
        items.put(item.getId(), item);
    }

    // ============= ONBOARDING OPERATIONS =============

    /**
     * Onboard a new customer
     */
    public Customer onboardCustomer(String customerId, String customerName) {
        if (customers.containsKey(customerId)) {
            throw new InvalidOperationException("Customer with ID " + customerId + " already exists");
        }
        Customer customer = new Customer(customerId, customerName);
        customers.put(customerId, customer);
        System.out.println("[ONBOARD] Customer: " + customer);
        return customer;
    }

    /**
     * Onboard a new driver
     */
    public Driver onboardDriver(String driverId, String driverName) {
        if (drivers.containsKey(driverId)) {
            throw new InvalidOperationException("Driver with ID " + driverId + " already exists");
        }
        Driver driver = new Driver(driverId, driverName);
        driverLock.writeLock().lock();
        try {
            drivers.put(driverId, driver);
        } finally {
            driverLock.writeLock().unlock();
        }
        System.out.println("[ONBOARD] Driver: " + driver);
        return driver;
    }

    // ============= ORDER OPERATIONS =============

    /**
     * Create a new order
     * Auto-assigns to available driver or queues for later assignment
     */
    public Order createOrder(String customerId, String itemId) {
        Customer customer = customers.get(customerId);
        if (customer == null) {
            throw new ResourceNotFoundException("Customer not found: " + customerId);
        }

        Item item = items.get(itemId);
        if (item == null) {
            throw new ResourceNotFoundException("Item not found: " + itemId);
        }

        Order order = new Order(customer, item);
        orders.put(order.getId(), order);

        System.out.println("[CREATE] Order: " + order);
        notificationService.notifyOrderCreated(customerId, order.getId());

        // Schedule timeout for auto-cancellation
        timeoutService.scheduleOrderTimeout(order);

        // Try to assign to an available driver immediately
        boolean assigned = tryAssignToAvailableDriver(order);
        
        if (!assigned) {
            // Add to pending queue if no driver available
            assignmentService.addToPendingQueue(order);
            System.out.println("[QUEUE] Order " + order.getId() + " added to pending queue");
        }

        return order;
    }

    /**
     * Try to assign order to any available driver
     */
    private boolean tryAssignToAvailableDriver(Order order) {
        driverLock.readLock().lock();
        try {
            for (Driver driver : drivers.values()) {
                if (driver.getStatus() == DriverStatus.AVAILABLE) {
                    if (assignmentService.assignOrderToDriver(order, driver)) {
                        System.out.println("[ASSIGN] Order " + order.getId() + 
                            " assigned to driver " + driver.getName());
                        return true;
                    }
                }
            }
            return false;
        } finally {
            driverLock.readLock().unlock();
        }
    }

    /**
     * Cancel an order (internal method used by timeout service)
     */
    private void cancelOrderInternal(Order order) {
        if (order == null) {
            return;
        }

        synchronized (order) {
            OrderStatus oldStatus = order.getStatus();
            boolean cancelled = order.cancel();
            
            if (cancelled) {
                System.out.println("[CANCEL] Order " + order.getId() + 
                    " cancelled (was in " + oldStatus + " state)");
                
                // If was assigned, free up the driver
                Driver assignedDriver = order.getAssignedDriver();
                if (assignedDriver != null) {
                    assignedDriver.markAvailable();
                    notificationService.notifyDriverOrderCancelled(
                        assignedDriver.getId(), order.getId()
                    );
                    
                    // Try to assign pending orders to now-available driver
                    assignmentService.assignPendingOrdersToDriver(assignedDriver);
                }
                
                // Remove from pending queue if present
                assignmentService.removeCancelledOrder(order);
                
                // Notify customer
                notificationService.notifyOrderCancelled(
                    order.getCustomer().getId(), order.getId()
                );
                
                // Cancel timeout schedule
                timeoutService.cancelTimeout(order.getId());
            }
        }
    }

    /**
     * Cancel an order by customer
     */
    public void cancelOrder(String orderId) {
        Order order = orders.get(orderId);
        if (order == null) {
            throw new ResourceNotFoundException("Order not found: " + orderId);
        }

        if (!order.canBeCancelled()) {
            throw new InvalidOperationException(
                "Order cannot be cancelled in " + order.getStatus() + " state. " +
                "Orders can only be cancelled before pickup."
            );
        }

        cancelOrderInternal(order);
    }

    // ============= DRIVER OPERATIONS =============

    /**
     * Driver picks up an assigned order
     */
    public void pickupOrder(String driverId, String orderId) {
        Driver driver = drivers.get(driverId);
        if (driver == null) {
            throw new ResourceNotFoundException("Driver not found: " + driverId);
        }

        Order order = orders.get(orderId);
        if (order == null) {
            throw new ResourceNotFoundException("Order not found: " + orderId);
        }

        // Verify driver is assigned to this order
        if (!orderId.equals(driver.getCurrentOrderId())) {
            throw new InvalidOperationException(
                "Driver " + driverId + " is not assigned to order " + orderId
            );
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOperationException(
                "Cannot pickup cancelled order " + orderId
            );
        }

        boolean pickedUp = order.markPickedUp();
        if (!pickedUp) {
            throw new InvalidOperationException(
                "Order " + orderId + " cannot be picked up in " + order.getStatus() + " state"
            );
        }

        // Cancel the timeout schedule as order is now picked up
        timeoutService.cancelTimeout(orderId);

        System.out.println("[PICKUP] Driver " + driver.getName() + 
            " picked up order " + orderId);
        notificationService.notifyOrderPickedUp(
            order.getCustomer().getId(), driverId, orderId
        );
    }

    /**
     * Driver marks order as delivered
     */
    public void completeOrder(String driverId, String orderId) {
        Driver driver = drivers.get(driverId);
        if (driver == null) {
            throw new ResourceNotFoundException("Driver not found: " + driverId);
        }

        Order order = orders.get(orderId);
        if (order == null) {
            throw new ResourceNotFoundException("Order not found: " + orderId);
        }

        // Verify driver is assigned to this order
        if (!orderId.equals(driver.getCurrentOrderId())) {
            throw new InvalidOperationException(
                "Driver " + driverId + " is not assigned to order " + orderId
            );
        }

        boolean delivered = order.markDelivered();
        if (!delivered) {
            throw new InvalidOperationException(
                "Order " + orderId + " cannot be delivered in " + order.getStatus() + " state"
            );
        }

        // Update driver statistics and make available
        driver.incrementDeliveries();
        driver.markAvailable();

        System.out.println("[DELIVER] Driver " + driver.getName() + 
            " delivered order " + orderId);
        notificationService.notifyOrderDelivered(
            order.getCustomer().getId(), driverId, orderId
        );

        // Try to assign pending orders to now-available driver
        int assigned = assignmentService.assignPendingOrdersToDriver(driver);
        if (assigned > 0) {
            System.out.println("[ASSIGN] Assigned " + assigned + 
                " pending order(s) to driver " + driver.getName());
        }
    }

    // ============= STATUS OPERATIONS =============

    /**
     * Get order status
     */
    public String getOrderStatus(String orderId) {
        Order order = orders.get(orderId);
        if (order == null) {
            throw new ResourceNotFoundException("Order not found: " + orderId);
        }

        StringBuilder status = new StringBuilder();
        status.append("\n===== ORDER STATUS =====\n");
        status.append("Order ID: ").append(order.getId()).append("\n");
        status.append("Customer: ").append(order.getCustomer().getName()).append("\n");
        status.append("Item: ").append(order.getItem().getName()).append("\n");
        status.append("Status: ").append(order.getStatus()).append("\n");
        status.append("Created At: ").append(order.getCreatedAt()).append("\n");
        
        if (order.getAssignedDriver() != null) {
            status.append("Assigned Driver: ").append(order.getAssignedDriver().getName()).append("\n");
            status.append("Assigned At: ").append(order.getAssignedAt()).append("\n");
        }
        
        if (order.getPickedUpAt() != null) {
            status.append("Picked Up At: ").append(order.getPickedUpAt()).append("\n");
        }
        
        if (order.getDeliveredAt() != null) {
            status.append("Delivered At: ").append(order.getDeliveredAt()).append("\n");
        }
        
        if (order.getCancelledAt() != null) {
            status.append("Cancelled At: ").append(order.getCancelledAt()).append("\n");
        }
        
        status.append("========================\n");
        return status.toString();
    }

    /**
     * Get driver status
     */
    public String getDriverStatus(String driverId) {
        Driver driver = drivers.get(driverId);
        if (driver == null) {
            throw new ResourceNotFoundException("Driver not found: " + driverId);
        }

        StringBuilder status = new StringBuilder();
        status.append("\n===== DRIVER STATUS =====\n");
        status.append("Driver ID: ").append(driver.getId()).append("\n");
        status.append("Name: ").append(driver.getName()).append("\n");
        status.append("Status: ").append(driver.getStatus()).append("\n");
        status.append("Current Order: ").append(
            driver.getCurrentOrderId() != null ? driver.getCurrentOrderId() : "None"
        ).append("\n");
        status.append("Total Deliveries: ").append(driver.getTotalDeliveries()).append("\n");
        status.append("Average Rating: ").append(
            String.format("%.2f", driver.getAverageRating())
        ).append(" (").append(driver.getTotalRatings()).append(" ratings)\n");
        status.append("=========================\n");
        return status.toString();
    }

    /**
     * Get system status - overview of all orders and drivers
     */
    public String getSystemStatus() {
        StringBuilder status = new StringBuilder();
        status.append("\n========== SYSTEM STATUS ==========\n");
        
        // Order statistics
        Map<OrderStatus, Long> orderStatusCount = orders.values().stream()
            .collect(Collectors.groupingBy(Order::getStatus, Collectors.counting()));
        
        status.append("\n----- ORDER STATISTICS -----\n");
        status.append("Total Orders: ").append(orders.size()).append("\n");
        for (OrderStatus orderStatus : OrderStatus.values()) {
            status.append(orderStatus).append(": ")
                .append(orderStatusCount.getOrDefault(orderStatus, 0L)).append("\n");
        }
        status.append("Pending Queue: ").append(assignmentService.getPendingOrderCount()).append("\n");

        // Driver statistics
        driverLock.readLock().lock();
        try {
            long availableDrivers = drivers.values().stream()
                .filter(d -> d.getStatus() == DriverStatus.AVAILABLE)
                .count();
            long busyDrivers = drivers.values().stream()
                .filter(d -> d.getStatus() == DriverStatus.BUSY)
                .count();

            status.append("\n----- DRIVER STATISTICS -----\n");
            status.append("Total Drivers: ").append(drivers.size()).append("\n");
            status.append("Available: ").append(availableDrivers).append("\n");
            status.append("Busy: ").append(busyDrivers).append("\n");
        } finally {
            driverLock.readLock().unlock();
        }

        status.append("\n----- CUSTOMER STATISTICS -----\n");
        status.append("Total Customers: ").append(customers.size()).append("\n");

        status.append("\n----- ITEM CATALOG -----\n");
        status.append("Available Items: ").append(items.size()).append("\n");
        for (Item item : items.values()) {
            status.append("  - ").append(item.getId()).append(": ")
                .append(item.getName()).append("\n");
        }

        status.append("===================================\n");
        return status.toString();
    }

    // ============= BONUS FEATURES =============

    /**
     * Rate a driver for a delivered order
     */
    public void rateDriver(String orderId, double rating) {
        Order order = orders.get(orderId);
        if (order == null) {
            throw new ResourceNotFoundException("Order not found: " + orderId);
        }
        ratingService.rateDriver(order, rating);
    }

    /**
     * Display driver dashboard
     */
    public void showDriverDashboard(int topN) {
        driverLock.readLock().lock();
        try {
            dashboardService.displayDashboard(new ArrayList<>(drivers.values()), topN);
        } finally {
            driverLock.readLock().unlock();
        }
    }

    /**
     * Get available items
     */
    public List<Item> getAvailableItems() {
        return new ArrayList<>(items.values());
    }

    /**
     * Shutdown the system (cleanup resources)
     */
    public void shutdown() {
        timeoutService.shutdown();
    }

    // ============= GETTERS FOR TESTING =============

    public Map<String, Order> getOrders() {
        return new HashMap<>(orders);
    }

    public Map<String, Driver> getDrivers() {
        driverLock.readLock().lock();
        try {
            return new HashMap<>(drivers);
        } finally {
            driverLock.readLock().unlock();
        }
    }

    public int getPendingOrderCount() {
        return assignmentService.getPendingOrderCount();
    }
}

