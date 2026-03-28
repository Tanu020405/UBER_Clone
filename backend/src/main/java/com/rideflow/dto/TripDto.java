package com.rideflow.dto;

import com.rideflow.entity.TripStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

/**
 * DTO for trip/ride information.
 * Sent to frontend to display trip status and details.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TripDto {
    private Long id;
    private Long riderId;
    private Long driverId;
    private TripStatus status;
    
    // Locations
    private Double pickupLatitude;
    private Double pickupLongitude;
    private Double dropoffLatitude;
    private Double dropoffLongitude;
    private String pickupAddress;
    private String dropoffAddress;
    
    // Metrics
    private Double distanceKm;
    private BigDecimal estimatedFare;
    private BigDecimal finalFare;
    
    // Driver info (populated when trip is matched)
    private String driverName;
    private String driverPhone;
    private Double driverRating;
    
    // Current driver location (for frontend map display)
    private Double driverLatitude;
    private Double driverLongitude;
}
