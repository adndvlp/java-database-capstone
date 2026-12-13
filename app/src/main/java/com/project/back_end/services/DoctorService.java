package com.project.back_end.services;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Doctor;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    public DoctorService(DoctorRepository doctorRepository,
                         AppointmentRepository appointmentRepository,
                         TokenService tokenService) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    // Available slots for a doctor on a date: the doctor's slots minus
    // the start times already booked that day
    @Transactional(readOnly = true)
    public List<String> getDoctorAvailability(Long doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId).orElse(null);
        if (doctor == null || doctor.getAvailableTimes() == null) {
            return List.of();
        }

        List<com.project.back_end.models.Appointment> booked = appointmentRepository
                .findByDoctorIdAndAppointmentTimeBetween(
                        doctorId, date.atStartOfDay(), date.atTime(LocalTime.MAX));
        Set<LocalTime> bookedStartTimes = booked.stream()
                .map(b -> b.getAppointmentTime().toLocalTime())
                .collect(Collectors.toSet());

        List<String> available = new ArrayList<>();
        for (String slot : doctor.getAvailableTimes()) {
            try {
                LocalTime start = LocalTime.parse(slot.split("-")[0].trim());
                if (!bookedStartTimes.contains(start)) {
                    available.add(slot);
                }
            } catch (Exception ignored) {
                // Skip malformed slot strings
            }
        }
        return available;
    }

    // Save a new doctor: -1 if a doctor with the same email already
    // exists, 1 on success, 0 on internal error
    @Transactional
    public int saveDoctor(Doctor doctor) {
        try {
            if (doctorRepository.findByEmail(doctor.getEmail()) != null) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    // Update an existing doctor: -1 if not found, 1 on success, 0 on error
    @Transactional
    public int updateDoctor(Doctor doctor) {
        try {
            if (doctor.getId() == null || doctorRepository.findById(doctor.getId()).isEmpty()) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    @Transactional(readOnly = true)
    public List<Doctor> getDoctors() {
        return doctorRepository.findAll();
    }

    // Delete a doctor and all its appointments first:
    // -1 if not found, 1 on success, 0 on error
    @Transactional
    public int deleteDoctor(long id) {
        try {
            if (doctorRepository.findById(id).isEmpty()) {
                return -1;
            }
            appointmentRepository.deleteAllByDoctorId(id);
            doctorRepository.deleteById(id);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    // Validate a doctor's login credentials: on success returns the JWT
    // token, otherwise an error response
    public ResponseEntity<Map<String, String>> validateDoctor(Login login) {
        Doctor doctor = login.getIdentifier() == null ? null
                : doctorRepository.findByEmail(login.getIdentifier());
        if (doctor == null || !doctor.getPassword().equals(login.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid email or password"));
        }
        String token = tokenService.generateToken(doctor.getEmail());
        return ResponseEntity.ok(Map.of("token", token));
    }

    // Doctors matching a partial name
    @Transactional(readOnly = true)
    public Map<String, Object> findDoctorByName(String name) {
        List<Doctor> doctors = hasText(name)
                ? doctorRepository.findByNameLike(name)
                : doctorRepository.findAll();
        return Map.of("doctors", doctors);
    }

    // Doctors matching name + specialty, further filtered by AM/PM slots
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorsByNameSpecilityandTime(String name, String specialty, String amOrPm) {
        List<Doctor> doctors;
        if (hasText(name) && hasText(specialty)) {
            doctors = doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty);
        } else if (hasText(name)) {
            doctors = doctorRepository.findByNameLike(name);
        } else if (hasText(specialty)) {
            doctors = doctorRepository.findBySpecialtyIgnoreCase(specialty);
        } else {
            doctors = doctorRepository.findAll();
        }
        return Map.of("doctors", filterDoctorByTime(doctors, amOrPm));
    }

    // Doctors matching a partial name, further filtered by AM/PM slots
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByNameAndTime(String name, String amOrPm) {
        List<Doctor> doctors = hasText(name)
                ? doctorRepository.findByNameLike(name)
                : doctorRepository.findAll();
        return Map.of("doctors", filterDoctorByTime(doctors, amOrPm));
    }

    // Doctors matching partial name and exact specialty (case-insensitive)
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByNameAndSpecility(String name, String specilty) {
        List<Doctor> doctors;
        if (hasText(name) && hasText(specilty)) {
            doctors = doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specilty);
        } else if (hasText(name)) {
            doctors = doctorRepository.findByNameLike(name);
        } else if (hasText(specilty)) {
            doctors = doctorRepository.findBySpecialtyIgnoreCase(specilty);
        } else {
            doctors = doctorRepository.findAll();
        }
        return Map.of("doctors", doctors);
    }

    // Doctors with a specialty (case-insensitive), filtered by AM/PM slots
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorByTimeAndSpecility(String specilty, String amOrPm) {
        List<Doctor> doctors = hasText(specilty)
                ? doctorRepository.findBySpecialtyIgnoreCase(specilty)
                : doctorRepository.findAll();
        return Map.of("doctors", filterDoctorByTime(doctors, amOrPm));
    }

    // Doctors with a specialty (case-insensitive)
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorBySpecility(String specilty) {
        List<Doctor> doctors = hasText(specilty)
                ? doctorRepository.findBySpecialtyIgnoreCase(specilty)
                : doctorRepository.findAll();
        return Map.of("doctors", doctors);
    }

    // All doctors filtered by AM/PM availability
    @Transactional(readOnly = true)
    public Map<String, Object> filterDoctorsByTime(String amOrPm) {
        return Map.of("doctors", filterDoctorByTime(doctorRepository.findAll(), amOrPm));
    }

    // Keep only doctors with at least one slot starting in AM (< 12:00)
    // or PM (>= 12:00). No AM/PM filter returns the list unchanged.
    private List<Doctor> filterDoctorByTime(List<Doctor> doctors, String amOrPm) {
        if (!hasText(amOrPm)) {
            return doctors;
        }
        return doctors.stream()
                .filter(doctor -> doctor.getAvailableTimes() != null
                        && doctor.getAvailableTimes().stream().anyMatch(slot -> isInAmPm(slot, amOrPm)))
                .collect(Collectors.toList());
    }

    private boolean isInAmPm(String slot, String amOrPm) {
        try {
            LocalTime start = LocalTime.parse(slot.split("-")[0].trim());
            if (amOrPm.contains("-")) {
                // Explicit slot range (e.g. "09:00-10:00" from the curl example):
                // match doctors having a slot starting at that time
                try {
                    return start.equals(LocalTime.parse(amOrPm.split("-")[0].trim()));
                } catch (Exception e) {
                    return slot.equals(amOrPm.trim());
                }
            }
            int hour = start.getHour();
            return "AM".equalsIgnoreCase(amOrPm) ? hour < 12 : hour >= 12;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank() && !"null".equals(value);
    }
}
