package com.rideflow.util;

import ch.hsr.geohash.GeoHash;

/**
 * Utility class for geohash-based location encoding and comparison.
 * 
 * Geohash converts latitude/longitude into strings, allowing us to:
 * 1. Efficiently index locations in Redis
 * 2. Find nearby locations by comparing geohash prefixes (same=nearby)
 * 3. Implement grid-based proximity search
 * 
 * Higher precision = smaller geographic area.
 * Precision levels:
 *   - Length 4: ~5km
 *   - Length 5: ~1.2km
 *   - Length 6: ~300m
 *   - Length 7: ~75m (good for ride matching)
 *   - Length 8: ~19m
 */
public class GeohashUtil {
    
    // We use precision 7 for ride matching (~75 meters radius)
    private static final int GEOHASH_PRECISION = 7;

    /**
     * Encode latitude/longitude into geohash string.
     * 
     * @param latitude  The latitude coordinate
     * @param longitude The longitude coordinate
     * @return Geohash string representation
     */
    public static String encode(double latitude, double longitude) {
        GeoHash geoHash = GeoHash.withCharacterPrecision(latitude, longitude, GEOHASH_PRECISION);
        return geoHash.toBase32();
    }

    /**
     * Decode geohash back to coordinates (returns center point of the geohash grid cell).
     * 
     * @param geohash The geohash string
     * @return Double array [latitude, longitude] of the grid cell center
     */
    public static double[] decode(String geohash) {
        GeoHash geoHash = GeoHash.fromGeohashString(geohash);
        ch.hsr.geohash.BoundingBox bbox = geoHash.getBoundingBox();
        // Get center of bounding box
        double lat = (bbox.getMaxLat() + bbox.getMinLat()) / 2;
        double lon = (bbox.getMaxLon() + bbox.getMinLon()) / 2;
        return new double[]{lat, lon};
    }

    /**
     * Check if a driver's geohash is near a rider's pickup location.
     * Uses prefix matching: if first 6 characters match, they're within 1.2km.
     * 
     * This is a simple cell-based approach. For more accuracy, use HaversineUtil.distance()
     * with actual coordinates.
     * 
     * @param driverGeohash Driver's current geohash
     * @param pickupGeohash Pickup location geohash
     * @return true if they're in the same geographic cell (or adjacent)
     */
    public static boolean isNearby(String driverGeohash, String pickupGeohash) {
        // Compare first 4 characters - same cell means within ~20km (coarse filter)
        // The Haversine distance check in MatchingService does the precise 5km filtering
        int prefixLength = 4;
        if (driverGeohash.length() < prefixLength || pickupGeohash.length() < prefixLength) {
            return false;
        }
        return driverGeohash.substring(0, prefixLength)
                .equals(pickupGeohash.substring(0, prefixLength));
    }

    /**
     * Get all geohash prefixes from full precision to base precision.
     * Useful for range queries: "find all drivers with geohash starting with prefix".
     * 
     * @param geohash Full precision geohash
     * @return Array of geohash prefixes from length 1 to full precision
     */
    public static String[] getPrefixes(String geohash) {
        String[] prefixes = new String[geohash.length()];
        for (int i = 0; i < geohash.length(); i++) {
            prefixes[i] = geohash.substring(0, i + 1);
        }
        return prefixes;
    }
}
