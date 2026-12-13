// doctorServices.js
// API calls related to doctors. NOTE: this module is normally implemented
// in the following lab; it is implemented here because components such as
// doctorCard.js (deleteDoctor) and the patient dashboards (getDoctors,
// filterDoctors) import from it — without these exports the ES modules
// fail to load. Endpoint shapes follow the conventions used by
// patientServices.js / appointmentRecordService.js and must be checked
// against the DoctorController endpoints when that lab is done.

import { API_BASE_URL } from "../config/config.js";

const DOCTOR_API = API_BASE_URL + '/doctor';

// Fetch the list of all doctors. Returns the 'doctors' array, or [] on error.
export async function getDoctors() {
    try {
        const response = await fetch(`${DOCTOR_API}`);
        const data = await response.json().catch(() => ({}));
        if (!response.ok) {
            console.error("Failed to fetch doctors:", response.statusText);
            return [];
        }
        return data.doctors || [];
    } catch (error) {
        console.error("Error fetching doctors:", error);
        return [];
    }
}

// Delete a doctor by ID. URL includes the doctor ID and admin token.
export async function deleteDoctor(doctorId, token) {
    try {
        const response = await fetch(`${DOCTOR_API}/${doctorId}/${token}`, {
            method: "DELETE"
        });
        const data = await response.json().catch(() => ({}));
        return {
            success: response.ok,
            message: data.message || (response.ok ? "Doctor deleted successfully." : "Failed to delete the doctor.")
        };
    } catch (error) {
        console.error("Error deleting doctor:", error);
        return {
            success: false,
            message: "Network error. Please try again later."
        };
    }
}

// Save (create) a new doctor. URL includes the admin token.
export async function saveDoctor(doctor, token) {
    try {
        const response = await fetch(`${DOCTOR_API}/${token}`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(doctor)
        });
        const data = await response.json().catch(() => ({}));
        return {
            success: response.ok,
            message: data.message || (response.ok ? "Doctor saved successfully." : "Failed to save the doctor.")
        };
    } catch (error) {
        console.error("Error saving doctor:", error);
        return {
            success: false,
            message: "Network error. Please try again later."
        };
    }
}

// Fetch doctors filtered by name, time (AM/PM) and specialty.
// Empty filters are passed as "null" by the callers.
export async function filterDoctors(name, time, specialty) {
    try {
        const response = await fetch(`${DOCTOR_API}/filter/${name}/${time}/${specialty}`, {
            method: "GET",
            headers: {
                "Content-Type": "application/json"
            }
        });
        if (response.ok) {
            return await response.json();
        }
        console.error("Failed to filter doctors:", response.statusText);
        return { doctors: [] };
    } catch (error) {
        console.error("Error:", error);
        alert("Something went wrong!");
        return { doctors: [] };
    }
}
