package com.rideflow.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.rideflow.dto.RideRequestDto;
import com.rideflow.dto.TripDto;
import com.rideflow.entity.Trip;
import com.rideflow.service.TripService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST Controller for rider-facing endpoints.
 * Handles ride requests, trip status queries, and trip completion.
 * 
 * API Endpoints:
 * - POST /api/rides/request - Request a new ride
 * - GET /api/rides/{tripId} - Get trip details (including driver location)
 * - GET /api/rides/rider/{riderId}/active - Get active trips for rider
 * - POST /api/rides/{tripId}/match - Manually trigger driver matching
 * - POST /api/rides/{tripId}/cancel - Cancel a trip
 */
@Slf4j
@RestController
@RequestMapping("/api/rides")
@RequiredArgsConstructor
public class RideController {

    private final TripService tripService;

    /**
     * POST /api/rides/request
     * Create a new ride request.
     * 
     * Request body: RideRequestDto with pickup/dropoff coordinates
     * Response: TripDto with trip ID and estimated fare
     * 
     * Example request:
     * {
     *   "riderId": 1,
     *   "pickupLatitude": 40.7128,
     *   "pickupLongitude": -74.0060,
     *   "dropoffLatitude": 40.7580,
     *   "dropoffLongitude": -73.9855,
     *   "pickupAddress": "123 Main St, NYC",
     *   "dropoffAddress": "Times Square, NYC"
     * }
     */
    @PostMapping("/request")
    public ResponseEntity<?> requestRide(@RequestBody RideRequestDto request) {
        try {
            // Create the trip with REQUESTED status
            Trip trip = tripService.createTripRequest(
                    request.getRiderId(),
                    request.getPickupLatitude(),
                    request.getPickupLongitude(),
                    request.getDropoffLatitude(),
                    request.getDropoffLongitude()
            );

            // Automatically try to match with an available driver
            log.info("Attempting to match trip {} with available driver", trip.getId());
            Trip matchedTrip = tripService.matchTripWithDriver(trip.getId());
            
            if (matchedTrip != null && matchedTrip.getDriverId() != null) {
                log.info("Successfully matched trip {} with driver {}", trip.getId(), matchedTrip.getDriverId());
            } else {
                log.info("No available driver found for trip {}. Trip remains REQUESTED.", trip.getId());
                // Trip stays in REQUESTED status, rider will keep waiting
            }

            TripDto tripDto = tripService.getTripDto(trip.getId());
            return ResponseEntity.status(HttpStatus.CREATED).body(tripDto);
        } catch (Exception e) {
            log.error("Error requesting ride: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Error creating ride request: " + e.getMessage());
        }
    }

    /**
     * POST /api/rides/{tripId}/match
     * Trigger driver matching for a trip.
     * In a real system, this would be triggered automatically.
     * Here it's explicit for portfolio simplicity.
     * 
     * Response: Updated TripDto with assigned driver info
     */
    @PostMapping("/{tripId}/match")
    public ResponseEntity<?> matchDriver(@PathVariable Long tripId) {
        try {
            Trip trip = tripService.matchTripWithDriver(tripId);
            if (trip == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Trip not found or no drivers available");
            }

            TripDto tripDto = tripService.getTripDto(trip.getId());
            return ResponseEntity.ok(tripDto);
        } catch (Exception e) {
            log.error("Error matching driver: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error matching driver: " + e.getMessage());
        }
    }

    /**
     * GET /api/rides/{tripId}
     * Get current trip details including driver location (if matched).
     * Rider frontend polls this endpoint every 4 seconds to track driver.
     * 
     * Response: TripDto with latest driver location
     */
    @GetMapping("/{tripId}")
    public ResponseEntity<?> getTripStatus(@PathVariable Long tripId) {
        try {
            TripDto tripDto = tripService.getTripDto(tripId);
            if (tripDto == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Trip not found");
            }

            return ResponseEntity.ok(tripDto);
        } catch (Exception e) {
            log.error("Error getting trip status: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching trip: " + e.getMessage());
        }
    }

    /**
     * GET /api/rides/rider/{riderId}/active
     * Get all active trips for a rider (REQUESTED, MATCHED, IN_PROGRESS).
     * 
     * Response: List of TripDtos
     */
    @GetMapping("/rider/{riderId}/active")
    public ResponseEntity<?> getActiveTrips(@PathVariable Long riderId) {
        try {
            List<Trip> trips = tripService.getActiveTripsForRider(riderId);
            List<TripDto> dtos = trips.stream()
                    .map(trip -> tripService.getTripDto(trip.getId()))
                    .collect(Collectors.toList());

            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            log.error("Error getting active trips: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching trips: " + e.getMessage());
        }
    }

    /**
     * POST /api/rides/{tripId}/start
     * Start the trip (driver picked up rider).
     * Transitions status from MATCHED -> IN_PROGRESS.
     */
    @PostMapping("/{tripId}/start")
    public ResponseEntity<?> startTrip(@PathVariable Long tripId) {
        try {
            Trip trip = tripService.startTrip(tripId);
            if (trip == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Trip not found");
            }

            TripDto tripDto = tripService.getTripDto(trip.getId());
            return ResponseEntity.ok(tripDto);
        } catch (Exception e) {
            log.error("Error starting trip: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error starting trip: " + e.getMessage());
        }
    }

    /**
     * POST /api/rides/{tripId}/complete
     * Complete the trip (rider dropped off).
     * Transitions status from IN_PROGRESS -> COMPLETED.
     * Calculates final fare and marks driver as available.
     */
    @PostMapping("/{tripId}/complete")
    public ResponseEntity<?> completeTrip(@PathVariable Long tripId) {
        try {
            Trip trip = tripService.completeTrip(tripId);
            if (trip == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Trip not found");
            }

            TripDto tripDto = tripService.getTripDto(trip.getId());
            return ResponseEntity.ok(tripDto);
        } catch (Exception e) {
            log.error("Error completing trip: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error completing trip: " + e.getMessage());
        }
    }

    /**
     * POST /api/rides/{tripId}/cancel
     * Cancel a trip at any point.
     * Marks driver as available if trip was matched.
     */
    @PostMapping("/{tripId}/cancel")
    public ResponseEntity<?> cancelTrip(@PathVariable Long tripId) {
        try {
            Trip trip = tripService.cancelTrip(tripId);
            if (trip == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Trip not found");
            }

            TripDto tripDto = tripService.getTripDto(trip.getId());
            return ResponseEntity.ok(tripDto);
        } catch (Exception e) {
            log.error("Error cancelling trip: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error cancelling trip: " + e.getMessage());
        }
    }

    /**
     * GET /api/rides/driver/{driverId}/active
     * Get the active trip for a driver (MATCHED, ACCEPTED, IN_PROGRESS).
     * 
     * Response: TripDto or empty
     */
    @GetMapping("/driver/{driverId}/active")
    public ResponseEntity<?> getActiveTripForDriver(@PathVariable Long driverId) {
        try {
            TripDto tripDto = tripService.getActiveTripForDriver(driverId);
            if (tripDto == null) {
                // Return 204 No Content if no active trip
                return ResponseEntity.noContent().build();
            }
            return ResponseEntity.ok(tripDto);
        } catch (Exception e) {
            log.error("Error getting active trip for driver: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching trip: " + e.getMessage());
        }
    }

    /**
     * POST /api/rides/{tripId}/accept
     * Driver accepts an assigned trip.
     */
    @PostMapping("/{tripId}/accept")
    public ResponseEntity<?> acceptTrip(@PathVariable Long tripId) {
        try {
            Trip trip = tripService.acceptTrip(tripId);
            if (trip == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Trip not found");
            }
            if (trip.getStatus() != com.rideflow.entity.TripStatus.ACCEPTED) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body("Cannot accept this trip");
            }
            TripDto tripDto = tripService.getTripDto(trip.getId());
            return ResponseEntity.ok(tripDto);
        } catch (Exception e) {
            log.error("Error accepting trip: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error accepting trip: " + e.getMessage());
        }
    }

    /**
     * POST /api/rides/{tripId}/decline
     * Driver declines an assigned trip.
     */
    @PostMapping("/{tripId}/decline")
    public ResponseEntity<?> declineTrip(@PathVariable Long tripId) {
        try {
            Trip trip = tripService.declineTrip(tripId);
            if (trip == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Trip not found");
            }
            TripDto tripDto = tripService.getTripDto(trip.getId());
            return ResponseEntity.ok(tripDto);
        } catch (Exception e) {
            log.error("Error declining trip: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error declining trip: " + e.getMessage());
        }
    }
}
