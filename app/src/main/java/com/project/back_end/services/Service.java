package com.project.back_end.services;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Admin;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// Central service: authentication, doctor/patient management
// coordination and appointment validation. Fully-qualified annotation
// because importing org.springframework.stereotype.Service would clash
// with this class's own name (Service).
@org.springframework.stereotype.Service
public class Service {

    private final TokenService tokenService;
    private final AdminRepository adminRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DoctorService doctorService;
    private final PatientService patientService;
    private final AppointmentRepository appointmentRepository;

    public Service(TokenService tokenService,
                   AdminRepository adminRepository,
                   DoctorRepository doctorRepository,
                   PatientRepository patientRepository,
                   DoctorService doctorService,
                   PatientService patientService,
                   AppointmentRepository appointmentRepository) {
        this.tokenService = tokenService;
        this.adminRepository = adminRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.doctorService = doctorService;
        this.patientService = patientService;
        this.appointmentRepository = appointmentRepository;
    }

    // Validate a JWT token for a role ("admin", "doctor", "patient").
    // Valid -> 200 with an empty body; invalid/expired -> 401.
    public ResponseEntity<Map<String, String>> validateToken(String token, String user) {
        try {
            if (tokenService.validateToken(token, user)) {
                return ResponseEntity.ok(Map.of());
            }
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid token"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid token"));
        }
    }

    // Validate admin credentials: returns a JWT token on success
    public ResponseEntity<Map<String, String>> validateAdmin(Admin receivedAdmin) {
        try {
            Admin admin = adminRepository.findByUsername(receivedAdmin.getUsername());
            if (admin == null || !admin.getPassword().equals(receivedAdmin.getPassword())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Invalid username or password"));
            }
            String token = tokenService.generateToken(admin.getUsername());
            return ResponseEntity.ok(Map.of("token", token));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Internal server error"));
        }
    }

    // Filter doctors by name, specialty and AM/PM availability.
    // Absent filters (null/"null") are ignored; none -> all doctors.
    public Map<String, Object> filterDoctor(String name, String specialty, String time) {
        boolean hasName = hasText(name);
        boolean hasSpecialty = hasText(specialty);
        boolean hasTime = hasText(time);

        if (hasName && hasSpecialty && hasTime) {
            return doctorService.filterDoctorsByNameSpecilityandTime(name, specialty, time);
        }
        if (hasName && hasSpecialty) {
            return doctorService.filterDoctorByNameAndSpecility(name, specialty);
        }
        if (hasName && hasTime) {
            return doctorService.filterDoctorByNameAndTime(name, time);
        }
        if (hasSpecialty && hasTime) {
            return doctorService.filterDoctorByTimeAndSpecility(specialty, time);
        }
        if (hasName) {
            return doctorService.findDoctorByName(name);
        }
        if (hasSpecialty) {
            return doctorService.filterDoctorBySpecility(specialty);
        }
        if (hasTime) {
            return doctorService.filterDoctorsByTime(time);
        }
        return Map.of("doctors", doctorService.getDoctors());
    }

    // Validate that an appointment time is a free slot of the doctor on
    // that date: 1 valid, 0 unavailable, -1 doctor does not exist.
    // When updating, the appointment's own current booking does not
    // count as occupied.
    public int validateAppointment(Appointment appointment) {
        try {
            Doctor doctor = doctorRepository.findById(appointment.getDoctor().getId()).orElse(null);
            if (doctor == null) {
                return -1;
            }

            LocalDate date = appointment.getAppointmentTime().toLocalDate();
            LocalTime requested = appointment.getAppointmentTime().toLocalTime();

            Set<LocalTime> availableStarts = doctorService.getDoctorAvailability(doctor.getId(), date).stream()
                    .map(slot -> LocalTime.parse(slot.split("-")[0].trim()))
                    .collect(Collectors.toSet());
            if (availableStarts.contains(requested)) {
                return 1;
            }

            // Keeping/updating to its own booked slot is valid
            if (appointment.getId() != null) {
                List<Appointment> booked = appointmentRepository
                        .findByDoctorIdAndAppointmentTimeBetween(
                                doctor.getId(), date.atStartOfDay(), date.atTime(LocalTime.MAX));
                boolean ownSlot = booked.stream().anyMatch(b ->
                        appointment.getId().equals(b.getId())
                                && b.getAppointmentTime().toLocalTime().equals(requested));
                if (ownSlot) {
                    return 1;
                }
            }
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    // true if no patient exists yet with that email or phone
    // (i.e. the patient is valid for registration), false otherwise
    public boolean validatePatient(Patient patient) {
        return patientRepository.findByEmailOrPhone(patient.getEmail(), patient.getPhone()) == null;
    }

    // Validate patient login credentials: returns a JWT token on success
    public ResponseEntity<Map<String, String>> validatePatientLogin(Login login) {
        try {
            Patient patient = login.getIdentifier() == null ? null
                    : patientRepository.findByEmail(login.getIdentifier());
            if (patient == null || !patient.getPassword().equals(login.getPassword())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Invalid email or password"));
            }
            String token = tokenService.generateToken(patient.getEmail());
            return ResponseEntity.ok(Map.of("token", token));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Internal server error"));
        }
    }

    // Filter the authenticated patient's appointments by condition
    // ("past"/"future"/"allAppointments") and/or doctor name
    public ResponseEntity<Map<String, Object>> filterPatient(String condition, String name, String token) {
        Patient patient;
        try {
            String email = tokenService.extractEmail(token);
            patient = patientRepository.findByEmail(email);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid token"));
        }
        if (patient == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Patient not found"));
        }

        boolean hasCondition = hasText(condition) && !"allAppointments".equals(condition);
        boolean hasName = hasText(name);
        long patientId = patient.getId();

        if (hasCondition && hasName) {
            return patientService.filterByDoctorAndCondition(condition, name, patientId);
        }
        if (hasCondition) {
            return patientService.filterByCondition(condition, patientId);
        }
        if (hasName) {
            return patientService.filterByDoctor(name, patientId);
        }
        return patientService.filterByCondition(condition, patientId);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank() && !"null".equals(value);
    }
}
