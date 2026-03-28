package com.rideflow.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for driver location updates.
 * Sent from driver frontend to backend every few seconds.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DriverLocationDto {
    private Long driverId;
    private Double latitude;
    private Double longitude;
    private Long timestamp;  // Unix timestamp in milliseconds when location was captured
    private String geohash;  // Pre-computed geohash for efficient spatial queries
}
