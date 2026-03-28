package com.rideflow.service;

import com.rideflow.entity.Driver;
import com.rideflow.repository.DriverRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

/**
 * Service for driver-related operations.
 * Manages driver registration, availability status, and profile updates.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DriverService {

    private final DriverRepository driverRepository;
    private final LocationService locationService;

    /**
     * Register a new driver.
     * 
     * @param name Driver's full name
     * @param email Driver's email (must be unique)
     * @param phone Driver's phone number (must be unique)
     * @param licenseNumber Driver's license number
     * @return Created Driver entity
     */
    @Transactional
    public Driver registerDriver(String name, String email, String phone, String licenseNumber) {
        if (driverRepository.existsByEmail(email)) {
            log.error("Email {} already registered", email);
            return null;
        }

        Driver driver = Driver.builder()
                .name(name)
                .email(email)
                .phone(phone)
                .licenseNumber(licenseNumber)
                .isAvailable(false)  // Driver starts unavailable until they go online
                .totalTrips(0L)
                .rating(5.0)
                .build();

        driver = driverRepository.save(driver);
        log.info("Registered new driver: {} (ID: {})", name, driver.getId());

        return driver;
    }

    /**
     * Get a driver by ID.
     * 
     * @param driverId The driver's ID
     * @return Driver entity, or null if not found
     */
    public Driver getDriver(Long driverId) {
        return driverRepository.findById(driverId).orElse(null);
    }

    /**
     * Set driver's availability status.
     * When driver comes online, mark as available.
     * When driver goes offline, mark as unavailable and delete location from Redis.
     * 
     * @param driverId The driver's ID
     * @param isAvailable true if driver is online and available
     * @return Updated Driver entity
     */
    @Transactional
    public Driver setDriverAvailability(Long driverId, Boolean isAvailable) {
        Optional<Driver> driverOpt = driverRepository.findById(driverId);
        if (driverOpt.isEmpty()) {
            log.error("Driver {} not found", driverId);
            return null;
        }

        Driver driver = driverOpt.get();
        driver.setIsAvailable(isAvailable);
        driver = driverRepository.save(driver);

        if (!isAvailable) {
            // Clean up location in Redis when driver goes offline
            locationService.deleteDriverLocation(driverId);
        }

        log.info("Driver {} availability set to {}", driverId, isAvailable);
        return driver;
    }

    /**
     * Update driver rating (e.g., after each completed trip).
     * Simple averaging: new_rating = (old_rating * trip_count + new_rating) / (trip_count + 1)
     * 
     * @param driverId The driver's ID
     * @param rideRating Rating for this specific ride (1-5 stars)
     */
    @Transactional
    public void updateDriverRating(Long driverId, Double rideRating) {
        Optional<Driver> driverOpt = driverRepository.findById(driverId);
        if (driverOpt.isEmpty()) {
            log.error("Driver {} not found", driverId);
            return;
        }

        Driver driver = driverOpt.get();
        double oldRating = driver.getRating();
        long tripCount = driver.getTotalTrips();

        // Calculate weighted average
        double newRating = (oldRating * tripCount + rideRating) / (tripCount + 1);
        newRating = Math.round(newRating * 10.0) / 10.0;  // Round to 1 decimal place

        driver.setRating(newRating);
        driverRepository.save(driver);

        log.info("Updated driver {} rating to {} (was: {})", driverId, newRating, oldRating);
    }
}
