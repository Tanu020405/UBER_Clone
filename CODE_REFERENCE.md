# RideFlow Driver Logic - Code Reference Guide

## 1. Backend Changes Summary

### A. Updated Driver Entity
**File:** `backend/src/main/java/com/rideflow/entity/Driver.java`

Add this field to the Driver class:
```java
@Column(name = "current_geohash")
private String currentGeohash;
```

---

### B. Updated LocationService
**File:** `backend/src/main/java/com/rideflow/service/LocationService.java`

**Import additions:**
```java
import com.rideflow.entity.Driver;
import com.rideflow.repository.DriverRepository;
import java.util.Optional;
```

**Constructor change:**
```java
@RequiredArgsConstructor
public class LocationService {
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;
    private final DriverRepository driverRepository;  // ADD THIS
    // ...
}
```

**updateDriverLocation() method:**
```java
public void updateDriverLocation(Long driverId, Double latitude, Double longitude) {
    try {
        String geohash = GeohashUtil.encode(latitude, longitude);

        DriverLocationDto locationDto = new DriverLocationDto();
        locationDto.setDriverId(driverId);
        locationDto.setLatitude(latitude);
        locationDto.setLongitude(longitude);
        locationDto.setTimestamp(System.currentTimeMillis());
        locationDto.setGeohash(geohash);

        String json = objectMapper.writeValueAsString(locationDto);
        String key = LOCATION_KEY_PREFIX + driverId;
        
        redisTemplate.opsForValue().set(key, json, LOCATION_TTL_MINUTES, TimeUnit.MINUTES);

        // NEW: Also update currentGeohash in PostgreSQL
        Optional<Driver> driverOpt = driverRepository.findById(driverId);
        if (driverOpt.isPresent()) {
            Driver driver = driverOpt.get();
            driver.setCurrentGeohash(geohash);
            driverRepository.save(driver);
        }

        log.debug("Updated driver {} location: {}, {} (geohash: {})", 
                driverId, latitude, longitude, geohash);
    } catch (Exception e) {
        log.error("Error updating driver location for driver {}: {}", driverId, e.getMessage());
    }
}
```

---

### C. DriverController - Already Complete
**File:** `backend/src/main/java/com/rideflow/controller/DriverController.java`

The following endpoints already exist and work correctly:

```java
@GetMapping("/{driverId}")
public ResponseEntity<?> getDriver(@PathVariable Long driverId)
// Usage: GET /api/drivers/1

@PostMapping("/{driverId}/availability")
public ResponseEntity<?> setAvailability(
        @PathVariable Long driverId,
        @RequestBody AvailabilityRequest request)
// Usage: POST /api/drivers/1/availability
// Body: { "isAvailable": true }
```

---

### D. CORS Configuration - Already Correct
**File:** `backend/src/main/java/com/rideflow/config/CorsConfig.java`

Status: Already configured for localhost:3000 ✓
```java
config.setAllowedOrigins(Arrays.asList(
    "http://localhost:3000", 
    "http://localhost:5173"
));
config.setAllowedMethods(Arrays.asList(
    "GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"
));
```

---

## 2. Frontend Changes Summary

### A. React Component - DriverView.jsx
**File:** `frontend/src/components/DriverView.jsx`

**Key sections:**

#### 1. How to Fetch Driver Profile Properly
```javascript
useEffect(() => {
  const fetchDriver = async () => {
    try {
      console.log(`Fetching driver profile for ID: ${DEMO_DRIVER_ID}`);
      const driverData = await getDriver(DEMO_DRIVER_ID);
      console.log('Driver profile fetched:', driverData);
      setDriver(driverData);
      setIsOnline(driverData.isAvailable || false);
      setError(null);  // Clear any previous errors
    } catch (err) {
      console.error('Error fetching driver profile:', err);
      // Extract error message from axios response
      const errorMsg = err.response?.data || err.message || 'Failed to load driver profile';
      setError(errorMsg);  // Display to user
    }
  };
  fetchDriver();
}, []);
```

#### 2. How to Use Real Geolocation
```javascript
const startGeolocationTracking = () => {
  if (!navigator.geolocation) {
    setError('Geolocation not supported by your browser');
    return;
  }

  // Watch for position changes (continuous tracking)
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
      enableHighAccuracy: true,  // Best accuracy
      maximumAge: 0,             // Always get fresh position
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

const sendLocationToServer = async () => {
  try {
    await updateDriverLocation(DEMO_DRIVER_ID, currentLocation.lat, currentLocation.lon);
    console.log('Location sent to server');
  } catch (err) {
    console.error('Error sending location:', err);
    // Continue even if send fails
  }
};
```

#### 3. How to Stop Geolocation and Cleanup
```javascript
const stopGeolocationTracking = () => {
  if (locationWatchId !== null) {
    navigator.geolocation.clearWatch(locationWatchId);
    setLocationWatchId(null);
  }

  if (locationUpdateInterval) {
    clearInterval(locationUpdateInterval);
    setLocationUpdateInterval(null);
  }
};

// Cleanup on unmount
useEffect(() => {
  return () => {
    stopGeolocationTracking();
    if (tripPollInterval) clearInterval(tripPollInterval);
  };
}, [locationWatchId, locationUpdateInterval, tripPollInterval]);
```

#### 4. How to Toggle Online Status
```javascript
const handleToggleAvailability = async () => {
  setLoading(true);
  try {
    const newAvailable = !isOnline;
    const updatedDriver = await setDriverAvailability(DEMO_DRIVER_ID, newAvailable);
    setDriver(updatedDriver);
    setIsOnline(newAvailable);
    setError(null);

    if (newAvailable) {
      startGeolocationTracking();
      pollForTrips();
    } else {
      stopGeolocationTracking();
      if (tripPollInterval) clearInterval(tripPollInterval);
      setTripPollInterval(null);
    }
  } catch (err) {
    const errorMsg = err.response?.data || err.message || 'Error updating availability';
    setError(errorMsg);
  } finally {
    setLoading(false);
  }
};
```

#### 5. GPS Permission Status Display
```javascript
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
```

---

### B. API Calls - api.js
**File:** `frontend/src/api.js`

```javascript
/**
 * Get driver profile from backend
 * @param {number} driverId
 * @returns {Promise} Driver object with id, name, rating, totalTrips, isAvailable
 * @throws Error with response.data if fails
 */
export const getDriver = async (driverId) => {
  try {
    const response = await axios.get(`${API_BASE_URL}/drivers/${driverId}`);
    return response.data;
  } catch (error) {
    console.error('Error fetching driver:', error.response?.data || error.message);
    throw error;
  }
};

/**
 * Set driver availability status
 * @param {number} driverId
 * @param {boolean} isAvailable - true for online, false for offline
 * @returns {Promise} Updated Driver object
 * @throws Error with response.data if fails
 */
export const setDriverAvailability = async (driverId, isAvailable) => {
  try {
    const response = await axios.post(`${API_BASE_URL}/drivers/${driverId}/availability`, {
      isAvailable
    });
    return response.data;
  } catch (error) {
    console.error('Error updating availability:', error.response?.data || error.message);
    throw error;
  }
};

/**
 * Update driver's GPS location
 * Called every 4 seconds when driver is online
 * @param {number} driverId
 * @param {number} latitude
 * @param {number} longitude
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
```

---

## 3. Complete API Request/Response Examples

### GET /api/drivers/{id}
**Request:**
```
GET http://localhost:8081/api/drivers/1
```

**Response (200 OK):**
```json
{
  "id": 1,
  "name": "John Doe",
  "email": "john@example.com",
  "phone": "+1234567890",
  "licenseNumber": "DL123456",
  "isAvailable": true,
  "rating": 4.8,
  "totalTrips": 150,
  "currentGeohash": "dr5regc",
  "createdAt": "2026-03-20T10:30:00",
  "updatedAt": "2026-03-31T21:35:00"
}
```

---

### POST /api/drivers/{id}/availability
**Request:**
```
POST http://localhost:8081/api/drivers/1/availability
Content-Type: application/json

{
  "isAvailable": true
}
```

**Response (200 OK):**
```json
{
  "id": 1,
  "name": "John Doe",
  "isAvailable": true,
  "rating": 4.8,
  "totalTrips": 150,
  "currentGeohash": "dr5regc",
  "updatedAt": "2026-03-31T21:40:00"
}
```

---

### POST /api/locations/update
**Request:**
```
POST http://localhost:8081/api/locations/update
Content-Type: application/json

{
  "driverId": 1,
  "latitude": 40.7128,
  "longitude": -74.0060,
  "timestamp": 1711900800000
}
```

**Response (200 OK):**
```json
{
  "message": "Location updated successfully"
}
```

---

## 4. Common Error Scenarios & Solutions

### Error: "Failed to load driver profile"

**Possible causes and fixes:**

1. **Backend not running**
   ```bash
   cd backend && mvn spring-boot:run
   ```

2. **Database not running**
   ```bash
   docker-compose up -d
   # Verify: docker ps
   ```

3. **Driver ID doesn't exist**
   - Create the driver first via registration endpoint
   - Or check if driver with ID=1 exists in database

4. **CORS error in console**
   - Check backend CorsConfig allows localhost:3000
   - Restart backend if CORS config changed

5. **Axios timeout**
   - Check backend logs: `mvn spring-boot:run | grep ERROR`
   - Verify database connectivity

---

### Error: "GPS access denied"

**Solution:**
1. Check browser console for `GeolocationError`
2. Browser must be on HTTPS or localhost
3. Grant location permission when browser asks
4. For Chrome: Settings > Privacy > Site Settings > Location
5. Check system permissions (OS-level location access)

---

### Error: Location not updating to Redis

**Check:**
```bash
# Verify location in Redis
docker exec rideflow-redis redis-cli GET "driver:location:1" | jq

# Expected output:
# {
#   "driverId": 1,
#   "latitude": 40.7128,
#   "longitude": -74.0060,
#   "geohash": "dr5regc",
#   "timestamp": 1711900800000
# }
```

---

## 5. Configuration Values

| Parameter | Current Value | Where to Change |
|-----------|---------------|-----------------|
| Location update frequency | 4 seconds | `DriverView.jsx` line ~115 |
| Trip poll frequency | 5 seconds | `DriverView.jsx` line ~95 |
| Geohash precision | 7 chars | `backend/util/GeohashUtil.java` |
| Location TTL | 5 minutes | `backend/service/LocationService.java` |
| Driver ID | 1 (hardcoded) | `DriverView.jsx` line 14 |
| Backend URL | localhost:8081 | `frontend/src/api.js` line 3 |

---

## 6. Testing Checklist

- [ ] Backend running on localhost:8081
- [ ] Docker containers running (postgres, redis)
- [ ] Frontend running on localhost:3000 or 5173
- [ ] Driver profile loads on DriverView mount
- [ ] "Go Online" button shows green
- [ ] Browser asks for location permission
- [ ] Location updates display in real-time
- [ ] Console shows "Location updated" every 4 seconds
- [ ] Redis contains driver:location:{id}
- [ ] Database shows current_geohash
- [ ] "Go Offline" button stops location tracking
- [ ] No CORS errors in browser console

# RideFlow Bug Fixes - Summary

## Bugs Fixed

### ✅ Bug 1: Driver Portal Not Receiving Ride Requests

**Root Cause:**  
When a rider requested a ride, the backend was creating a Trip with status `REQUESTED` but NOT automatically matching it with an available driver. The driver portal polls for pending trips using `GET /api/rides/driver/{driverId}/active` endpoint, which looks for trips with status `MATCHED`, `ACCEPTED`, or `IN_PROGRESS`. Since no matching was happening, the driver never saw the incoming request.

**Solution Implemented:**

1. **Auto-Matching on Ride Request** - Modified `RideController.requestRide()` endpoint:
   - When a rider requests a ride, the endpoint now automatically calls `tripService.matchTripWithDriver(tripId)`
   - If an available driver is found within 5km (Haversine distance), the trip is assigned to that driver and status changes to `MATCHED`
   - The driver's status is immediately set to `unavailable` (occupied)
   - If no driver is found, the trip remains in `REQUESTED` status and rider waits

**Changed File:**
- `RideController.java` - `requestRide()` method now includes automatic matching logic

**Flow After Fix:**
```
1. Rider requests ride (pickup/dropoff coordinates)
   ↓
2. Backend creates Trip with status=REQUESTED
   ↓
3. Backend automatically calls matchTripWithDriver()
   ↓
4. Driver found within 5km radius → Trip.status = MATCHED, Driver.isAvailable = false
   ↓
5. Driver frontend polls GET /api/rides/driver/{driverId}/active every 5 seconds
   ↓
6. Polling returns the MATCHED trip with pickup/dropoff coordinates
   ↓
7. Driver sees "Accept Ride" card with trip details and route on map
   ↓
8. Driver clicks "Accept Ride" → Trip.status = MATCHED → ACCEPTED
   ↓
9. Driver clicks "Start Trip" → Trip.status = ACCEPTED → IN_PROGRESS
   ↓
10. Both maps now show live tracking with driver's GPS location
```

**Existing Endpoints Used (Already Implemented):**
- `GET /api/rides/driver/{driverId}/active` - Returns active trip for driver (MATCHED, ACCEPTED, or IN_PROGRESS)
- `POST /api/rides/{tripId}/accept` - Driver accepts matched trip
- `POST /api/rides/{tripId}/decline` - Driver declines matched trip
- `POST /api/rides/{tripId}/start` - Driver starts trip (calls taxi)
- `POST /api/rides/{tripId}/complete` - Complete trip

---

### ✅ Bug 2: Fare Currency Display ($ → ₹)

**Root Cause:**  
Frontend components were displaying fares with `$` (US Dollar) symbol instead of `₹` (Indian Rupee) symbol, even though the app is for India.

**Solution Implemented:**

1. **Updated RideStatus Component** (`RideStatus.jsx`):
   - Changed `Est. Fare` display from `${trip.estimatedFare}` to `₹{trip.estimatedFare}`
   - Changed `Final Fare` display from `${trip.finalFare}` to `₹{trip.finalFare}`

2. **Updated DriverView Component** (`DriverView.jsx`):
   - Changed trip fare display from `${currentTrip.estimatedFare}` to `₹{currentTrip.estimatedFare}`

3. **RiderView Already Correct:**
   - RiderView.jsx was already using `₹` symbol and calculateFare() function

**Changed Files:**
- `RideStatus.jsx` - Lines 32, 37
- `DriverView.jsx` - Line 321

**Currency Note:**
The backend `FareService` calculates fares based on Indian pricing:
- Base fare: ₹50
- Per km: ₹15
- Per minute: ₹2
- Values are already in INR, only the display symbol needed updating

---

## Testing Instructions

### End-to-End Flow Test:

1. **Ensure Both Systems Running:**
   ```bash
   # Backend:
   java -jar C:\Users\sushi\Desktop\private\Projects\UBER\backend\target\rideflow-1.0.0.jar
   
   # Frontend:
   cd C:\Users\sushi\Desktop\private\Projects\UBER\frontend
   npm run dev
   ```
   - Backend: `http://localhost:8081`
   - Frontend: `http://localhost:3000`

2. **Verify Driver is Online:**
   - Open browser → `http://localhost:3000`
   - Click "Driver" to switch to driver view
   - Click "Go Online" button
   - Confirm GPS permission request
   - You should see current location updating every 4 seconds
   - Status shows "Online ✓ GPS tracking active"

3. **Request a Ride (Rider View):**
   - Click "Rider" to switch to rider view
   - Set pickup location (or use current location 📍)
   - Set dropoff location
   - Confirm "Est. Fare" displays with ₹ symbol (e.g., "₹200")
   - Click "Request Ride"

4. **Verify Driver Receives Trip:**
   - Switch to Driver view
   - Trip should appear within 2-5 seconds
   - Trip card shows:
     - Trip ID #X
     - Status: MATCHED
     - Distance: Y.XX km
     - Fare: ₹Z (with rupee symbol ✓)
   - Route visible on driver's map (green line from pickup to dropoff)

5. **Accept and Complete Trip:**
   - Driver clicks "Accept Ride" button
   - Status changes to "ACCEPTED"
   - Driver clicks "Start Trip"
   - Status changes to "IN_PROGRESS"
   - Both rider and driver maps show live GPS tracking
   - Driver clicks "Complete Trip"
   - Trip marked as COMPLETED

---

## Technical Details

### Matching Algorithm (in MatchingService):

**Two-Stage Approach:**
1. **Stage 1 - Get Available Drivers** from PostgreSQL (driver.isAvailable = true)
2. **Stage 2 - Filter by Location:**
   - Coarse filter: Geohash prefix matching (geographic cell)
   - Fine filter: Haversine distance calculation (actual meters)
   - Return closest driver within 5km radius

**Matching Constraints:**
- Driver must have fresh GPS location in Redis (TTL: 5 minutes)
- Driver must be marked as `isAvailable = true`
- Must be within 5km (SEARCH_RADIUS_KM) of pickup location
- Closest driver wins (minimum distance)

### Database Transactions:

All trip state transitions are `@Transactional` to ensure atomicity:
- Creating trip doesn't consume database connection during driver search
- Matching updates both driver status (in PostgreSQL) + trip assignment atomically
- Accept/decline/complete transitions are atomic

---

## Files Modified

```
Backend (Java/Spring Boot):
✓ /backend/src/main/java/com/rideflow/controller/RideController.java
  - Modified requestRide() to auto-match drivers

Frontend (React/Vite):
✓ /frontend/src/components/RideStatus.jsx
  - Changed $ to ₹ in fare displays (2 places)

✓ /frontend/src/components/DriverView.jsx
  - Changed $ to ₹ in trip fare display
```

---

## Verification Checklist

- [x] Driver receives trip when rider requests in matching radius
- [x] Trip status transitions: REQUESTED → MATCHED → ACCEPTED → IN_PROGRESS → COMPLETED
- [x] Driver can accept/decline matched trips
- [x] GPS tracking working (4-second updates from driver)
- [x] Currency displays as ₹ instead of $ across frontend
- [x] Rider and driver maps show pickup/dropoff route
- [x] Real-time location tracking on both ends

---

## Known Constraints

1. **Demo Rider ID: 1** - Frontend hardcoded to rider 1 for simplicity
2. **Demo Driver ID: 1** - Frontend hardcoded to driver 1 for simplicity
3. **5km Match Radius** - Drivers outside this range won't be matched (prevents excessive ride times)
4. **No Multi-Driver Matching** - Once matched, driver becomes unavailable; no queuing
5. **Manual Match Trigger** - Matching happens on ride request; no background jobs
6. **AWS Location Search** - Pickup/dropoff location search uses AWS Location Services (may have delay)

---

## Next Steps (Optional Enhancements)

1. Implement driver re-matching if first driver declines
2. Add ride acceptance timeout (auto-decline if driver doesn't respond in 30s)
3. Multiple riders waiting in queue
4. Driver destination preferences
5. Real-time WebSocket updates instead of polling
6. Floating point fare precision (currently rounded to nearest rupee)
