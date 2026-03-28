package com.rideflow.controller;

import com.rideflow.dto.DriverLocationDto;
import com.rideflow.service.LocationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for driver location updates and tracking.
 * Handles real-time driver location persistence in Redis.
 * 
 * API Endpoints:
 * - POST /api/locations/update - Update driver location
 * - GET /api/locations/{driverId} - Get driver's current location
 */
@Slf4j
@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
public class LocationController {

    private final LocationService locationService;

    /**
     * POST /api/locations/update
     * Update a driver's current location.
     * Called frequently (every 10 seconds) from driver frontend.
     * Location is stored in Redis with 5-minute TTL for auto-cleanup.
     * 
     * Request body: DriverLocationDto with latitude and longitude
     * Response: Success message
     * 
     * Example request:
     * {
     *   "driverId": 1,
     *   "latitude": 40.7128,
     *   "longitude": -74.0060
     * }
     */
    @PostMapping("/update")
    public ResponseEntity<?> updateLocation(@RequestBody DriverLocationDto locationDto) {
        try {
            // LocationService will handle geohash encoding
            locationService.updateDriverLocation(
                    locationDto.getDriverId(),
                    locationDto.getLatitude(),
                    locationDto.getLongitude()
            );

            return ResponseEntity.ok("Location updated successfully");
        } catch (Exception e) {
            log.error("Error updating location: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Error updating location: " + e.getMessage());
        }
    }

    /**
     * GET /api/locations/{driverId}
     * Get current location of a driver.
     * Returns null if driver's location is stale (>5 minutes) or not found.
     * 
     * Response: DriverLocationDto with coordinates and timestamp
     */
    @GetMapping("/{driverId}")
    public ResponseEntity<?> getLocation(@PathVariable Long driverId) {
        try {
            DriverLocationDto location = locationService.getDriverLocation(driverId);
            
            if (location == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Location not found for driver: " + driverId);
            }

            return ResponseEntity.ok(location);
        } catch (Exception e) {
            log.error("Error fetching location: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching location: " + e.getMessage());
        }
    }
}
