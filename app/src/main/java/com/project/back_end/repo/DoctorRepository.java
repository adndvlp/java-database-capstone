package com.project.back_end.repo;

import com.project.back_end.models.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    // Find a Doctor by email (the subject of its JWT token)
    Doctor findByEmail(String email);

    // Remaining finder methods to be implemented with the filtering labs:
    // - findByNameLike(String name) with a LIKE pattern via @Query
    // - findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(String name, String specialty)
    // - findBySpecialtyIgnoreCase(String specialty)
}
