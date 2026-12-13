package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.PatientRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    public PatientService(PatientRepository patientRepository,
                          AppointmentRepository appointmentRepository,
                          TokenService tokenService) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    // Save a new patient: 1 on success, 0 on failure
    @Transactional
    public int createPatient(Patient patient) {
        try {
            patientRepository.save(patient);
            return 1;
        } catch (Exception e) {
            System.err.println("Failed to create patient: " + e.getMessage());
            return 0;
        }
    }

    // Appointments of a patient, only if the ID matches the patient
    // identified from the JWT token (by email)
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientAppointment(Long id, String token) {
        Patient patient;
        try {
            String email = tokenService.extractEmail(token);
            patient = patientRepository.findByEmail(email);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid token"));
        }

        if (patient == null || !patient.getId().equals(id)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Unauthorized"));
        }

        try {
            List<AppointmentDTO> appointments = toDTOs(appointmentRepository.findByPatientId(id));
            return ResponseEntity.ok(Map.of("appointments", appointments));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Failed to fetch appointments"));
        }
    }

    // Filter a patient's appointments by condition: "past" (status 1) or
    // "future" (status 0). No condition returns all of them.
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByCondition(String condition, Long id) {
        try {
            List<Appointment> appointments;
            if (!hasText(condition) || "allAppointments".equals(condition)) {
                appointments = appointmentRepository.findByPatientId(id);
            } else if ("past".equalsIgnoreCase(condition)) {
                appointments = appointmentRepository.findByPatient_IdAndStatusOrderByAppointmentTimeAsc(id, 1);
            } else if ("future".equalsIgnoreCase(condition)) {
                appointments = appointmentRepository.findByPatient_IdAndStatusOrderByAppointmentTimeAsc(id, 0);
            } else {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Invalid condition"));
            }
            return ResponseEntity.ok(Map.of("appointments", toDTOs(appointments)));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Failed to filter appointments"));
        }
    }

    // Filter a patient's appointments by partial doctor name
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByDoctor(String name, Long patientId) {
        try {
            List<Appointment> appointments = hasText(name)
                    ? appointmentRepository.filterByDoctorNameAndPatientId(name, patientId)
                    : appointmentRepository.findByPatientId(patientId);
            return ResponseEntity.ok(Map.of("appointments", toDTOs(appointments)));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Failed to filter appointments"));
        }
    }

    // Filter a patient's appointments by doctor name and condition
    // ("past" = status 1, "future" = status 0)
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> filterByDoctorAndCondition(String condition, String name, long patientId) {
        try {
            boolean hasCondition = hasText(condition) && !"allAppointments".equals(condition);
            if (hasCondition && !"past".equalsIgnoreCase(condition) && !"future".equalsIgnoreCase(condition)) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "Invalid condition"));
            }

            List<Appointment> appointments;
            if (hasCondition) {
                int status = "past".equalsIgnoreCase(condition) ? 1 : 0;
                appointments = hasText(name)
                        ? appointmentRepository.filterByDoctorNameAndPatientIdAndStatus(name, patientId, status)
                        : appointmentRepository.findByPatient_IdAndStatusOrderByAppointmentTimeAsc(patientId, status);
            } else {
                appointments = hasText(name)
                        ? appointmentRepository.filterByDoctorNameAndPatientId(name, patientId)
                        : appointmentRepository.findByPatientId(patientId);
            }
            return ResponseEntity.ok(Map.of("appointments", toDTOs(appointments)));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Failed to filter appointments"));
        }
    }

    // Details of the patient identified by the JWT token
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getPatientDetails(String token) {
        try {
            String email = tokenService.extractEmail(token);
            Patient patient = patientRepository.findByEmail(email);
            if (patient == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "Patient not found"));
            }
            return ResponseEntity.ok(Map.of("patient", patient));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid token"));
        }
    }

    // Flatten an appointment into its DTO (ids/names instead of nested
    // entities, and no sensitive data such as passwords)
    private AppointmentDTO toDTO(Appointment appointment) {
        return new AppointmentDTO(
                appointment.getId(),
                appointment.getDoctor().getId(),
                appointment.getDoctor().getName(),
                appointment.getPatient().getId(),
                appointment.getPatient().getName(),
                appointment.getPatient().getEmail(),
                appointment.getPatient().getPhone(),
                appointment.getPatient().getAddress(),
                appointment.getAppointmentTime(),
                appointment.getStatus());
    }

    private List<AppointmentDTO> toDTOs(List<Appointment> appointments) {
        return appointments.stream().map(this::toDTO).collect(Collectors.toList());
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank() && !"null".equals(value);
    }
}
