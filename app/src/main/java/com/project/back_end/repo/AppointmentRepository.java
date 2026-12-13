package com.project.back_end.repo;

import com.project.back_end.models.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    // Appointments for a doctor within a time range, eagerly fetching the
    // doctor and its available times. DISTINCT avoids duplicated rows
    // caused by the collection fetch join on availableTimes.
    @Query("SELECT DISTINCT a FROM Appointment a " +
            "LEFT JOIN FETCH a.doctor " +
            "LEFT JOIN FETCH a.doctor.availableTimes " +
            "WHERE a.doctor.id = :doctorId " +
            "AND a.appointmentTime BETWEEN :start AND :end")
    List<Appointment> findByDoctorIdAndAppointmentTimeBetween(@Param("doctorId") Long doctorId,
                                                              @Param("start") LocalDateTime start,
                                                              @Param("end") LocalDateTime end);

    // Appointments for a doctor whose patient name partially matches
    // (case-insensitive) within a time range, fetching patient and doctor.
    @Query("SELECT DISTINCT a FROM Appointment a " +
            "LEFT JOIN FETCH a.doctor " +
            "LEFT JOIN FETCH a.patient " +
            "WHERE a.doctor.id = :doctorId " +
            "AND LOWER(a.patient.name) LIKE LOWER(CONCAT('%', :patientName, '%')) " +
            "AND a.appointmentTime BETWEEN :start AND :end")
    List<Appointment> findByDoctorIdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetween(
            @Param("doctorId") Long doctorId,
            @Param("patientName") String patientName,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    // Delete all appointments associated with a doctor
    @Modifying
    @Transactional
    @Query("DELETE FROM Appointment a WHERE a.doctor.id = :doctorId")
    void deleteAllByDoctorId(@Param("doctorId") Long doctorId);

    // All appointments for a specific patient
    List<Appointment> findByPatientId(Long patientId);

    // Appointments for a patient with a given status, ordered by time
    List<Appointment> findByPatient_IdAndStatusOrderByAppointmentTimeAsc(Long patientId, int status);

    // Appointments by partial doctor name (case-insensitive) and patient ID
    @Query("SELECT DISTINCT a FROM Appointment a " +
            "LEFT JOIN FETCH a.doctor " +
            "LEFT JOIN FETCH a.patient " +
            "WHERE LOWER(a.doctor.name) LIKE LOWER(CONCAT('%', :doctorName, '%')) " +
            "AND a.patient.id = :patientId")
    List<Appointment> filterByDoctorNameAndPatientId(@Param("doctorName") String doctorName,
                                                     @Param("patientId") Long patientId);

    // Appointments by partial doctor name, patient ID and status
    @Query("SELECT DISTINCT a FROM Appointment a " +
            "LEFT JOIN FETCH a.doctor " +
            "LEFT JOIN FETCH a.patient " +
            "WHERE LOWER(a.doctor.name) LIKE LOWER(CONCAT('%', :doctorName, '%')) " +
            "AND a.patient.id = :patientId " +
            "AND a.status = :status")
    List<Appointment> filterByDoctorNameAndPatientIdAndStatus(@Param("doctorName") String doctorName,
                                                              @Param("patientId") Long patientId,
                                                              @Param("status") int status);

    // Update the status of a specific appointment (listed in this file's
    // original guidance; used when an appointment is completed)
    @Modifying
    @Transactional
    @Query("UPDATE Appointment a SET a.status = :status WHERE a.id = :id")
    void updateStatus(@Param("status") int status, @Param("id") long id);
}
