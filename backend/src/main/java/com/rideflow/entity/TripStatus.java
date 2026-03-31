package com.rideflow.entity;

/**
 * Enumeration representing the lifecycle states of a trip/ride.
 * 
 * State transitions:
 * REQUESTED -> MATCHED -> IN_PROGRESS -> COMPLETED
 *           \-> CANCELLED
 */
public enum TripStatus {
    REQUESTED,      // Rider has requested a ride, waiting for driver match
    MATCHED,        // Driver has been matched and trip is confirmed
    ACCEPTED,       // Driver has accepted the ride
    IN_PROGRESS,    // Driver is heading to pickup or riding with passenger
    COMPLETED,      // Trip completed successfully
    CANCELLED       // Trip was cancelled
}
