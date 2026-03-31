package com.rideflow.repository;

import com.rideflow.entity.Trip;
import com.rideflow.entity.TripStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Trip entity.
 * Provides database operations for storing and retrieving trip/ride information.
 */
@Repository
public interface TripRepository extends JpaRepository<Trip, Long> {
    /**
     * Find the most recent trip for a rider.
     */
    @Query("SELECT t FROM Trip t WHERE t.riderId = ?1 ORDER BY t.requestedAt DESC LIMIT 1")
    Optional<Trip> findLatestTripForRider(Long riderId);

    /**
     * Find all active trips for a rider (REQUESTED or IN_PROGRESS).
     */
    @Query("SELECT t FROM Trip t WHERE t.riderId = ?1 AND (t.status = 'REQUESTED' OR t.status = 'MATCHED' OR t.status = 'IN_PROGRESS')")
    List<Trip> findActiveTripsByRider(Long riderId);

    /**
     * Find all active trips for a driver (IN_PROGRESS).
     */
    @Query("SELECT t FROM Trip t WHERE t.driverId = ?1 AND t.status = 'IN_PROGRESS'")
    List<Trip> findActiveTripsByDriver(Long driverId);

    /**
     * Find the first active trip for a driver by specific statuses.
     */
    Optional<Trip> findFirstByDriverIdAndStatusIn(Long driverId, List<TripStatus> statuses);

    /**
     * Find all trips with a specific status.
     */
    List<Trip> findByStatus(TripStatus status);

    /**
     * Count total trips completed by a driver.
     */
    @Query("SELECT COUNT(t) FROM Trip t WHERE t.driverId = ?1 AND t.status = 'COMPLETED'")
    Long countCompletedTripsForDriver(Long driverId);
}
