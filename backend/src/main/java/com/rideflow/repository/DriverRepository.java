package com.rideflow.repository;

import com.rideflow.entity.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Driver entity.
 * Provides database operations for storing and retrieving driver information.
 * Note: Real-time location data is stored in Redis, not PostgreSQL.
 */
@Repository
public interface DriverRepository extends JpaRepository<Driver, Long> {
    Optional<Driver> findByEmail(String email);
    Optional<Driver> findByPhone(String phone);
    
    /**
     * Find all available drivers.
     * Availability is stored in PostgreSQL, but actual location matching happens in Redis
     * for performance reasons.
     */
    @Query("SELECT d FROM Driver d WHERE d.isAvailable = true")
    List<Driver> findAllAvailable();

    boolean existsByEmail(String email);
}
