package com.project.back_end.DTO;

import com.fasterxml.jackson.annotation.JsonAlias;

// DTO for login requests (@RequestBody in controller methods).
// Holds the credentials submitted by the client; it is never stored
// in the database, so it has no persistence annotations.
public class Login {

    // Unique identifier of the user attempting to log in: the username
    // for admins, the email for doctors/patients. The frontend sends it
    // as "username" (admin) or "email" (doctor/patient), so both JSON
    // property names are accepted as aliases of "identifier".
    @JsonAlias({"username", "email"})
    private String identifier;

    private String password;

    // No explicit constructor: Jackson uses the default constructor and
    // the setters below to deserialize the login request body.

    public String getIdentifier() {
        return identifier;
    }

    public void setIdentifier(String identifier) {
        this.identifier = identifier;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
