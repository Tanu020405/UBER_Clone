package com.rideflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Main Spring Boot Application for RideFlow.
 * 
 * Architecture Overview:
 * 
 * 1. Frontend (React + Leaflet.js)
 *    - Rider View: Request ride, view driver location on map, confirm completion
 *    - Driver View: Go online, update location every 10s, accept/complete rides
 * 
 * 2. Backend (Spring Boot)
 *    - REST Controllers: Expose endpoints for frontend
 *    - Services: Business logic (matching, fare, lifecycle, locations)
 *    - Repositories: JPA for PostgreSQL persistence
 *    - Redis Config: Location caching with geohash indexing
 * 
 * 3. Databases
 *    - PostgreSQL: Persistent data (users, drivers, trips, ratings)
 *    - Redis: Real-time driver locations with TTL auto-cleanup
 * 
 * 4. Key Algorithm: Driver Matching
 *    - Rider requests pickup/dropoff
 *    - System finds all available drivers from PostgreSQL
 *    - Gets their fresh locations from Redis
 *    - Uses geohash for coarse filtering (same cell = nearby)
 *    - Uses Haversine distance for fine filtering (within 5km radius)
 *    - Returns closest driver
 * 
 * DataFlow for a Ride Request:
 * 
 * 1. Rider --(POST /api/rides/request)--> Create trip REQUESTED
 * 2. System --(POST /api/rides/{id}/match)--> Find nearest driver
 * 3. Driver location in Redis <-- MatchingService queries for proximity
 * 4. System matches driver --> Trip status MATCHED
 * 5. Rider --(GET /api/rides/{id} polls every 4s)--> Gets driver info + location
 * 6. Driver location updates to Redis every 10s
 * 7. Driver --(POST /api/rides/{id}/start)--> Trip IN_PROGRESS
 * 8. Driver --(POST /api/rides/{id}/complete)--> Trip COMPLETED + calculate fare
 * 
 * To run:
 * 1. Start containers: docker-compose up
 * 2. Wait for PostgreSQL + Redis to be ready
 * 3. Run this app: mvn spring-boot:run
 * 4. Open frontend: http://localhost:3000
 */
@SpringBootApplication
public class RideFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(RideFlowApplication.class, args);
        System.out.println("\n=== RideFlow Backend Started ===");
        System.out.println("API Docs: http://localhost:8080/api/rides");
    }

    /**
     * Enable CORS for frontend requests.
     * Frontend runs on localhost:3000, backend on localhost:8080.
     */
    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins("http://localhost:3000", "http://localhost:5173")
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("*")
                        .allowCredentials(true)
                        .maxAge(3600);
            }
        };
    }

    /**
     * Provide ObjectMapper bean for JSON serialization/deserialization.
     * Used by LocationService for Redis <-> Java object conversions.
     * Registers JavaTimeModule to handle Java 8 date/time types (LocalDateTime, etc).
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
        // Disable default timestamp serialization (as array) and use ISO format instead
        mapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }
}
