// doctorServices.js
// Service module for all doctor-related API interactions: fetching,
// filtering, adding and deleting doctors. UI code (dashboards, cards)
// calls these functions instead of writing fetch() calls directly.

import { API_BASE_URL } from "../config/config.js";

const DOCTOR_API = API_BASE_URL + '/doctor';

// Fetch the list of all doctors.
// Returns the 'doctors' array, or [] if something goes wrong so the
// frontend does not break.
export async function getDoctors() {
    try {
        // Step 1: Send a GET request to the doctor endpoint
        const response = await fetch(`${DOCTOR_API}`);

        // Step 2: Extract and return the list of doctors from the JSON
        const data = await response.json().catch(() => ({}));
        if (!response.ok) {
            console.error("Failed to fetch doctors:", response.statusText);
            return [];
        }
        return data.doctors || [];
    } catch (error) {
        // Step 3: Log the error and return an empty list
        console.error("Error fetching doctors:", error);
        return [];
    }
}

// Delete a doctor by ID. The URL includes the doctor ID and the
// authentication (admin) token. Returns { success, message }.
export async function deleteDoctor(id, token) {
    try {
        // Step 1: Send a DELETE request to /doctor/{id}/{token}
        const response = await fetch(`${DOCTOR_API}/${id}/${token}`, {
            method: "DELETE"
        });

        // Step 2: Parse the JSON response into { success, message }
        const data = await response.json().catch(() => ({}));
        return {
            success: response.ok,
            message: data.message || (response.ok ? "Doctor deleted successfully." : "Failed to delete the doctor.")
        };
    } catch (error) {
        // Step 3: Handle the error without crashing the frontend
        console.error("Error deleting doctor:", error);
        return {
            success: false,
            message: "Network error. Please try again later."
        };
    }
}

// Save (add) a new doctor. The URL includes the admin token.
// Returns { success, message }.
export async function saveDoctor(doctor, token) {
    try {
        // Step 1: Send a POST request with the doctor data as JSON
        const response = await fetch(`${DOCTOR_API}/${token}`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(doctor)
        });

        // Step 2: Parse the JSON response into { success, message }
        const data = await response.json().catch(() => ({}));
        return {
            success: response.ok,
            message: data.message || (response.ok ? "Doctor saved successfully." : "Failed to save the doctor.")
        };
    } catch (error) {
        // Step 3: Log the error to help during debugging
        console.error("Error saving doctor:", error);
        return {
            success: false,
            message: "Network error. Please try again later."
        };
    }
}

// Fetch doctors filtered by name, time (AM/PM) and specialty, passed as
// route parameters (callers pass null when a filter is not applied).
// Returns the response data ({ doctors: [...] }), or { doctors: [] }.
export async function filterDoctors(name, time, specialty) {
    try {
        // Step 1: Send a GET request with the filters in the URL
        const response = await fetch(`${DOCTOR_API}/filter/${name}/${time}/${specialty}`, {
            method: "GET",
            headers: {
                "Content-Type": "application/json"
            }
        });

        // Step 2: Return the filtered doctors if the request succeeded
        if (response.ok) {
            return await response.json();
        }
        console.error("Failed to filter doctors:", response.statusText);
        return { doctors: [] };
    } catch (error) {
        // Step 3: Alert the user and return an empty result
        console.error("Error:", error);
        alert("Something went wrong!");
        return { doctors: [] };
    }
}
