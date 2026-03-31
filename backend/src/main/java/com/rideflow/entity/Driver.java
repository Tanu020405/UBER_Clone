package com.rideflow.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * Driver entity representing a driver in the system.
 * Note: Current location is NOT stored in PostgreSQL but in Redis for real-time tracking.
 * This entity stores driver profile information.
 */
@Entity
@Table(name = "drivers")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Driver {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;  // BCrypt hashed

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String phone;

    @Column(nullable = false)
    private String licenseNumber;

    @Column(name = "role", nullable = false)
    @Enumerated(EnumType.STRING)
    private UserRole role;

    @Column(name = "is_available", nullable = false)
    private Boolean isAvailable;

    @Column(name = "rating")
    private Double rating;

    @Column(name = "total_trips")
    private Long totalTrips;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "current_geohash")
    private String currentGeohash;

    /**
     * JPA lifecycle callback - set defaults and createdAt before persist
     */
    @PrePersist
    protected void onCreate() {
        if (isAvailable == null) {
            isAvailable = false;  // Default: driver is not available
        }
        if (totalTrips == null) {
            totalTrips = 0L;
        }
        if (rating == null) {
            rating = 5.0;  // Default: new drivers start with 5-star rating
        }
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    /**
     * JPA lifecycle callback - automatically update updatedAt on every update
     */
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
