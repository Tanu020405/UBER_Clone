package com.rideflow.service;

import com.rideflow.dto.AuthResponse;
import com.rideflow.dto.LoginRequest;
import com.rideflow.dto.SignupRequest;
import com.rideflow.entity.Driver;
import com.rideflow.entity.User;
import com.rideflow.entity.UserRole;
import com.rideflow.repository.DriverRepository;
import com.rideflow.repository.UserRepository;
import com.rideflow.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Service for authentication (signup/login).
 * Handles user registration and credential verification.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final DriverRepository driverRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    /**
     * Register a new user (rider or driver).
     * 
     * @param request SignupRequest with name, email, password, role, (licenseNumber for drivers)
     * @return AuthResponse with JWT token and user info
     */
    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String email = request.getEmail();
        String role = request.getRole();

        // Check if email already exists
        if (UserRole.RIDER.toString().equals(role)) {
            if (userRepository.existsByEmail(email)) {
                throw new RuntimeException("Email already registered as Rider");
            }
        } else if (UserRole.DRIVER.toString().equals(role)) {
            if (driverRepository.existsByEmail(email)) {
                throw new RuntimeException("Email already registered as Driver");
            }
        } else {
            throw new RuntimeException("Invalid role: " + role);
        }

        String hashedPassword = passwordEncoder.encode(request.getPassword());

        if (UserRole.RIDER.toString().equals(role)) {
            // Create new Rider (User)
            User user = User.builder()
                    .email(email)
                    .password(hashedPassword)
                    .name(request.getName())
                    .phone(request.getPhone())
                    .role(UserRole.RIDER)
                    .build();
            user = userRepository.save(user);
            
            String token = jwtUtil.generateToken(email, role);
            log.info("New rider registered: {} (ID: {})", email, user.getId());
            
            return AuthResponse.builder()
                    .token(token)
                    .role(role)
                    .userId(user.getId())
                    .email(email)
                    .build();
        } else {
            // Create new Driver
            Driver driver = Driver.builder()
                    .email(email)
                    .password(hashedPassword)
                    .name(request.getName())
                    .phone(request.getPhone())
                    .licenseNumber(request.getLicenseNumber())
                    .role(UserRole.DRIVER)
                    .isAvailable(false)
                    .rating(5.0)
                    .totalTrips(0L)
                    .build();
            driver = driverRepository.save(driver);
            
            String token = jwtUtil.generateToken(email, role);
            log.info("New driver registered: {} (ID: {})", email, driver.getId());
            
            return AuthResponse.builder()
                    .token(token)
                    .role(role)
                    .userId(driver.getId())
                    .email(email)
                    .build();
        }
    }

    /**
     * Login with email and password.
     * 
     * @param request LoginRequest with email, password, role
     * @return AuthResponse with JWT token and user info
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail();
        String password = request.getPassword();
        String role = request.getRole();

        if (UserRole.RIDER.toString().equals(role)) {
            Optional<User> userOpt = userRepository.findByEmail(email);
            if (userOpt.isEmpty()) {
                throw new RuntimeException("Rider not found with email: " + email);
            }

            User user = userOpt.get();
            if (!passwordEncoder.matches(password, user.getPassword())) {
                throw new RuntimeException("Invalid password");
            }

            String token = jwtUtil.generateToken(email, role);
            log.info("Rider logged in: {}", email);
            
            return AuthResponse.builder()
                    .token(token)
                    .role(role)
                    .userId(user.getId())
                    .email(email)
                    .build();
        } else if (UserRole.DRIVER.toString().equals(role)) {
            Optional<Driver> driverOpt = driverRepository.findByEmail(email);
            if (driverOpt.isEmpty()) {
                throw new RuntimeException("Driver not found with email: " + email);
            }

            Driver driver = driverOpt.get();
            if (!passwordEncoder.matches(password, driver.getPassword())) {
                throw new RuntimeException("Invalid password");
            }

            String token = jwtUtil.generateToken(email, role);
            log.info("Driver logged in: {}", email);
            
            return AuthResponse.builder()
                    .token(token)
                    .role(role)
                    .userId(driver.getId())
                    .email(email)
                    .build();
        } else {
            throw new RuntimeException("Invalid role: " + role);
        }
    }
}
