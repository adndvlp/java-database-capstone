package com.project.back_end.repo;

import com.project.back_end.models.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

    // Find a Patient by email (the subject of its JWT token)
    Patient findByEmail(String email);

    // Find a Patient by email or phone number (used to validate that
    // no other patient is already registered with the same email/phone)
    Patient findByEmailOrPhone(String email, String phone);
}
