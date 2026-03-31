import axios from 'axios';

// Base URL for API calls
const API_BASE_URL = 'http://localhost:8081/api';

// Create axios instance with default config
const axiosInstance = axios.create({
  baseURL: API_BASE_URL
});

// Interceptor to add JWT token to every request
axiosInstance.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// Interceptor to handle 401 errors (token expired)
axiosInstance.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      // Clear auth data and redirect to login
      localStorage.removeItem('token');
      localStorage.removeItem('userId');
      localStorage.removeItem('role');
      localStorage.removeItem('email');
      window.location.href = '/auth';
    }
    return Promise.reject(error);
  }
);

// ============ Ride API ============

/**
 * Request a new ride
 */
export const requestRide = async (riderId, pickupLat, pickupLon, dropoffLat, dropoffLon) => {
  try {
    const response = await axiosInstance.post(`/rides/request`, {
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
    const response = await axiosInstance.get(`/rides/${tripId}`);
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
    const response = await axiosInstance.post(`/rides/${tripId}/match`);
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
    const response = await axiosInstance.post(`/rides/${tripId}/start`);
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
    const response = await axiosInstance.post(`/rides/${tripId}/complete`);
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
    const response = await axiosInstance.post(`/rides/${tripId}/cancel`);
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
    const response = await axiosInstance.get(`/rides/rider/${riderId}/active`);
    return response.data;
  } catch (error) {
    console.error('Error fetching active trips:', error);
    throw error;
  }
};

/**
 * Get active trip for a driver
 */
export const getActiveDriverTrip = async (driverId) => {
  try {
    const response = await axiosInstance.get(`/rides/driver/${driverId}/active`);
    return response.data;
  } catch (error) {
    if (error.response && error.response.status === 204) return null;
    console.error('Error fetching driver active trip:', error);
    throw error;
  }
};

/**
 * Accept a matched trip
 */
export const acceptTrip = async (tripId) => {
  try {
    const response = await axiosInstance.post(`/rides/${tripId}/accept`);
    return response.data;
  } catch (error) {
    console.error('Error accepting trip:', error);
    throw error;
  }
};

/**
 * Decline a matched trip
 */
export const declineTrip = async (tripId) => {
  try {
    const response = await axiosInstance.post(`/rides/${tripId}/decline`);
    return response.data;
  } catch (error) {
    console.error('Error declining trip:', error);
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
    const response = await axiosInstance.post(`/locations/update`, {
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
    const response = await axiosInstance.get(`/locations/${driverId}`);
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
    const response = await axiosInstance.post(`/drivers/register`, {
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
    const response = await axiosInstance.get(`/drivers/${driverId}`);
    return response.data;
  } catch (error) {
    console.error('Error fetching driver:', error.response?.data || error.message);
    throw error;  // Re-throw for proper error handling in React
  }
};

/**
 * Set driver availability (go online/offline)
 * Response: Updated Driver entity with new isAvailable status
 */
export const setDriverAvailability = async (driverId, isAvailable) => {
  try {
    const response = await axiosInstance.post(`/drivers/${driverId}/availability`, {
      isAvailable
    });
    return response.data;
  } catch (error) {
    console.error('Error updating availability:', error.response?.data || error.message);
    throw error;
  }
};

/**
 * Update driver rating after trip completion
 */
export const updateDriverRating = async (driverId, rating) => {
  try {
    const response = await axiosInstance.post(`/drivers/${driverId}/rating`, {
      rating
    });
    return response.data;
  } catch (error) {
    console.error('Error updating rating:', error);
    throw error;
  }
};
