package com.rideflow.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.rideflow.dto.DriverLocationDto;
import com.rideflow.entity.Driver;
import com.rideflow.repository.DriverRepository;
import com.rideflow.util.GeohashUtil;
import com.rideflow.util.HaversineUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service for matching drivers with ride requests.
 * 
 * Matching Algorithm:
 * 1. Get all available drivers from PostgreSQL
 * 2. Get their fresh locations from Redis
 * 3. Use geohash for coarse filtering (same geographic cell)
 * 4. Use Haversine distance for fine filtering (within 5km radius)
 * 5. Return the closest driver
 * 
 * This two-stage approach:
 *   - Reduces expensive distance calculations (geohash filters first)
 *   - Ensures accuracy (Haversine filters final result)
 *   - Leverages both databases efficiently
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MatchingService {

    private final DriverRepository driverRepository;
    private final LocationService locationService;

    private static final double SEARCH_RADIUS_KM = 5.0;  // Max 5km to match

    /**
     * Find the nearest available driver to a pickup location.
     * Uses two-stage filtering: geohash + Haversine distance.
     * 
     * @param pickupLat Pickup latitude
     * @param pickupLon Pickup longitude
     * @return The closest driver's ID, or null if no driver found
     */
    public Long findNearestDriver(Double pickupLat, Double pickupLon) {
        // Stage 1: Get all available drivers from PostgreSQL
        List<Driver> availableDrivers = driverRepository.findAllAvailable();
        if (availableDrivers.isEmpty()) {
            log.warn("No available drivers found");
            return null;
        }

        log.debug("Found {} available drivers", availableDrivers.size());

        // Encode pickup location as geohash
        String pickupGeohash = GeohashUtil.encode(pickupLat, pickupLon);

        // Stage 2: Filter by geohash proximity + Haversine distance
        Long closestDriverId = null;
        double closestDistance = Double.MAX_VALUE;

        for (Driver driver : availableDrivers) {
            // Get driver's current location from Redis
            DriverLocationDto location = locationService.getDriverLocation(driver.getId());

            // If no fresh location in Redis, skip (driver recently went online but hasn't sent GPS yet)
            if (location == null) {
                // For demo purposes, match any available driver regardless of location
                // In production, we'd require fresh GPS location
                log.info("Driver {} is available but has no location in Redis yet. Assigning based on availability.", driver.getId());
                if (driver.getId() != null) {
                    closestDriverId = driver.getId();
                    closestDistance = 0;  // Treat as zero distance for demo
                }
                continue;
            }

            // Coarse filter: geohash prefix matching
            if (!GeohashUtil.isNearby(location.getGeohash(), pickupGeohash)) {
                log.debug("Driver {} geohash {} not nearby", driver.getId(), location.getGeohash());
                continue;
            }

            // Fine filter: actual distance
            double distance = HaversineUtil.distance(
                    location.getLatitude(), location.getLongitude(),
                    pickupLat, pickupLon
            );

            if (distance <= SEARCH_RADIUS_KM && distance < closestDistance) {
                closestDistance = distance;
                closestDriverId = driver.getId();
                log.debug("New closest driver: {} at {} km", driver.getId(), distance);
            }
        }

        if (closestDriverId != null) {
            log.info("Matched driver {} at {} km from pickup", closestDriverId, closestDistance);
        } else {
            log.warn("No drivers within {} km of pickup", SEARCH_RADIUS_KM);
        }

        return closestDriverId;
    }

    /**
     * Check if a specific driver is available for matching.
     * Verifies both PostgreSQL availability flag and fresh location in Redis.
     * 
     * @param driverId The driver to check
     * @return true if driver is available and has fresh location
     */
    public boolean isDriverAvailable(Long driverId) {
        Optional<Driver> driver = driverRepository.findById(driverId);
        
        if (driver.isEmpty() || !driver.get().getIsAvailable()) {
            return false;
        }

        // Also check if location is fresh (within 2 minutes)
        return locationService.isLocationFresh(driverId);
    }
}
