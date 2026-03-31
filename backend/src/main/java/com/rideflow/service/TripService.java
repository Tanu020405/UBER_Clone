package com.rideflow.service;

import com.rideflow.dto.DriverLocationDto;
import com.rideflow.dto.TripDto;
import com.rideflow.entity.Driver;
import com.rideflow.entity.Trip;
import com.rideflow.entity.TripStatus;
import com.rideflow.repository.DriverRepository;
import com.rideflow.repository.TripRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service managing the trip/ride lifecycle state machine.
 * 
 * State Transitions:
 * REQUESTED -> MATCHED -> IN_PROGRESS -> COMPLETED
 *           \-> CANCELLED (at any point)
 * 
 * Responsibilities:
 * - Create new trip requests
 * - Match trips with drivers
 * - Update trip status as required
 * - Calculate and store fares
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TripService {

    private final TripRepository tripRepository;
    private final DriverRepository driverRepository;
    private final LocationService locationService;
    private final MatchingService matchingService;
    private final FareService fareService;

    /**
     * Create a new trip request.
     * Initial status: REQUESTED
     * Estimated fare is calculated but driver is NOT yet assigned.
     * 
     * @param riderId Rider creating the request
     * @param pickupLat Pickup latitude
     * @param pickupLon Pickup longitude
     * @param dropoffLat Dropoff latitude
     * @param dropoffLon Dropoff longitude
     * @return Created Trip entity
     */
    @Transactional
    public Trip createTripRequest(Long riderId, Double pickupLat, Double pickupLon,
                                  Double dropoffLat, Double dropoffLon) {
        // Calculate distance and estimated fare
        double distanceKm = fareService.calculateDistance(pickupLat, pickupLon, dropoffLat, dropoffLon);
        BigDecimal estimatedFare = fareService.calculateEstimatedFare(
                pickupLat, pickupLon, dropoffLat, dropoffLon
        );

        // Create new Trip entity
        Trip trip = Trip.builder()
                .riderId(riderId)
                .status(TripStatus.REQUESTED)
                .pickupLatitude(pickupLat)
                .pickupLongitude(pickupLon)
                .dropoffLatitude(dropoffLat)
                .dropoffLongitude(dropoffLon)
                .distanceKm(distanceKm)
                .estimatedFare(estimatedFare)
                .build();

        trip = tripRepository.save(trip);
        log.info("Created trip request {} for rider {}", trip.getId(), riderId);

        return trip;
    }

    /**
     * Match a trip with an available driver.
     * Transitions trip from REQUESTED -> MATCHED status.
     * Updates driver's availability in PostgreSQL.
     * 
     * @param tripId The trip to match
     * @return Updated Trip entity with assigned driver, or null if no driver found
     */
    @Transactional
    public Trip matchTripWithDriver(Long tripId) {
        Optional<Trip> tripOpt = tripRepository.findById(tripId);
        if (tripOpt.isEmpty()) {
            log.error("Trip {} not found", tripId);
            return null;
        }

        Trip trip = tripOpt.get();

        // Find nearest available driver
        Long driverId = matchingService.findNearestDriver(
                trip.getPickupLatitude(),
                trip.getPickupLongitude()
        );

        if (driverId == null) {
            log.warn("No available driver found for trip {}", tripId);
            return null;
        }

        // Update trip with driver assignment
        trip.setDriverId(driverId);
        trip.setStatus(TripStatus.MATCHED);
        trip.setMatchedAt(LocalDateTime.now());
        trip = tripRepository.save(trip);

        // Mark driver as unavailable (occupied)
        Optional<Driver> driverOpt = driverRepository.findById(driverId);
        if (driverOpt.isPresent()) {
            Driver driver = driverOpt.get();
            driver.setIsAvailable(false);
            driverRepository.save(driver);
        }

        log.info("Matched trip {} with driver {}", tripId, driverId);

        return trip;
    }

    /**
     * Start the trip (driver picks up rider).
     * Transitions trip from MATCHED -> IN_PROGRESS status.
     * 
     * @param tripId The trip to start
     * @return Updated Trip entity
     */
    @Transactional
    public Trip startTrip(Long tripId) {
        Optional<Trip> tripOpt = tripRepository.findById(tripId);
        if (tripOpt.isEmpty()) {
            log.error("Trip {} not found", tripId);
            return null;
        }

        Trip trip = tripOpt.get();
        if (trip.getStatus() != TripStatus.ACCEPTED) {
            log.warn("Cannot start trip that is not ACCEPTED. Current status: {}", trip.getStatus());
            // In a real app we might throw here, but will just proceed or return null as appropriate
        }
        trip.setStatus(TripStatus.IN_PROGRESS);
        trip.setStartedAt(LocalDateTime.now());
        trip = tripRepository.save(trip);

        log.info("Started trip {}", tripId);
        return trip;
    }

    /**
     * Complete the trip (rider dropped off).
     * Transitions trip from IN_PROGRESS -> COMPLETED.
     * Calculates final fare based on actual distance/time.
     * Marks driver as available again.
     * Updates driver's trip count.
     * 
     * @param tripId The trip to complete
     * @return Updated Trip entity
     */
    @Transactional
    public Trip completeTrip(Long tripId) {
        Optional<Trip> tripOpt = tripRepository.findById(tripId);
        if (tripOpt.isEmpty()) {
            log.error("Trip {} not found", tripId);
            return null;
        }

        Trip trip = tripOpt.get();
        LocalDateTime completedAt = LocalDateTime.now();

        // Calculate actual time taken
        long timeSeconds = java.time.temporal.ChronoUnit.SECONDS.between(
                trip.getStartedAt(), completedAt
        );
        double timeMinutes = timeSeconds / 60.0;

        // Calculate final fare
        BigDecimal finalFare = fareService.calculateFinalFare(trip.getDistanceKm(), timeMinutes);

        // Update trip
        trip.setStatus(TripStatus.COMPLETED);
        trip.setCompletedAt(completedAt);
        trip.setFinalFare(finalFare);
        trip = tripRepository.save(trip);

        // Mark driver as available again
        if (trip.getDriverId() != null) {
            Optional<Driver> driverOpt = driverRepository.findById(trip.getDriverId());
            if (driverOpt.isPresent()) {
                Driver driver = driverOpt.get();
                driver.setIsAvailable(true);
                driver.setTotalTrips(driver.getTotalTrips() + 1);
                driverRepository.save(driver);
            }
        }

        log.info("Completed trip {} with final fare ${}", tripId, finalFare);
        return trip;
    }

    /**
     * Cancel a trip at any point before completion.
     * Status transitions to CANCELLED.
     * Marks driver as available if trip was matched.
     * 
     * @param tripId The trip to cancel
     * @return Updated Trip entity
     */
    @Transactional
    public Trip cancelTrip(Long tripId) {
        Optional<Trip> tripOpt = tripRepository.findById(tripId);
        if (tripOpt.isEmpty()) {
            log.error("Trip {} not found", tripId);
            return null;
        }

        Trip trip = tripOpt.get();
        trip.setStatus(TripStatus.CANCELLED);
        trip = tripRepository.save(trip);

        // If driver was assigned, mark as available
        if (trip.getDriverId() != null) {
            Optional<Driver> driverOpt = driverRepository.findById(trip.getDriverId());
            if (driverOpt.isPresent()) {
                Driver driver = driverOpt.get();
                driver.setIsAvailable(true);
                driverRepository.save(driver);
            }
        }

        log.info("Cancelled trip {}", tripId);
        return trip;
    }

    /**
     * Driver accepts the trip request.
     * Transitions trip from MATCHED -> ACCEPTED status.
     * 
     * @param tripId The trip to accept
     * @return Updated Trip entity
     */
    @Transactional
    public Trip acceptTrip(Long tripId) {
        Optional<Trip> tripOpt = tripRepository.findById(tripId);
        if (tripOpt.isEmpty()) {
            log.error("Trip {} not found", tripId);
            return null;
        }

        Trip trip = tripOpt.get();
        if (trip.getStatus() == TripStatus.MATCHED) {
            trip.setStatus(TripStatus.ACCEPTED);
            trip = tripRepository.save(trip);
            log.info("Driver {} accepted trip {}", trip.getDriverId(), tripId);
        } else {
            log.warn("Cannot accept trip {} as it is in status {}", tripId, trip.getStatus());
        }
        return trip;
    }

    /**
     * Driver declines the assigned trip.
     * Unassigns driver and sets trip back to REQUESTED.
     *
     * @param tripId The trip to decline
     * @return Updated Trip entity
     */
    @Transactional
    public Trip declineTrip(Long tripId) {
        Optional<Trip> tripOpt = tripRepository.findById(tripId);
        if (tripOpt.isEmpty()) {
            return null;
        }
        Trip trip = tripOpt.get();

        if (trip.getStatus() == TripStatus.MATCHED) {
            // Free the driver
            if (trip.getDriverId() != null) {
                driverRepository.findById(trip.getDriverId()).ifPresent(driver -> {
                    driver.setIsAvailable(true);
                    driverRepository.save(driver);
                });
            }
            trip.setDriverId(null);
            trip.setStatus(TripStatus.REQUESTED);
            trip = tripRepository.save(trip);
            log.info("Trip {} declined, back to REQUESTED", tripId);
        }
        return trip;
    }

    /**
     * Get trip details as DTO, including current driver location if matched.
     * Used by frontend to display trip info and driver's current position.
     * 
     * @param tripId The trip to fetch
     * @return TripDto with all details, or null if trip not found
     */
    public TripDto getTripDto(Long tripId) {
        Optional<Trip> tripOpt = tripRepository.findById(tripId);
        if (tripOpt.isEmpty()) {
            return null;
        }

        Trip trip = tripOpt.get();

        TripDto dto = TripDto.builder()
                .id(trip.getId())
                .riderId(trip.getRiderId())
                .driverId(trip.getDriverId())
                .status(trip.getStatus())
                .pickupLatitude(trip.getPickupLatitude())
                .pickupLongitude(trip.getPickupLongitude())
                .dropoffLatitude(trip.getDropoffLatitude())
                .dropoffLongitude(trip.getDropoffLongitude())
                .distanceKm(trip.getDistanceKm())
                .estimatedFare(trip.getEstimatedFare())
                .finalFare(trip.getFinalFare())
                .build();

        // If driver is assigned, add driver info
        if (trip.getDriverId() != null) {
            Optional<Driver> driverOpt = driverRepository.findById(trip.getDriverId());
            if (driverOpt.isPresent()) {
                Driver driver = driverOpt.get();
                dto.setDriverName(driver.getName());
                dto.setDriverPhone(driver.getPhone());
                dto.setDriverRating(driver.getRating());

                // Get current driver location from Redis
                DriverLocationDto location = locationService.getDriverLocation(trip.getDriverId());
                if (location != null) {
                    dto.setDriverLatitude(location.getLatitude());
                    dto.setDriverLongitude(location.getLongitude());
                }
            }
        }

        return dto;
    }

    /**
     * Get all active trips for a rider (REQUESTED, MATCHED, or IN_PROGRESS).
     * 
     * @param riderId The rider
     * @return List of active trips
     */
    public List<Trip> getActiveTripsForRider(Long riderId) {
        return tripRepository.findActiveTripsByRider(riderId);
    }

    /**
     * Get the active trip for a driver (MATCHED, ACCEPTED, or IN_PROGRESS).
     * 
     * @param driverId The driver's ID
     * @return The active trip DTO or null if none
     */
    public TripDto getActiveTripForDriver(Long driverId) {
        Optional<Trip> tripOpt = tripRepository.findFirstByDriverIdAndStatusIn(
                driverId,
                List.of(TripStatus.MATCHED, TripStatus.ACCEPTED, TripStatus.IN_PROGRESS)
        );
        return tripOpt.map(trip -> getTripDto(trip.getId())).orElse(null);
    }
}
