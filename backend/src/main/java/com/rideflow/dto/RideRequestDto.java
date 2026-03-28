package com.rideflow.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for requesting a ride.
 * Received from frontend rider view.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RideRequestDto {
    private Long riderId;
    private Double pickupLatitude;
    private Double pickupLongitude;
    private Double dropoffLatitude;
    private Double dropoffLongitude;
    private String pickupAddress;    // Optional: display address
    private String dropoffAddress;   // Optional: display address
}
