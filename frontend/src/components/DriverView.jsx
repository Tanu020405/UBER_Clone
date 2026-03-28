import { useState, useEffect } from 'react';
import { Map } from './Map';
import {
  getDriver,
  setDriverAvailability,
  updateDriverLocation,
  getActiveTrips,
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
  const [locationInterval, setLocationInterval] = useState(null);
  const [currentTrip, setCurrentTrip] = useState(null);
  const [tripPollInterval, setTripPollInterval] = useState(null);

  useEffect(() => {
    const fetchDriver = async () => {
      try {
        const driverData = await getDriver(DEMO_DRIVER_ID);
        setDriver(driverData);
        setIsOnline(driverData.isAvailable || false);
      } catch {
        setError('Failed to load driver profile');
      }
    };
    fetchDriver();
  }, []);

  const handleToggleAvailability = async () => {
    setLoading(true);
    try {
      const newAvailable = !isOnline;
      await setDriverAvailability(DEMO_DRIVER_ID, newAvailable);
      setIsOnline(newAvailable);

      if (newAvailable) {
        startLocationUpdates();
        pollForTrips();
      } else {
        if (locationInterval) clearInterval(locationInterval);
        setLocationInterval(null);
        if (tripPollInterval) clearInterval(tripPollInterval);
        setTripPollInterval(null);
      }
    } catch {
      setError('Error updating availability');
    } finally {
      setLoading(false);
    }
  };

  const updateLocationOnServer = async () => {
    try {
      await updateDriverLocation(DEMO_DRIVER_ID, currentLocation.lat, currentLocation.lon);
    } catch (err) {
      console.error('Error updating location:', err);
    }
  };

  const startLocationUpdates = () => {
    updateLocationOnServer();
    const interval = setInterval(updateLocationOnServer, 10000);
    setLocationInterval(interval);
  };

  const handleUpdateLocation = async () => {
    const newLat = currentLocation.lat + (Math.random() - 0.5) * 0.01;
    const newLon = currentLocation.lon + (Math.random() - 0.5) * 0.01;
    setCurrentLocation({ lat: newLat, lon: newLon });
    try {
      await updateDriverLocation(DEMO_DRIVER_ID, newLat, newLon);
    } catch (err) {
      console.error('Error updating location:', err);
    }
  };

  const pollForTrips = () => {
    const interval = setInterval(async () => {
      try {
        // Placeholder — real app would call a driver-trip endpoint
      } catch (err) {
        console.error('Error polling trips:', err);
      }
    }, 5000);
    setTripPollInterval(interval);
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

  useEffect(() => {
    return () => {
      if (locationInterval) clearInterval(locationInterval);
      if (tripPollInterval) clearInterval(tripPollInterval);
    };
  }, [locationInterval, tripPollInterval]);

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

          {/* Location (when online) */}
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
              <button className="btn btn-secondary" onClick={handleUpdateLocation}>
                Simulate Movement
              </button>
              <p className="hint">Auto-updates every 10 seconds</p>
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
                  <span className="value">${currentTrip.estimatedFare}</span>
                </div>
              </div>

              <div className="trip-actions">
                {currentTrip.status === 'MATCHED' && (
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
