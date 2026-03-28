import { useState, useEffect, useRef } from 'react';
import { Geo } from '@aws-amplify/geo';
import { Auth } from 'aws-amplify';
import { LocationClient, CalculateRouteCommand } from '@aws-sdk/client-location';
import { awsExports } from '../aws-exports';
import { Map } from './Map';
import { RideStatus } from './RideStatus';
import {
  requestRide,
  getTripStatus,
  matchTrip,
  completeTrip,
  cancelTrip
} from '../api';
import '../styles/RiderView.css';

function LocationSearchInput({ placeholder, value, onSelect, disabled }) {
  const [query, setQuery] = useState(value);
  const [results, setResults] = useState([]);
  const [showDropdown, setShowDropdown] = useState(false);
  const [searchError, setSearchError] = useState(null);
  const [isSearching, setIsSearching] = useState(false);

  useEffect(() => {
    setQuery(value);
  }, [value]);

  const handleSearch = async (text) => {
    setQuery(text);
    if (text.length > 2) {
      try {
        setSearchError(null);
        setIsSearching(true);
        setShowDropdown(true);
        const response = await Geo.searchByText(text, { maxResults: 5 });
        setResults(response || []);
        setIsSearching(false);
      } catch (err) {
        console.error('Error searching location:', err);
        setSearchError(err.message || String(err));
        setResults([]);
        setIsSearching(false);
      }
    } else {
      setResults([]);
      setShowDropdown(false);
      setSearchError(null);
      setIsSearching(false);
    }
  };

  const handleSelect = (place) => {
    setQuery(place.label);
    setShowDropdown(false);
    onSelect({
      lat: place.geometry.point[1],
      lon: place.geometry.point[0],
      address: place.label
    });
  };

  return (
    <div className="autocomplete-container">
      <input
        type="text"
        placeholder={placeholder}
        value={query}
        onChange={(e) => handleSearch(e.target.value)}
        onFocus={() => { if (results.length > 0 || searchError || isSearching) setShowDropdown(true); }}
        onBlur={() => setTimeout(() => setShowDropdown(false), 200)}
        disabled={disabled}
        autoComplete="new-password"
        spellCheck="false"
      />
      {showDropdown && (results.length > 0 || searchError || isSearching) && (
        <ul className="autocomplete-dropdown">
          {isSearching ? (
            <li className="autocomplete-error" style={{ color: 'var(--text-3)' }}>Searching AWS Location...</li>
          ) : searchError ? (
            <li className="autocomplete-error">⚠️ AWS Error: {searchError}</li>
          ) : results.length === 0 ? (
            <li className="autocomplete-error" style={{ color: 'var(--text-3)' }}>No matches found</li>
          ) : (
            results.map((place, idx) => (
              <li key={idx} onClick={() => handleSelect(place)}>
                {place.label}
              </li>
            ))
          )}
        </ul>
      )}
    </div>
  );
}


export function RiderView() {
  const DEMO_RIDER_ID = 1;

  const [pickupLocation, setPickupLocation]   = useState(null);
  const [dropoffLocation, setDropoffLocation] = useState(null);
  const [routeData, setRouteData]             = useState(null); // Holds ETA, distance, and geometry
  
  // Trip state
  const [currentTrip, setCurrentTrip]     = useState(null);
  const [loading, setLoading]             = useState(false);
  const [error, setError]                 = useState(null);
  const [pollInterval, setPollInterval]   = useState(null);

  // 1. Current Location Feature
  const handleGetCurrentLocation = () => {
    if ('geolocation' in navigator) {
      setLoading(true);
      navigator.geolocation.getCurrentPosition(
        async (position) => {
          const lat = position.coords.latitude;
          const lon = position.coords.longitude;
          
          try {
            // Reverse geocode to get address string
            const result = await Geo.searchByCoordinates([lon, lat]);
            const address = result?.label || `${lat.toFixed(4)}, ${lon.toFixed(4)}`;
            setPickupLocation({ lat, lon, address });
          } catch (err) {
            // Fallback if place index fails
            setPickupLocation({ lat, lon, address: 'Current Location' });
          }
          setLoading(false);
        },
        (err) => {
          setError('Could not fetch location. Please ensure location services are enabled.');
          setLoading(false);
        }
      );
    } else {
      setError('Geolocation is not supported by your browser.');
    }
  };

  // 3. Routing & Fare Calculation Feature
  useEffect(() => {
    const fetchRoute = async () => {
      if (pickupLocation && dropoffLocation) {
        try {
          const credentials = await Auth.currentCredentials();
          const client = new LocationClient({ 
            region: awsExports.region, 
            credentials: Auth.essentialCredentials(credentials) 
          });

          const command = new CalculateRouteCommand({
            CalculatorName: awsExports.custom.routeCalculator,
            DeparturePosition: [pickupLocation.lon, pickupLocation.lat],
            DestinationPosition: [dropoffLocation.lon, dropoffLocation.lat],
            IncludeLegGeometry: true
          });

          const response = await client.send(command);
          const leg = response.Legs[0];
          
          setRouteData({
            distance: leg.Distance, // in km
            durationSeconds: leg.DurationSeconds,
            geometry: leg.Geometry, // GeoJSON LineString
            fareEst: calculateFare(leg.Distance, leg.DurationSeconds)
          });
          setError(null);
        } catch (err) {
          console.error("Routing error:", err);
          setError("Could not calculate route. Ensure aws-exports RouteCalculator name is correct.");
          setRouteData(null);
        }
      } else {
        setRouteData(null);
      }
    };

    fetchRoute();
  }, [pickupLocation, dropoffLocation]);

  const calculateFare = (distanceKm, durationSecs) => {
    const baseFare = 50.0;
    const perKm = 10.0;
    const perMin = 2.0;
    const durationMins = durationSecs / 60;
    const total = baseFare + (distanceKm * perKm) + (durationMins * perMin);
    return Math.max(50.0, total).toFixed(0); // Minimum ₹50 fare
  };

  const handleRequestRide = async () => {
    if (!pickupLocation || !dropoffLocation) {
      setError('Please select both Pickup and Dropoff locations.');
      return;
    }

    setLoading(true);
    setError(null);
    try {
      const pLat = pickupLocation.lat;
      const pLon = pickupLocation.lon;
      const dLat = dropoffLocation.lat;
      const dLon = dropoffLocation.lon;

      const trip = await requestRide(DEMO_RIDER_ID, pLat, pLon, dLat, dLon);
      setCurrentTrip(trip);

      setTimeout(async () => {
        try {
          const matchedTrip = await matchTrip(trip.id);
          setCurrentTrip(matchedTrip);
        } catch {
          setError('No drivers available. Please try again.');
        }
      }, 1000);

      const interval = setInterval(async () => {
        try {
          const updatedTrip = await getTripStatus(trip.id);
          setCurrentTrip(updatedTrip);
          if (updatedTrip.status === 'COMPLETED' || updatedTrip.status === 'CANCELLED') {
            clearInterval(interval);
          }
        } catch (err) {
          console.error('Error polling trip status:', err);
        }
      }, 4000);

      setPollInterval(interval);
    } catch (err) {
      setError(err.message || 'Error requesting ride');
    } finally {
      setLoading(false);
    }
  };

  const handleCancelRide = async () => {
    try {
      const cancelled = await cancelTrip(currentTrip.id);
      setCurrentTrip(cancelled);
      if (pollInterval) clearInterval(pollInterval);
      setPollInterval(null);
    } catch (err) {
      setError(err.message || 'Error cancelling ride');
    }
  };

  const handleCompleteRide = async () => {
    try {
      const completed = await completeTrip(currentTrip.id);
      setCurrentTrip(completed);
      if (pollInterval) clearInterval(pollInterval);
      setPollInterval(null);
    } catch (err) {
      setError(err.message || 'Error completing ride');
    }
  };

  useEffect(() => {
    return () => { if (pollInterval) clearInterval(pollInterval); };
  }, [pollInterval]);

  return (
    <div className="rider-view">
      <div className="rider-container">
        <div className="map-section">
          <Map
            pickupLocation={pickupLocation}
            dropoffLocation={dropoffLocation}
            routeGeometry={routeData?.geometry}
            driverLocation={
              currentTrip?.driverLatitude
                ? { lat: currentTrip.driverLatitude, lon: currentTrip.driverLongitude }
                : null
            }
            driverName={currentTrip?.driverName}
          />
        </div>

        <div className="control-panel">
          <h1>RideFlow</h1>

          {!currentTrip ? (
            <div className="request-section">
              <h3>Where to?</h3>

              {/* Autocomplete Pick & Drop */}
              <div className="location-group">
                <div className="location-group-header pickup">↑ Pickup</div>
                <div className="location-group-divider" />
                
                <LocationSearchInput 
                  placeholder="Enter pickup location"
                  value={pickupLocation?.address || ''}
                  onSelect={setPickupLocation}
                  disabled={loading}
                />
                
                <button 
                  className="btn-location" 
                  onClick={handleGetCurrentLocation}
                  disabled={loading}
                >
                  📍 Use Current Location
                </button>
              </div>

              <div className="location-group">
                <div className="location-group-header dropoff">↓ Dropoff</div>
                <div className="location-group-divider" />
                
                <LocationSearchInput 
                  placeholder="Enter destination"
                  value={dropoffLocation?.address || ''}
                  onSelect={setDropoffLocation}
                  disabled={loading}
                />
              </div>

              {/* Route Info / ETA Board */}
              {routeData && (
                <div className="route-info-board">
                  <div className="route-metric">
                    <span>ETA</span>
                    <strong> {Math.ceil(routeData.durationSeconds / 60)} min</strong>
                  </div>
                  <div className="route-metric">
                    <span>Dist</span>
                    <strong> {routeData.distance.toFixed(1)} km</strong>
                  </div>
                  <div className="route-metric fare-highlight">
                    <span>Est. Fare</span>
                    <strong> ₹{routeData.fareEst}</strong>
                  </div>
                </div>
              )}

              {error && <div className="error-message">{error}</div>}

              <button
                className="btn btn-primary btn-large request-btn"
                onClick={handleRequestRide}
                disabled={loading || !pickupLocation || !dropoffLocation}
              >
                {loading ? 'Finding your ride…' : 'Request Ride'}
              </button>
            </div>
          ) : (
            <RideStatus
              trip={currentTrip}
              onCancel={handleCancelRide}
              onComplete={handleCompleteRide}
            />
          )}
        </div>
      </div>
    </div>
  );
}
