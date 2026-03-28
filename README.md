# 🚗 RideFlow - Simplified Uber-Like Ride-Hailing App

A portfolio project demonstrating a complete ride-hailing system built with Spring Boot, React, and real-time location tracking.

## 📋 Table of Contents

1. [Architecture Overview](#architecture-overview)
2. [Tech Stack](#tech-stack)
3. [Project Structure](#project-structure)
4. [Setup Instructions](#setup-instructions)
5. [API Endpoints](#api-endpoints)
6. [Features Explained](#features-explained)
7. [How Driver Matching Works](#how-driver-matching-works)
8. [Database Schema](#database-schema)
9. [Redis Data Structure](#redis-data-structure)
10. [Deployment](#deployment)

---

## 🏗️ Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                    FRONTEND (React + Leaflet)                   │
│                    (Localhost:3000)                             │
│  ┌──────────────────────┐      ┌──────────────────────┐         │
│  │   Rider View         │      │   Driver View        │         │
│  │ • Request ride       │      │ • Go online/offline  │         │
│  │ • View driver on map │      │ • Update location    │         │
│  │ • Track progress     │      │ • Accept/complete    │         │
│  │ • Confirm completion │      │   trips              │         │
│  └──────────────────────┘      └──────────────────────┘         │
│                │                         │                      │
│                └─────────────┬───────────┘                      │
│                              │ HTTP REST                        │
└──────────────────────────────┼──────────────────────────────────┘
                               │
┌──────────────────────────────┼──────────────────────────────────┐
│             BACKEND (Spring Boot)                               │
│             (Localhost:8080)                                    │
│                              │                                  │
│  ┌────────────────────────────┴─────────────────────────┐      │
│  │                 Controllers                          │      │
│  │ • RideController (request, match, track)            │      │
│  │ • DriverController (register, availability)         │      │
│  │ • LocationController (update, get driver location)  │      │
│  └────────────────────────────┬─────────────────────────┘      │
│                               │                                │
│  ┌────────────────────────────┴─────────────────────────┐      │
│  │              Service Layer (Business Logic)          │      │
│  │ • TripService (lifecycle: REQUESTED→MATCHED→        │      │
│  │              IN_PROGRESS→COMPLETED)                 │      │
│  │ • MatchingService (geohash + Haversine distance)    │      │
│  │ • LocationService (Redis operations)                │      │
│  │ • FareService (Haversine distance calculation)      │      │
│  │ • DriverService (registration, availability)        │      │
│  └────────────────────────────┬─────────────────────────┘      │
│                               │                                │
│        ┌──────────────────────┼──────────────────────┐         │
│        │                      │                      │         │
│  ┌─────┴──────┐       ┌──────┴──────┐      ┌───────┴───┐     │
│  │PostgreSQL  │       │Redis        │      │Utilities  │     │
│  │Data        │       │Real-time    │      │• Geohash │     │
│  │• Users     │       │location     │      │• Haversine│    │
│  │• Drivers   │       │tracking     │      │           │     │
│  │• Trips     │       │(geohash-    │      │           │     │
│  │            │       │indexed)     │      │           │     │
│  └────────────┘       └─────────────┘      └───────────┘     │
│                                                               │
└───────────────────────────────────────────────────────────────┘

┌─────────────────┬─────────────────┐
│    Databases    │  Docker Compose │
├─────────────────┼─────────────────┤
│ PostgreSQL:5432 │  rideflow-      │
│ Redis:6379      │  postgres       │
│                 │  rideflow-redis │
└─────────────────┴─────────────────┘
```

---

## 🛠️ Tech Stack

### **Backend**
- **Framework**: Spring Boot 3.2.3
- **ORM**: Spring Data JPA / Hibernate
- **Database**: PostgreSQL 15 (persistent data)
- **Caching**: Spring Data Redis (real-time locations)
- **Language**: Java 17
- **Libraries**:
  - `geohash-java` - Geographic location encoding
  - `lombok` - Code generation (reduce boilerplate)
  - `jackson` - JSON serialization

### **Frontend**
- **Library**: React 18
- **Build Tool**: Vite 5
- **Mapping**: Leaflet.js + OpenStreetMap
- **HTTP Client**: Axios
- **Styling**: CSS3

### **Infrastructure**
- **Containerization**: Docker & Docker Compose
- **Databases**: PostgreSQL + Redis

---

## 📁 Project Structure

```
UBER/
├── backend/
│   ├── src/main/
│   │   ├── java/com/rideflow/
│   │   │   ├── RideFlowApplication.java          [Main Spring Boot App]
│   │   │   ├── entity/
│   │   │   │   ├── User.java                     [Rider entity]
│   │   │   │   ├── Driver.java                   [Driver entity]
│   │   │   │   ├── Trip.java                     [Trip/Ride entity]
│   │   │   │   └── TripStatus.java               [Enum: REQUESTED, MATCHED, etc]
│   │   │   ├── repository/
│   │   │   │   ├── UserRepository.java           [JPA repo for users]
│   │   │   │   ├── DriverRepository.java         [JPA repo for drivers]
│   │   │   │   └── TripRepository.java           [JPA repo for trips]
│   │   │   ├── service/
│   │   │   │   ├── TripService.java              [Trip lifecycle management]
│   │   │   │   ├── MatchingService.java          [Geohash-based matching]
│   │   │   │   ├── LocationService.java          [Redis location ops]
│   │   │   │   ├── FareService.java              [Fare calculation]
│   │   │   │   └── DriverService.java            [Driver management]
│   │   │   ├── controller/
│   │   │   │   ├── RideController.java           [Ride request/tracking endpoints]
│   │   │   │   ├── DriverController.java         [Driver management endpoints]
│   │   │   │   └── LocationController.java       [Location update endpoints]
│   │   │   ├── config/
│   │   │   │   └── RedisConfig.java              [Redis template config]
│   │   │   ├── dto/
│   │   │   │   ├── RideRequestDto.java           [Request DTO]
│   │   │   │   ├── DriverLocationDto.java        [Location DTO]
│   │   │   │   ├── TripDto.java                  [Trip response DTO]
│   │   │   │   └── LocationDto.java              [Generic location DTO]
│   │   │   └── util/
│   │   │       ├── GeohashUtil.java              [Geohash encoding/matching]
│   │   │       └── HaversineUtil.java            [Distance calculation]
│   │   └── resources/
│   │       └── application.properties            [Spring configuration]
│   └── pom.xml                                   [Maven dependencies]
│
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   │   ├── RiderView.jsx                     [Rider UI: request & track]
│   │   │   ├── DriverView.jsx                    [Driver UI: online & trips]
│   │   │   ├── Map.jsx                           [Leaflet map component]
│   │   │   └── RideStatus.jsx                    [Trip status display]
│   │   ├── pages/
│   │   ├── App.jsx                               [Main React component]
│   │   ├── App.css                               [App styles]
│   │   ├── main.jsx                              [React entry point]
│   │   ├── index.css                             [Global styles]
│   │   ├── api.js                                [API client functions]
│   │   └── styles/
│   │       ├── Map.css
│   │       ├── RiderView.css
│   │       └── DriverView.css
│   ├── public/
│   ├── index.html                                [HTML entry point]
│   ├── package.json                              [NPM dependencies]
│   ├── vite.config.js                            [Vite config]
│
├── docker-compose.yml                            [PostgreSQL + Redis setup]
└── README.md                                     [This file]
```

---

## 🚀 Setup Instructions

### **Prerequisites**

- Docker & Docker Compose installed
- Java 17+ (for Spring Boot development)
- Node.js 18+ (for React frontend)
- Maven 3.8+ (for building Spring Boot)
- Git

### **1️⃣ Start Databases with Docker**

```bash
# Navigate to project root
cd UBER

# Start PostgreSQL and Redis containers
docker-compose up -d

# Verify containers are running
docker-compose ps

# Check logs if needed
docker-compose logs -f postgres
docker-compose logs -f redis
```

**Database credentials:**
- PostgreSQL: `jdbc:postgresql://localhost:5432/rideflow_db`
  - Username: `rideflow`
  - Password: `rideflow_pass`
- Redis: `localhost:6379`

### **2️⃣ Start the Backend (Spring Boot)**

```bash
# Navigate to backend directory
cd backend

# Install dependencies and build
mvn clean install

# Run the application
mvn spring-boot:run

# Or run the compiled JAR
java -jar target/rideflow-1.0.0.jar
```

**Backend will be available at:**
- http://localhost:8080
- API base: http://localhost:8080/api

**First time setup:**
- Spring Boot will auto-create the database schema from entities
- Check `application.properties` for database connection details

### **3️⃣ Start the Frontend (React + Vite)**

```bash
# Navigate to frontend directory
cd frontend

# Install dependencies
npm install

# Start development server
npm run dev

# Build for production
npm run build
```

**Frontend will be available at:**
- http://localhost:3000

### **4️⃣ Test the Application**

**Demo User IDs:**
- Rider ID: `1`
- Driver ID: `1`

**Example rider workflow:**
1. Go to http://localhost:3000
2. Click "I'm a Rider"
3. Use default coordinates or enter custom ones
4. Click "Request Ride"
5. System will automatically match with the demo driver
6. Map will show driver's location updating every 4 seconds
7. Click "Mark as Arrived" when trip reaches IN_PROGRESS state

**Example driver workflow:**
1. Go to http://localhost:3000
2. Click "I'm a Driver"
3. Click "Go Online" to set availability
4. Location updates automatically every 10 seconds
5. Wait for ride assignments from riders
6. Click "Start Trip" when a ride appears
7. Click "Complete Trip" when finished

---

## 📡 API Endpoints

### **Rider Endpoints** (`/api/rides`)

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/rides/request` | Create a new ride request |
| `GET` | `/rides/{tripId}` | Get trip status & driver location |
| `GET` | `/rides/rider/{riderId}/active` | Get all active trips for rider |
| `POST` | `/rides/{tripId}/match` | Trigger driver matching |
| `POST` | `/rides/{tripId}/start` | Driver picked up rider |
| `POST` | `/rides/{tripId}/complete` | Rider dropped off |
| `POST` | `/rides/{tripId}/cancel` | Cancel trip |

### **Driver Endpoints** (`/api/drivers`)

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/drivers/register` | Register new driver |
| `GET` | `/drivers/{driverId}` | Get driver profile |
| `POST` | `/drivers/{driverId}/availability` | Set online/offline |
| `POST` | `/drivers/{driverId}/rating` | Update driver rating |

### **Location Endpoints** (`/api/locations`)

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/locations/update` | Update driver location (called every 10s) |
| `GET` | `/locations/{driverId}` | Get driver's current location |

---

### **Request/Response Examples**

#### Request a Ride
```bash
curl -X POST http://localhost:8080/api/rides/request \
  -H "Content-Type: application/json" \
  -d '{
    "riderId": 1,
    "pickupLatitude": 40.7128,
    "pickupLongitude": -74.0060,
    "dropoffLatitude": 40.7580,
    "dropoffLongitude": -73.9855,
    "pickupAddress": "123 Main St",
    "dropoffAddress": "Times Square"
  }'
```

**Response:**
```json
{
  "id": 1,
  "riderId": 1,
  "status": "REQUESTED",
  "pickupLatitude": 40.7128,
  "pickupLongitude": -74.0060,
  "dropoffLatitude": 40.7580,
  "dropoffLongitude": -73.9855,
  "distanceKm": 6.42,
  "estimatedFare": 12.63
}
```

#### Match Trip with Driver
```bash
curl -X POST http://localhost:8080/api/rides/1/match
```

**Response:**
```json
{
  "id": 1,
  "riderId": 1,
  "driverId": 1,
  "status": "MATCHED",
  "estimatedFare": 12.63,
  "driverName": "John Doe",
  "driverPhone": "+1234567890",
  "driverRating": 4.8,
  "driverLatitude": 40.7200,
  "driverLongitude": -74.0100
}
```

#### Update Driver Location
```bash
curl -X POST http://localhost:8080/api/locations/update \
  -H "Content-Type: application/json" \
  -d '{
    "driverId": 1,
    "latitude": 40.7200,
    "longitude": -74.0100,
    "timestamp": 1708992000000
  }'
```

---

## 🎯 Features Explained

### **1. Trip Lifecycle State Machine**

```
┌──────────────┐
│  REQUESTED   │  Rider has requested a ride
└──────┬───────┘
       │ (MatchingService finds driver)
       ↓
┌──────────────┐
│   MATCHED    │  Driver assigned, heading to pickup
└──────┬───────┘
       │ (Driver arrives at pickup)
       ↓
┌──────────────┐
│ IN_PROGRESS  │  Driver picked up rider, heading to dropoff
└──────┬───────┘
       │ (Rider dropped off)
       ↓
┌──────────────┐
│  COMPLETED   │  Trip completed, fare calculated
└──────────────┘

Alternative:
┌──────────────┐
│  REQUESTED   │
└──────┬───────┘
       │
       ↓
┌──────────────┐
│  CANCELLED   │  Rider or driver cancelled
└──────────────┘
```

### **2. Driver Matching Algorithm**

The system uses **two-stage filtering** for optimal performance and accuracy:

**Stage 1: Coarse Filtering (Geohash)**
- Convert pickup & driver locations to geohash strings
- Geohash at precision 7 ≈ 75-meter radius cell
- Compare first 6 characters: same = within ~1.2km
- Filters 90% of drivers (eliminates far-away drivers quickly)

**Stage 2: Fine Filtering (Haversine Distance)**
- Calculate precise great-circle distance
- Only check drivers within 5km radius
- Return the closest driver
- High accuracy for final selection

**Why this approach?**
- Geohash is O(1) comparison → Fast filtering
- Haversine is precision-accurate but expensive → Apply only to nearby drivers
- Combined: Fast + Accurate

```java
// MatchingService.findNearestDriver()
Long driverId = null;
for (Driver driver : availableDrivers) {
    // Get location from Redis (real-time)
    DriverLocationDto location = locationService.getDriverLocation(driver.getId());
    
    // Stage 1: Geohash prefix matching (75m radius)
    if (!GeohashUtil.isNearby(location.getGeohash(), pickupGeohash)) {
        continue; // Skip driver (too far away)
    }
    
    // Stage 2: Precise distance (5km max)
    double distance = HaversineUtil.distance(
        location.getLatitude(), location.getLongitude(),
        pickupLat, pickupLon
    );
    
    if (distance <= 5.0 && distance < closestDistance) {
        driverId = driver.getId(); // New closest driver
    }
}
return driverId;
```

### **3. Real-Time Location Tracking**

**Driver → Backend (every 10 seconds):**
```json
POST /api/locations/update
{
  "driverId": 1,
  "latitude": 40.7128,
  "longitude": -74.0060
}
```

**LocationService workflow:**
1. Receive location update
2. Encode as geohash (for matching engine)
3. Serialize to JSON
4. Store in Redis with key: `driver:location:{driverId}`
5. Set TTL to 5 minutes (auto-cleanup if driver goes offline)

**Rider → Backend (every 4 seconds):**
```
GET /api/rides/{tripId}
```

Returns latest driver location from Redis, updates map in real-time.

### **4. Fare Calculation**

**Algorithm:**
```
Fare = max(
  BASE_FARE + (distance_km × DISTANCE_RATE) + (time_min × TIME_RATE),
  MINIMUM_FARE
)
```

**Rates:**
- Base Fare: $2.00
- Distance Rate: $1.50/km
- Time Rate: $0.25/min
- Minimum Fare: $5.00

**Example:**
- Distance: 6.42 km
- Time estimate: 12.84 min (at 30 km/h avg)
- Fare = max(2.00 + 6.42×1.50 + 12.84×0.25, 5.00)
- Fare = max(2.00 + 9.63 + 3.21, 5.00)
- Fare = **$14.84**

---

## 🗺️ How Driver Matching Works (Visual)

```
Rider requests ride at:
  Pickup: (40.7128, -74.0060) → Geohash: dqcjr

Available drivers in database (PostgreSQL):
  Driver 1: Last update 30 seconds ago ✓ (fresh)
  Driver 2: Last update 5 minutes ago ✗ (stale, offline)
  Driver 3: Last update 10 seconds ago ✓ (fresh)
  Driver 4: Last update 20 seconds ago ✓ (fresh)

Get fresh locations from Redis:
  Driver 1: (40.7100, -74.0080) → Geohash: dqcjq ✓ Same cell!
  Driver 3: (40.6900, -73.9800) → Geohash: dqc8v ✗ Different cell
  Driver 4: (40.7150, -74.0050) → Geohash: dqcjr ✓ Same cell!

Calculate precise distances (Haversine):
  Driver 1: 0.31 km ← CLOSEST!
  Driver 4: 0.23 km ← NEW CLOSEST!

Result: Match with Driver 4 (0.23 km away)
```

---

## 📊 Database Schema

### **PostgreSQL Tables**

#### **users**
```sql
CREATE TABLE users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  email VARCHAR(255) UNIQUE NOT NULL,
  name VARCHAR(255) NOT NULL,
  phone VARCHAR(20) UNIQUE NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP
);
```

#### **drivers**
```sql
CREATE TABLE drivers (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  email VARCHAR(255) UNIQUE NOT NULL,
  name VARCHAR(255) NOT NULL,
  phone VARCHAR(20) UNIQUE NOT NULL,
  license_number VARCHAR(100) NOT NULL,
  is_available BOOLEAN DEFAULT false,
  rating DOUBLE DEFAULT 5.0,
  total_trips BIGINT DEFAULT 0,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP
);
```

#### **trips**
```sql
CREATE TABLE trips (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  rider_id BIGINT NOT NULL REFERENCES users(id),
  driver_id BIGINT REFERENCES drivers(id),
  status VARCHAR(20) DEFAULT 'REQUESTED', -- REQUESTED, MATCHED, IN_PROGRESS, COMPLETED, CANCELLED
  pickup_latitude DOUBLE NOT NULL,
  pickup_longitude DOUBLE NOT NULL,
  dropoff_latitude DOUBLE NOT NULL,
  dropoff_longitude DOUBLE NOT NULL,
  distance_km DOUBLE,
  estimated_fare DECIMAL(10,2),
  final_fare DECIMAL(10,2),
  requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  matched_at TIMESTAMP,
  started_at TIMESTAMP,
  completed_at TIMESTAMP,
  updated_at TIMESTAMP
);
```

---

## 🔴 Redis Data Structure

### **Key Pattern: `driver:location:{driverId}`**

**Example Key:** `driver:location:1`

**Value (JSON):**
```json
{
  "driverId": 1,
  "latitude": 40.7128,
  "longitude": -74.0060,
  "timestamp": 1708992000000,
  "geohash": "dqcjqce"
}
```

**TTL:** 5 minutes (auto-deleted if driver doesn't update)

**Operations:**
- **Set location:** `SET driver:location:1 <json> EX 300`
- **Get location:** `GET driver:location:1`
- **Delete location:** `DEL driver:location:1`

**Why Redis instead of PostgreSQL?**
1. **Speed:** O(1) access vs disk I/O
2. **Real-time:** Locations update every 10 seconds, would overload PostgreSQL
3. **Temporary:** Locations expire automatically (TTL)
4. **Geohash indexing:** Fast prefix-based matching for nearby drivers

---

## 🐳 Docker Compose Details

```yaml
version: '3.8'

services:
  postgres:
    image: postgres:15-alpine
    environment:
      POSTGRES_USER: rideflow
      POSTGRES_PASSWORD: rideflow_pass
      POSTGRES_DB: rideflow_db
    ports:
      - "5432:5432"
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U rideflow"]
      interval: 10s
      timeout: 5s
      retries: 5

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"
    command: redis-server --appendonly yes
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 10s
      timeout: 5s
      retries: 5
```

**Manage containers:**
```bash
# Start all services
docker-compose up -d

# Stop all services
docker-compose down

# View logs
docker-compose logs -f [service-name]

# Access PostgreSQL CLI
docker exec -it rideflow-postgres psql -U rideflow -d rideflow_db

# Access Redis CLI
docker exec -it rideflow-redis redis-cli
```

---

## 🚢 Deployment

### **Production Checklist**

- [ ] Replace demo IDs with authentication system
- [ ] Add Spring Security for API endpoint protection
- [ ] Switch from `application.properties` to environment variables
- [ ] Enable database connection pooling (HikariCP configured)
- [ ] Set up HTTPS/SSL certificates
- [ ] Configure CORS properly (currently allows localhost:3000)
- [ ] Add API rate limiting
- [ ] Implement request/response logging
- [ ] Set up monitoring (APM, logs, metrics)
- [ ] Use proper secrets management (AWS Secrets Manager, HashiCorp Vault)
- [ ] Configure database backups
- [ ] Set up Redis replication for HA
- [ ] Implement payment processing integration
- [ ] Add WebSockets for real-time notifications (instead of polling)
- [ ] Cache geohash queries for frequently requested areas

### **Deploy to Cloud (AWS Example)**

```bash
# 1. Build Docker image
docker build -t rideflow-backend:latest ./backend

# 2. Push to ECR
aws ecr get-login-password --region us-east-1 | docker login --username AWS \
  --password-stdin 123456789.dkr.ecr.us-east-1.amazonaws.com
docker tag rideflow-backend:latest 123456789.dkr.ecr.us-east-1.amazonaws.com/rideflow:latest
docker push 123456789.dkr.ecr.us-east-1.amazonaws.com/rideflow:latest

# 3. Deploy to ECS/EKS with RDS PostgreSQL + ElastiCache Redis
```

---

## 📝 Code Comments Philosophy

This codebase emphasizes **readability for beginners**:

- Every class has a docblock explaining purpose
- Non-obvious algorithms (Geohash, Haversine) have detailed comments
- Service methods include example workflows
- Configuration classes explain why each bean is needed

Good for **portfolio** because:
✅ Shows understanding of architecture  
✅ Demonstrates clean code practices  
✅ Explains design decisions  
✅ Easy for interviewers to understand quickly  

---

## 🐛 Troubleshooting

### **Issue: Backend won't start - PostgreSQL connection failed**
```
Solution: 
1. Ensure docker-compose is running: docker-compose ps
2. Wait 10 seconds for PostgreSQL to be healthy
3. Check credentials in application.properties
```

### **Issue: Frontend won't connect to backend**
```
Solution:
1. Ensure backend is running on port 8080
2. Check CORS origin in RideFlowApplication.java
3. Open browser DevTools (F12) → Network tab to see error
```

### **Issue: Geohash matching not working**
```
Solution:
1. Verify driver location is in Redis: docker exec -it rideflow-redis redis-cli GET driver:location:1
2. Check GeohashUtil precision (currently 7)
3. Use nearby test coordinates (within 5km)
```

---

## 📚 Learning Resources

- **Spring Boot**: https://spring.io/projects/spring-boot
- **Spring Data JPA**: https://spring.io/projects/spring-data-jpa
- **Spring Data Redis**: https://spring.io/projects/spring-data-redis
- **Geohash**: https://en.wikipedia.org/wiki/Geohash
- **Haversine Formula**: https://en.wikipedia.org/wiki/Haversine_formula
- **React**: https://react.dev
- **Leaflet.js**: https://leafletjs.com
- **Vite**: https://vitejs.dev

---

## 👨‍💼 Portfolio Highlights

This project demonstrates:

1. **Backend Architecture**
   - Layered application design (Controller → Service → Repository)
   - Entity-Relationship modeling
   - Complex business logic (matching algorithm)
   - Database optimization (geohash indexing)

2. **Real-Time Systems**
   - Polling-based location tracking
   - Efficient data structures (Redis)
   - TTL-based automatic cleanup

3. **Algorithm Implementation**
   - Geohash encoding/matching
   - Haversine distance calculation
   - State machine pattern (trip lifecycle)

4. **Frontend Development**
   - React component patterns
   - State management with hooks
   - Real-time map updates
   - Responsive UI design

5. **DevOps & Infra**
   - Docker containerization
   - Multi-container orchestration
   - Database configuration
   - Environment setup automation

---

## 📄 License

MIT License - Feel free to use this project for learning and portfolio purposes.

---

**Built with ❤️ as a portfolio project combining Spring Boot, React, and real-time location tracking.**
