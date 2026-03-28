package com.rideflow.util;

/**
 * Utility class for calculating distances using the Haversine formula.
 * 
 * The Haversine formula calculates the great-circle distance between two points
 * on Earth given their latitude and longitude. This is used to:
 * 1. Calculate actual distances between rider pickup and driver
 * 2. Calculate trip distance for fare computation
 * 3. Filter nearby drivers with real distances (more accurate than geohash alone)
 * 
 * Accuracy: ~0.5% error margin in real-world scenarios
 */
public class HaversineUtil {

    // Earth's radius in kilometers
    private static final double EARTH_RADIUS_KM = 6371.0;

    /**
     * Calculate distance between two geographic points using Haversine formula.
     * 
     * Formula breakdown:
     * a = sin²(Δφ/2) + cos(φ1) × cos(φ2) × sin²(Δλ/2)
     * c = 2 × atan2(√a, √(1−a))
     * d = R × c
     * 
     * Where:
     *   φ = latitude
     *   λ = longitude
     *   R = Earth's radius
     * 
     * @param lat1 Latitude of first point (degrees)
     * @param lon1 Longitude of first point (degrees)
     * @param lat2 Latitude of second point (degrees)
     * @param lon2 Longitude of second point (degrees)
     * @return Distance in kilometers
     */
    public static double distance(double lat1, double lon1, double lat2, double lon2) {
        // Convert degrees to radians
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double lat1Rad = Math.toRadians(lat1);
        double lat2Rad = Math.toRadians(lat2);

        // Apply Haversine formula
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(lat1Rad) * Math.cos(lat2Rad)
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double distance = EARTH_RADIUS_KM * c;

        return Math.round(distance * 100.0) / 100.0;  // Round to 2 decimal places
    }

    /**
     * Find the closest driver among a list of latitudes and longitudes.
     * 
     * @param pickupLat Rider's pickup latitude
     * @param pickupLon Rider's pickup longitude
     * @param driverCoordinates Each pair [driverId, lat, lon] for each driver
     * @return Index of the closest driver
     */
    public static int findClosestDriver(double pickupLat, double pickupLon, 
                                       double[][] driverCoordinates) {
        if (driverCoordinates == null || driverCoordinates.length == 0) {
            return -1;
        }

        int closestIndex = 0;
        double closestDistance = Double.MAX_VALUE;

        for (int i = 0; i < driverCoordinates.length; i++) {
            double driverLat = driverCoordinates[i][0];
            double driverLon = driverCoordinates[i][1];
            double dist = distance(pickupLat, pickupLon, driverLat, driverLon);

            if (dist < closestDistance) {
                closestDistance = dist;
                closestIndex = i;
            }
        }

        return closestIndex;
    }

    /**
     * Check if a driver is within a certain distance from pickup point.
     * 
     * @param driverLat Driver's latitude
     * @param driverLon Driver's longitude
     * @param pickupLat Pickup latitude
     * @param pickupLon Pickup longitude
     * @param radiusKm Search radius in kilometers
     * @return true if driver is within the specified radius
     */
    public static boolean isWithinRadius(double driverLat, double driverLon,
                                        double pickupLat, double pickupLon,
                                        double radiusKm) {
        double dist = distance(driverLat, driverLon, pickupLat, pickupLon);
        return dist <= radiusKm;
    }
}
