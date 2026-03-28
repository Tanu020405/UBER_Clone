package com.rideflow.controller;

import com.rideflow.entity.Driver;
import com.rideflow.service.DriverService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for driver management endpoints.
 * Handles driver registration, availability, and profile updates.
 * 
 * API Endpoints:
 * - POST /api/drivers/register - Register a new driver
 * - GET /api/drivers/{driverId} - Get driver profile
 * - POST /api/drivers/{driverId}/availability - Set driver availability
 * - POST /api/drivers/{driverId}/rating - Update driver rating
 */
@Slf4j
@RestController
@RequestMapping("/api/drivers")
@RequiredArgsConstructor
public class DriverController {

    private final DriverService driverService;

    /**
     * POST /api/drivers/register
     * Register a new driver.
     * 
     * Request body:
     * {
     *   "name": "John Doe",
     *   "email": "john@example.com",
     *   "phone": "+1234567890",
     *   "licenseNumber": "DL123456"
     * }
     * 
     * Response: Created Driver entity with ID
     */
    @PostMapping("/register")
    public ResponseEntity<?> registerDriver(@RequestBody DriverRegistrationRequest request) {
        try {
            Driver driver = driverService.registerDriver(
                    request.getName(),
                    request.getEmail(),
                    request.getPhone(),
                    request.getLicenseNumber()
            );

            if (driver == null) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body("Email already registered");
            }

            return ResponseEntity.status(HttpStatus.CREATED).body(driver);
        } catch (Exception e) {
            log.error("Error registering driver: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Error registering driver: " + e.getMessage());
        }
    }

    /**
     * GET /api/drivers/{driverId}
     * Get driver profile information.
     * 
     * Response: Driver entity with all profile details
     */
    @GetMapping("/{driverId}")
    public ResponseEntity<?> getDriver(@PathVariable Long driverId) {
        try {
            Driver driver = driverService.getDriver(driverId);
            
            if (driver == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Driver not found");
            }

            return ResponseEntity.ok(driver);
        } catch (Exception e) {
            log.error("Error fetching driver: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching driver: " + e.getMessage());
        }
    }

    /**
     * POST /api/drivers/{driverId}/availability
     * Set driver's availability status.
     * When isAvailable=true, driver comes online.
     * When isAvailable=false, driver goes offline (location deleted from Redis).
     * 
     * Request body:
     * {
     *   "isAvailable": true
     * }
     * 
     * Response: Updated Driver entity
     */
    @PostMapping("/{driverId}/availability")
    public ResponseEntity<?> setAvailability(
            @PathVariable Long driverId,
            @RequestBody AvailabilityRequest request) {
        try {
            Driver driver = driverService.setDriverAvailability(driverId, request.getIsAvailable());
            
            if (driver == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Driver not found");
            }

            return ResponseEntity.ok(driver);
        } catch (Exception e) {
            log.error("Error updating availability: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error updating availability: " + e.getMessage());
        }
    }

    /**
     * POST /api/drivers/{driverId}/rating
     * Update driver rating after a completed trip.
     * Rating is averaged over all completed trips.
     * 
     * Request body:
     * {
     *   "rating": 4.5
     * }
     * 
     * Response: Success message
     */
    @PostMapping("/{driverId}/rating")
    public ResponseEntity<?> updateRating(
            @PathVariable Long driverId,
            @RequestBody RatingRequest request) {
        try {
            driverService.updateDriverRating(driverId, request.getRating());
            return ResponseEntity.ok("Rating updated successfully");
        } catch (Exception e) {
            log.error("Error updating rating: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error updating rating: " + e.getMessage());
        }
    }

    // ============ Inner Classes for Request DTOs ============

    @lombok.Data
    public static class DriverRegistrationRequest {
        private String name;
        private String email;
        private String phone;
        private String licenseNumber;
    }

    @lombok.Data
    public static class AvailabilityRequest {
        private Boolean isAvailable;
    }

    @lombok.Data
    public static class RatingRequest {
        private Double rating;
    }
}
