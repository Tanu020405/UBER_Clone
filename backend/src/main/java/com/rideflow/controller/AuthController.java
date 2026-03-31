package com.rideflow.controller;

import com.rideflow.dto.AuthResponse;
import com.rideflow.dto.LoginRequest;
import com.rideflow.dto.SignupRequest;
import com.rideflow.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for authentication endpoints.
 * 
 * API Endpoints:
 * - POST /api/auth/signup - Register a new user (rider or driver)
 * - POST /api/auth/login - Login with email and password
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:3000")
public class AuthController {

    private final AuthService authService;

    /**
     * POST /api/auth/signup
     * Register a new user (rider or driver).
     * 
     * Request body: SignupRequest
     * {
     *   "name": "John Doe",
     *   "email": "john@example.com",
     *   "password": "secure_password",
     *   "phone": "+1234567890",
     *   "role": "RIDER",
     *   "licenseNumber": "DL123456"  // Optional, required for DRIVER role
     * }
     * 
     * Response: AuthResponse with JWT token
     */
    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody SignupRequest request) {
        try {
            AuthResponse response = authService.signup(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e) {
            log.error("Signup error: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Signup failed: " + e.getMessage());
        }
    }

    /**
     * POST /api/auth/login
     * Login with email and password.
     * 
     * Request body: LoginRequest
     * {
     *   "email": "john@example.com",
     *   "password": "secure_password",
     *   "role": "RIDER"  // or "DRIVER"
     * }
     * 
     * Response: AuthResponse with JWT token
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        try {
            AuthResponse response = authService.login(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Login error: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Login failed: " + e.getMessage());
        }
    }
}
