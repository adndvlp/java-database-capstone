package com.project.back_end.repo;

import com.project.back_end.models.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    // Find a Doctor by email (the subject of its JWT token)
    Doctor findByEmail(String email);

    // Find doctors by partial name match (LIKE with CONCAT wildcards)
    @Query("SELECT d FROM Doctor d WHERE d.name LIKE CONCAT('%', :name, '%')")
    List<Doctor> findByNameLike(@Param("name") String name);

    // Filter doctors by partial name and exact specialty, both
    // case-insensitive (LOWER + CONCAT + LIKE)
    @Query("SELECT d FROM Doctor d " +
            "WHERE LOWER(d.name) LIKE LOWER(CONCAT('%', :name, '%')) " +
            "AND LOWER(d.specialty) = LOWER(:specialty)")
    List<Doctor> findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(@Param("name") String name,
                                                                       @Param("specialty") String specialty);

    // Find doctors by specialty, ignoring case (derived query)
    List<Doctor> findBySpecialtyIgnoreCase(String specialty);
}
