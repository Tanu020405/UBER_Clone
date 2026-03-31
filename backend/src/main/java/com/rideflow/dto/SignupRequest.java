package com.rideflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for signup request
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SignupRequest {
    private String name;
    private String email;
    private String password;
    private String phone;
    private String role;  // "RIDER" or "DRIVER"
    private String licenseNumber;  // Only required for DRIVER
}
