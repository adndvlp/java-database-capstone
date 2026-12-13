package com.project.back_end.services;

import java.util.HashMap;
import java.util.Map;

// Fully-qualified annotation: importing org.springframework.stereotype.Service
// would clash with this class's own name (Service)
@org.springframework.stereotype.Service
public class Service {

    private final TokenService tokenService;

    public Service(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    // Validate a JWT token for a role ("admin", "doctor", "patient").
    // Returns an empty map if the token is valid, or a map with an
    // "error" entry if it is invalid/expired.
    public Map<String, Object> validateToken(String token, String user) {
        Map<String, Object> error = new HashMap<>();
        try {
            if (!tokenService.validateToken(token, user)) {
                error.put("error", "Invalid token");
            }
        } catch (Exception e) {
            error.put("error", e.getMessage());
        }
        return error;
    }

    /*
     * Remaining methods to be implemented in their corresponding labs:
     * - validateAdmin: find admin by username, check password, return JWT (200) or 401/500.
     * - filterDoctor: filter doctors by name, specialty and AM/PM availability.
     * - validateAppointment: 1 if the slot is free for that doctor/date, 0 if not, -1 if doctor missing.
     * - validatePatient: false if a patient with the same email/phone already exists.
     * - validatePatientLogin: find patient by email, check password, return JWT (200) or 401/500.
     * - filterPatient: filter a patient's appointments by condition and doctor name.
     */
}
