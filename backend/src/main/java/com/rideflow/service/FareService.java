package com.rideflow.service;

import com.rideflow.util.HaversineUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;

/**
 * Service for calculating ride fares.
 * 
 * Fare Algorithm:
 * Base Fare = $2.00
 * Distance Rate = $1.50 per km
 * Time Rate = $0.25 per minute
 * Minimum Fare = $5.00
 * 
 * Fare = max(BaseFare + DistanceRate * distance_km + TimeRate * time_minutes, MinimumFare)
 */
@Service
@RequiredArgsConstructor
public class FareService {

    private static final BigDecimal BASE_FARE = new BigDecimal("2.00");
    private static final BigDecimal DISTANCE_RATE = new BigDecimal("1.50");  // per km
    private static final BigDecimal TIME_RATE = new BigDecimal("0.25");      // per minute
    private static final BigDecimal MINIMUM_FARE = new BigDecimal("5.00");

    /**
     * Calculate estimated fare based on pickup and dropoff coordinates.
     * Estimation uses straight-line distance (Haversine formula).
     * Assumes average speed of 30 km/h for time estimation.
     * 
     * @param pickupLat Pickup latitude
     * @param pickupLon Pickup longitude
     * @param dropoffLat Dropoff latitude
     * @param dropoffLon Dropoff longitude
     * @return Estimated fare as BigDecimal
     */
    public BigDecimal calculateEstimatedFare(Double pickupLat, Double pickupLon,
                                             Double dropoffLat, Double dropoffLon) {
        // Calculate distance using Haversine formula
        double distanceKm = HaversineUtil.distance(pickupLat, pickupLon, dropoffLat, dropoffLon);
        
        // Estimate time in minutes (assuming average 30 km/h)
        double minutesEstimated = (distanceKm / 30.0) * 60;

        return calculateFare(distanceKm, minutesEstimated);
    }

    /**
     * Calculate final fare based on actual distance and time.
     * 
     * @param distanceKm Actual distance traveled in kilometers
     * @param timeMinutes Actual time spent in minutes
     * @return Final fare as BigDecimal
     */
    public BigDecimal calculateFinalFare(Double distanceKm, Double timeMinutes) {
        return calculateFare(distanceKm, timeMinutes);
    }

    /**
     * Internal method for fare calculation.
     * 
     * Formula: max(BaseFare + (distance_km * DistanceRate) + (time_min * TimeRate), MinimumFare)
     */
    private BigDecimal calculateFare(double distanceKm, double timeMinutes) {
        BigDecimal distanceFare = new BigDecimal(distanceKm).multiply(DISTANCE_RATE);
        BigDecimal timeFare = new BigDecimal(timeMinutes).multiply(TIME_RATE);
        BigDecimal totalFare = BASE_FARE.add(distanceFare).add(timeFare);

        // Apply minimum fare policy
        return totalFare.compareTo(MINIMUM_FARE) >= 0 ? totalFare : MINIMUM_FARE;
    }

    /**
     * Calculate distance in kilometers between two points.
     * Helper method wrapping HaversineUtil.
     */
    public double calculateDistance(Double lat1, Double lon1, Double lat2, Double lon2) {
        return HaversineUtil.distance(lat1, lon1, lat2, lon2);
    }
}
