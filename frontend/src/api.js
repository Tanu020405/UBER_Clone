import axios from 'axios';

// Base URL for API calls
const API_BASE_URL = 'http://localhost:8080/api';

// ============ Ride API ============

/**
 * Request a new ride
 */
export const requestRide = async (riderId, pickupLat, pickupLon, dropoffLat, dropoffLon) => {
  try {
    const response = await axios.post(`${API_BASE_URL}/rides/request`, {
      riderId,
      pickupLatitude: pickupLat,
      pickupLongitude: pickupLon,
      dropoffLatitude: dropoffLat,
      dropoffLongitude: dropoffLon,
      pickupAddress: 'Current Location',
      dropoffAddress: 'Destination'
    });
    return response.data;
  } catch (error) {
    console.error('Error requesting ride:', error);
    throw error;
  }
};

/**
 * Get trip details (including driver location if matched)
 */
export const getTripStatus = async (tripId) => {
  try {
    const response = await axios.get(`${API_BASE_URL}/rides/${tripId}`);
    return response.data;
  } catch (error) {
    console.error('Error getting trip status:', error);
    throw error;
  }
};

/**
 * Match a trip with available driver
 * This is called after requesting a ride
 */
export const matchTrip = async (tripId) => {
  try {
    const response = await axios.post(`${API_BASE_URL}/rides/${tripId}/match`);
    return response.data;
  } catch (error) {
    console.error('Error matching trip:', error);
    throw error;
  }
};

/**
 * Start a trip (driver picked up rider)
 */
export const startTrip = async (tripId) => {
  try {
    const response = await axios.post(`${API_BASE_URL}/rides/${tripId}/start`);
    return response.data;
  } catch (error) {
    console.error('Error starting trip:', error);
    throw error;
  }
};

/**
 * Complete a trip (rider dropped off)
 */
export const completeTrip = async (tripId) => {
  try {
    const response = await axios.post(`${API_BASE_URL}/rides/${tripId}/complete`);
    return response.data;
  } catch (error) {
    console.error('Error completing trip:', error);
    throw error;
  }
};

/**
 * Cancel a trip
 */
export const cancelTrip = async (tripId) => {
  try {
    const response = await axios.post(`${API_BASE_URL}/rides/${tripId}/cancel`);
    return response.data;
  } catch (error) {
    console.error('Error cancelling trip:', error);
    throw error;
  }
};

/**
 * Get active trips for a rider
 */
export const getActiveTrips = async (riderId) => {
  try {
    const response = await axios.get(`${API_BASE_URL}/rides/rider/${riderId}/active`);
    return response.data;
  } catch (error) {
    console.error('Error fetching active trips:', error);
    throw error;
  }
};

// ============ Location API ============

/**
 * Update driver location
 * Called every 10 seconds from driver view
 */
export const updateDriverLocation = async (driverId, latitude, longitude) => {
  try {
    const response = await axios.post(`${API_BASE_URL}/locations/update`, {
      driverId,
      latitude,
      longitude,
      timestamp: Date.now()
    });
    return response.data;
  } catch (error) {
    console.error('Error updating location:', error);
    throw error;
  }
};

/**
 * Get driver's current location
 */
export const getDriverLocation = async (driverId) => {
  try {
    const response = await axios.get(`${API_BASE_URL}/locations/${driverId}`);
    return response.data;
  } catch (error) {
    console.error('Error fetching driver location:', error);
    throw error;
  }
};

// ============ Driver API ============

/**
 * Register a new driver
 */
export const registerDriver = async (name, email, phone, licenseNumber) => {
  try {
    const response = await axios.post(`${API_BASE_URL}/drivers/register`, {
      name,
      email,
      phone,
      licenseNumber
    });
    return response.data;
  } catch (error) {
    console.error('Error registering driver:', error);
    throw error;
  }
};

/**
 * Get driver profile
 */
export const getDriver = async (driverId) => {
  try {
    const response = await axios.get(`${API_BASE_URL}/drivers/${driverId}`);
    return response.data;
  } catch (error) {
    console.error('Error fetching driver:', error);
    throw error;
  }
};

/**
 * Set driver availability (go online/offline)
 */
export const setDriverAvailability = async (driverId, isAvailable) => {
  try {
    const response = await axios.post(`${API_BASE_URL}/drivers/${driverId}/availability`, {
      isAvailable
    });
    return response.data;
  } catch (error) {
    console.error('Error updating availability:', error);
    throw error;
  }
};

/**
 * Update driver rating after trip completion
 */
export const updateDriverRating = async (driverId, rating) => {
  try {
    const response = await axios.post(`${API_BASE_URL}/drivers/${driverId}/rating`, {
      rating
    });
    return response.data;
  } catch (error) {
    console.error('Error updating rating:', error);
    throw error;
  }
};
