package com.project.back_end.services;

import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Fully-qualified annotation: the simple name Service must refer to
// com.project.back_end.services.Service (same package), not to the
// Spring @Service stereotype annotation
@org.springframework.stereotype.Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final TokenService tokenService;
    private final Service service;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              PatientRepository patientRepository,
                              DoctorRepository doctorRepository,
                              TokenService tokenService,
                              Service service) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.tokenService = tokenService;
        this.service = service;
    }

    // Book a new appointment: 1 if saved successfully, 0 on error
    @Transactional
    public int bookAppointment(Appointment appointment) {
        try {
            appointmentRepository.save(appointment);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    // Update an existing appointment after validating that it exists,
    // that the patient matches and that the doctor is available then
    @Transactional
    public ResponseEntity<Map<String, String>> updateAppointment(Appointment appointment) {
        // Check that the appointment exists before updating
        Optional<Appointment> existingOptional = appointmentRepository.findById(appointment.getId());
        if (existingOptional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Appointment not found"));
        }
        Appointment existing = existingOptional.get();

        if (appointment.getDoctor() == null || appointment.getPatient() == null
                || appointment.getAppointmentTime() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid appointment data"));
        }

        // The patient of the appointment cannot be changed in an update
        if (!existing.getPatient().getId().equals(appointment.getPatient().getId())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Patient does not match this appointment"));
        }

        // Validate doctor availability for the requested time
        int validation = service.validateAppointment(appointment);
        if (validation == -1) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid doctor ID"));
        }
        if (validation == 0) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "Appointment slot already booked"));
        }

        existing.setDoctor(appointment.getDoctor());
        existing.setPatient(appointment.getPatient());
        existing.setAppointmentTime(appointment.getAppointmentTime());
        existing.setStatus(appointment.getStatus());
        appointmentRepository.save(existing);

        return ResponseEntity.ok(Map.of("message", "Appointment updated successfully"));
    }

    // Cancel an appointment: only the patient who booked it can cancel it
    @Transactional
    public ResponseEntity<Map<String, String>> cancelAppointment(long id, String token) {
        try {
            Optional<Appointment> appointmentOptional = appointmentRepository.findById(id);
            if (appointmentOptional.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("message", "Appointment not found"));
            }
            Appointment appointment = appointmentOptional.get();

            // Identify the patient making the request from the token
            String email;
            try {
                email = tokenService.extractEmail(token);
            } catch (Exception e) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Invalid token"));
            }
            Patient patient = patientRepository.findByEmail(email);
            if (patient == null || !patient.getId().equals(appointment.getPatient().getId())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("message", "You can only cancel your own appointments"));
            }

            appointmentRepository.delete(appointment);
            return ResponseEntity.ok(Map.of("message", "Appointment cancelled successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Failed to cancel appointment"));
        }
    }

    // Retrieve a doctor's appointments on a given date, optionally
    // filtered by patient name. The doctor is identified from the token.
    @Transactional(readOnly = true)
    public Map<String, Object> getAppointment(String pname, LocalDate date, String token) {
        try {
            String email = tokenService.extractEmail(token);
            Doctor doctor = doctorRepository.findByEmail(email);
            if (doctor == null) {
                return Map.of("appointments", List.of());
            }

            java.time.LocalDateTime start = date.atStartOfDay();
            java.time.LocalDateTime end = date.atTime(LocalTime.MAX);

            List<Appointment> appointments;
            if (pname != null && !pname.isBlank() && !"null".equals(pname)) {
                appointments = appointmentRepository
                        .findByDoctorIdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetween(
                                doctor.getId(), pname, start, end);
            } else {
                appointments = appointmentRepository
                        .findByDoctorIdAndAppointmentTimeBetween(doctor.getId(), start, end);
            }
            return Map.of("appointments", appointments);
        } catch (Exception e) {
            return Map.of("appointments", List.of());
        }
    }

    // Change an appointment's status (0 = scheduled, 1 = completed,
    // e.g. after a prescription is issued for it)
    @Transactional
    public void changeStatus(long appointmentId, int status) {
        appointmentRepository.updateStatus(status, appointmentId);
    }
}
