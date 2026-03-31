package com.rideflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rideflow.dto.DriverLocationDto;
import com.rideflow.entity.Driver;
import com.rideflow.repository.DriverRepository;
import com.rideflow.util.GeohashUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import java.util.concurrent.TimeUnit;
import java.util.Optional;

/**
 * Service for managing driver locations in Redis.
 * 
 * Why Redis instead of PostgreSQL?
 * - Driver locations are constantly updating (every few seconds)
 * - We need FAST spatial queries (geohash-based matching)
 * - Locations are temporary (TTL-based expiry)
 * - PostgreSQL would become a bottleneck with frequent updates
 * 
 * Data structure in Redis:
 *   Key: "driver:location:{driverId}"
 *   Value: JSON-serialized DriverLocationDto
 *   TTL: 5 minutes (stale locations are auto-deleted)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LocationService {

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;
    private final DriverRepository driverRepository;

    private static final String LOCATION_KEY_PREFIX = "driver:location:";
    private static final long LOCATION_TTL_MINUTES = 5;  // Stale location cleanup

    /**
     * Update a driver's location in Redis.
     * This is called frequently (every ~4 seconds from driver frontend).
     * Also updates currentGeohash in PostgreSQL for reference.
     * 
     * @param driverId The driver's ID
     * @param latitude Current latitude
     * @param longitude Current longitude
     */
    public void updateDriverLocation(Long driverId, Double latitude, Double longitude) {
        try {
            // Pre-compute geohash for efficient spatial queries later
            String geohash = GeohashUtil.encode(latitude, longitude);

            // Create location DTO
            DriverLocationDto locationDto = new DriverLocationDto();
            locationDto.setDriverId(driverId);
            locationDto.setLatitude(latitude);
            locationDto.setLongitude(longitude);
            locationDto.setTimestamp(System.currentTimeMillis());
            locationDto.setGeohash(geohash);

            // Serialize to JSON and store in Redis
            String json = objectMapper.writeValueAsString(locationDto);
            String key = LOCATION_KEY_PREFIX + driverId;
            
            // SET with expiry (TTL)
            redisTemplate.opsForValue().set(
                    key,
                    json,
                    LOCATION_TTL_MINUTES,
                    TimeUnit.MINUTES
            );

            // Also update currentGeohash in PostgreSQL for reference
            Optional<Driver> driverOpt = driverRepository.findById(driverId);
            if (driverOpt.isPresent()) {
                Driver driver = driverOpt.get();
                driver.setCurrentGeohash(geohash);
                driverRepository.save(driver);
            }

            log.debug("Updated driver {} location: {}, {} (geohash: {})", 
                    driverId, latitude, longitude, geohash);
        } catch (Exception e) {
            log.error("Error updating driver location for driver {}: {}", driverId, e.getMessage());
        }
    }

    /**
     * Get a driver's current location from Redis.
     * 
     * @param driverId The driver's ID
     * @return DriverLocationDto with current coordinates, or null if not found
     */
    public DriverLocationDto getDriverLocation(Long driverId) {
        try {
            String key = LOCATION_KEY_PREFIX + driverId;
            String json = redisTemplate.opsForValue().get(key);
            
            if (json == null) {
                log.debug("No location found for driver {}", driverId);
                return null;
            }

            return objectMapper.readValue(json, DriverLocationDto.class);
        } catch (Exception e) {
            log.error("Error getting location for driver {}: {}", driverId, e.getMessage());
            return null;
        }
    }

    /**
     * Delete a driver's location from Redis (e.g., when driver goes offline).
     * 
     * @param driverId The driver's ID
     */
    public void deleteDriverLocation(Long driverId) {
        String key = LOCATION_KEY_PREFIX + driverId;
        redisTemplate.delete(key);
        log.debug("Deleted location for driver {}", driverId);
    }

    /**
     * Check if a driver's location is fresh (updated within last 2 minutes).
     * If location is stale, driver is considered offline.
     * 
     * @param driverId The driver's ID
     * @return true if location was updated within 2 minutes
     */
    public boolean isLocationFresh(Long driverId) {
        DriverLocationDto location = getDriverLocation(driverId);
        if (location == null) {
            return false;
        }

        long ageSeconds = (System.currentTimeMillis() - location.getTimestamp()) / 1000;
        return ageSeconds < 120;  // 2 minutes
    }
}
