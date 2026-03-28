package com.rideflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis Configuration for RideFlow.
 * 
 * Redis is used primarly for:
 * 1. Storing driver locations (real-time) with geohash keys
 * 2. Fast spatial queries without hitting PostgreSQL
 * 3. Session/cache data
 * 
 * Data Structure:
 *   - Key: "driver:location:{driverId}" 
 *   - Value: JSONified DriverLocationDto (lat, lon, timestamp, geohash)
 *   - TTL: 5 minutes (if driver doesn't update, they're considered offline)
 */
@Configuration
public class RedisConfig {

    /**
     * RedisConnectionFactory - manages connections to Redis server.
     * Uses Lettuce (high-performance async Redis client).
     */
    @Bean
    public RedisConnectionFactory redisConnectionFactory() {
        return new LettuceConnectionFactory();
    }

    /**
     * RedisTemplate - provides high-level abstraction for Redis operations.
     * Uses String serialization for keys and values for simplicity.
     * 
     * In production, you might use JSON serialization for complex objects,
     * but for this simple app, String + manual JSON parsing is sufficient.
     */
    @Bean
    public RedisTemplate<String, String> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, String> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // Use String serialization for both keys and values
        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        template.setKeySerializer(stringSerializer);
        template.setValueSerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);
        template.setHashValueSerializer(stringSerializer);

        template.afterPropertiesSet();
        return template;
    }
}
