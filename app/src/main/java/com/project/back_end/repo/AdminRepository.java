package com.project.back_end.repo;

import com.project.back_end.models.Admin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AdminRepository extends JpaRepository<Admin, Long> {

    // Find an Admin by username (null if none found). The admin's
    // username is the subject of its JWT token.
    Admin findByUsername(String username);
}
