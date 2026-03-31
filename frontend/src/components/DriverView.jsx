import { useState, useEffect } from 'react';
import { Map } from './Map';
import {
  getDriver,
  setDriverAvailability,
  updateDriverLocation,
  getActiveTrips,
  getActiveDriverTrip,
  acceptTrip,
  declineTrip,
  startTrip,
  completeTrip
} from '../api';
import '../styles/DriverView.css';

export function DriverView() {
  const DEMO_DRIVER_ID = 1;

  const [driver, setDriver]           = useState(null);
  const [isOnline, setIsOnline]       = useState(false);
  const [loading, setLoading]         = useState(false);
  const [error, setError]             = useState(null);
  const [currentLocation, setCurrentLocation] = useState({ lat: 40.7128, lon: -74.0060 });
  const [locationWatchId, setLocationWatchId] = useState(null);
  const [locationUpdateInterval, setLocationUpdateInterval] = useState(null);
  const [currentTrip, setCurrentTrip] = useState(null);
  const [tripPollInterval, setTripPollInterval] = useState(null);
  const [locationPermission, setLocationPermission] = useState(null);

  // ============ Initialize Driver Profile ============
  useEffect(() => {
    const fetchDriver = async () => {
      try {
        console.log(`Fetching driver profile for ID: ${DEMO_DRIVER_ID}`);
        const driverData = await getDriver(DEMO_DRIVER_ID);
        console.log('Driver profile fetched:', driverData);
        setDriver(driverData);
        setIsOnline(driverData.isAvailable || false);
        setError(null);
      } catch (err) {
        console.error('Error fetching driver profile:', err);
        let errorMsg = 'Failed to load driver profile';
        if (err.response?.data) {
          const data = err.response.data;
          // If response.data is a string, use it; otherwise extract error field or use JSON
          errorMsg = typeof data === 'string' ? data : (data.error || JSON.stringify(data));
        } else if (err.message) {
          errorMsg = err.message;
        }
        setError(errorMsg);
      }
    };
    fetchDriver();
  }, []);

  // ============ Handle Availability Toggle ============
  const handleToggleAvailability = async () => {
    setLoading(true);
    try {
      const newAvailable = !isOnline;
      console.log(`Updating driver availability to: ${newAvailable}`);
      const updatedDriver = await setDriverAvailability(DEMO_DRIVER_ID, newAvailable);
      console.log('Driver availability updated:', updatedDriver);
      setDriver(updatedDriver);
      setIsOnline(newAvailable);
      setError(null);

      if (newAvailable) {
        // Driver came online - start geolocation tracking
        startGeolocationTracking();
        pollForTrips();
      } else {
        // Driver went offline - stop all tracking
        stopGeolocationTracking();
        if (tripPollInterval) clearInterval(tripPollInterval);
        setTripPollInterval(null);
      }
    } catch (err) {
      console.error('Error updating availability:', err);
      let errorMsg = 'Error updating availability';
      if (err.response?.data) {
        const data = err.response.data;
        errorMsg = typeof data === 'string' ? data : (data.error || JSON.stringify(data));
      } else if (err.message) {
        errorMsg = err.message;
      }
      setError(errorMsg);
    } finally {
      setLoading(false);
    }
  };

  // ============ Geolocation Tracking ============
  const startGeolocationTracking = () => {
    if (!navigator.geolocation) {
      setError('Geolocation not supported by your browser');
      setLocationPermission('denied');
      return;
    }

    // Watch for position changes
    const watchId = navigator.geolocation.watchPosition(
      (position) => {
        const { latitude, longitude } = position.coords;
        setCurrentLocation({ lat: latitude, lon: longitude });
        setLocationPermission('granted');
        setError(null);
        console.log(`Location updated: ${latitude.toFixed(6)}, ${longitude.toFixed(6)}`);
      },
      (err) => {
        console.error('Geolocation error:', err);
        setLocationPermission('denied');
        setError(`Location error: ${err.message}`);
      },
      {
        enableHighAccuracy: true,
        maximumAge: 0,  // Always get fresh position
        timeout: 10000
      }
    );

    setLocationWatchId(watchId);

    // Send location to server every 4 seconds
    const interval = setInterval(() => {
      sendLocationToServer();
    }, 4000);

    setLocationUpdateInterval(interval);
  };

  const stopGeolocationTracking = () => {
    if (locationWatchId !== null) {
      navigator.geolocation.clearWatch(locationWatchId);
      setLocationWatchId(null);
      console.log('Stopped geolocation tracking');
    }

    if (locationUpdateInterval) {
      clearInterval(locationUpdateInterval);
      setLocationUpdateInterval(null);
    }
  };

  const sendLocationToServer = async () => {
    try {
      await updateDriverLocation(DEMO_DRIVER_ID, currentLocation.lat, currentLocation.lon);
      console.log('Location sent to server');
    } catch (err) {
      console.error('Error sending location to server:', err);
      // Continue tracking even if send fails
    }
  };

  // ============ Trip Polling ============
  const pollForTrips = () => {
    // Initial fetch
    fetchActiveTrip();
    const interval = setInterval(fetchActiveTrip, 5000);
    setTripPollInterval(interval);
  };

  const fetchActiveTrip = async () => {
    try {
      const trip = await getActiveDriverTrip(DEMO_DRIVER_ID);
      setCurrentTrip(trip || null);
    } catch (err) {
      console.error('Error polling trips:', err);
      // Don't show error for polling failures
    }
  };

  // ============ Trip Actions ============
  const handleAcceptTrip = async () => {
    if (!currentTrip) return;
    try {
      const updatedTrip = await acceptTrip(currentTrip.id);
      setCurrentTrip(updatedTrip);
    } catch {
      setError('Error accepting trip');
    }
  };

  const handleDeclineTrip = async () => {
    if (!currentTrip) return;
    try {
      await declineTrip(currentTrip.id);
      setCurrentTrip(null);
    } catch {
      setError('Error declining trip');
    }
  };

  const handleStartTrip = async () => {
    if (!currentTrip) return;
    try {
      const updatedTrip = await startTrip(currentTrip.id);
      setCurrentTrip(updatedTrip);
    } catch {
      setError('Error starting trip');
    }
  };

  const handleCompleteTrip = async () => {
    if (!currentTrip) return;
    try {
      const updatedTrip = await completeTrip(currentTrip.id);
      setCurrentTrip(updatedTrip);
      setTimeout(() => setCurrentTrip(null), 2000);
    } catch {
      setError('Error completing trip');
    }
  };

  // ============ Cleanup ============
  useEffect(() => {
    return () => {
      stopGeolocationTracking();
      if (tripPollInterval) clearInterval(tripPollInterval);
    };
  }, [locationWatchId, locationUpdateInterval, tripPollInterval]);

  return (
    <div className="driver-view">
      <div className="driver-container">
        {/* Map */}
        <div className="map-section">
          <Map
            pickupLocation={currentTrip ? { lat: currentTrip.pickupLatitude, lon: currentTrip.pickupLongitude } : null}
            dropoffLocation={currentTrip ? { lat: currentTrip.dropoffLatitude, lon: currentTrip.dropoffLongitude } : null}
            driverLocation={currentLocation}
            driverName="You"
          />
        </div>

        {/* Control Panel */}
        <div className="control-panel">
          <h1>RideFlow</h1>

          {/* Driver Profile */}
          {driver && (
            <div className="driver-info-card">
              <h3>{driver.name}</h3>
              <div className="info-row">
                <span className="label">Rating</span>
                <span className="value">{driver.rating || 5.0} ⭐</span>
              </div>
              <div className="info-row">
                <span className="label">Total Trips</span>
                <span className="value">{driver.totalTrips || 0}</span>
              </div>
            </div>
          )}

          {error && <div className="error-message">{error}</div>}

          {/* Availability Toggle */}
          <div className="availability-section">
            <div className="status-indicator">
              <div className={`dot ${isOnline ? 'online' : 'offline'}`} />
              <span>{isOnline ? 'Online' : 'Offline'}</span>
            </div>
            <button
              className={`btn ${isOnline ? 'btn-danger' : 'btn-success'}`}
              onClick={handleToggleAvailability}
              disabled={loading}
            >
              {loading ? 'Updating…' : isOnline ? 'Go Offline' : 'Go Online'}
            </button>
          </div>

          {/* Location Status (when online) */}
          {isOnline && (
            <div className="location-section">
              <h4>Current Location</h4>
              <div className="location-display">
                <div>
                  <span className="coord-label">lat </span>
                  <span>{currentLocation.lat.toFixed(6)}</span>
                </div>
                <div>
                  <span className="coord-label">lon </span>
                  <span>{currentLocation.lon.toFixed(6)}</span>
                </div>
              </div>
              <div className="location-status">
                {locationPermission === 'granted' && (
                  <p className="status-ok">✓ GPS tracking active (updates every 4s)</p>
                )}
                {locationPermission === 'denied' && (
                  <p className="status-warning">⚠ GPS access denied. Please enable location in browser settings.</p>
                )}
                {locationPermission === null && (
                  <p className="status-info">Requesting GPS permission...</p>
                )}
              </div>
            </div>
          )}

          {/* Trip (when assigned) */}
          {currentTrip && (
            <div className="trip-section">
              <h4>Active Trip</h4>
              <div className="trip-card">
                <div className="info-row">
                  <span className="label">Trip ID</span>
                  <span className="value">#{currentTrip.id}</span>
                </div>
                <div className="info-row">
                  <span className="label">Status</span>
                  <span className="value">{currentTrip.status}</span>
                </div>
                <div className="info-row">
                  <span className="label">Distance</span>
                  <span className="value">{currentTrip.distanceKm?.toFixed(2)} km</span>
                </div>
                <div className="info-row">
                  <span className="label">Fare</span>
                  <span className="value">₹{currentTrip.estimatedFare}</span>
                </div>
              </div>

              <div className="trip-actions">
                {currentTrip.status === 'MATCHED' && (
                  <div style={{ display: 'flex', gap: '10px' }}>
                    <button className="btn btn-primary" onClick={handleAcceptTrip}>
                      Accept Ride
                    </button>
                    <button className="btn btn-danger" onClick={handleDeclineTrip}>
                      Decline
                    </button>
                  </div>
                )}
                {currentTrip.status === 'ACCEPTED' && (
                  <button className="btn btn-success" onClick={handleStartTrip}>
                    Start Trip
                  </button>
                )}
                {currentTrip.status === 'IN_PROGRESS' && (
                  <button className="btn btn-success" onClick={handleCompleteTrip}>
                    Complete Trip
                  </button>
                )}
              </div>
            </div>
          )}

          {/* Waiting state */}
          {isOnline && !currentTrip && (
            <div className="waiting">
              <p>Waiting for ride requests</p>
              <div className="waiting-dots">
                <div className="waiting-dot" />
                <div className="waiting-dot" />
                <div className="waiting-dot" />
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
