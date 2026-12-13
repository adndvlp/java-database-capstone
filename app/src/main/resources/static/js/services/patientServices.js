// patientServices.js
// Service module for all patient-related API interactions: sign-up,
// login, patient data and appointment fetching/filtering. UI code calls
// these functions instead of writing fetch() calls directly.

import { API_BASE_URL } from "../config/config.js";

const PATIENT_API = API_BASE_URL + '/patient';

// Create a patient in db. Returns a structured { success, message }.
export async function patientSignup(data) {
  try {
    // Step 1: Send a POST request with the patient details as JSON
    const response = await fetch(`${PATIENT_API}`,
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify(data)
      }
    );

    // Step 2: Extract the message and return { success, message }
    const result = await response.json();
    if (!response.ok) {
      throw new Error(result.message || "Signup failed");
    }
    return { success: response.ok, message: result.message };
  }
  catch (error) {
    // Step 3: Return an appropriate error message
    console.error("Error :: patientSignup :: ", error);
    return { success: false, message: error.message };
  }
}

// Login a patient. Returns the full fetch response so the caller can
// check the status and extract the token.
export async function patientLogin(data) {
  // Step 1: Log the input data (helpful in development)
  console.log("patientLogin :: ", data);

  // Step 2: POST the credentials and return the full response
  // (network errors propagate to the caller's try-catch)
  return await fetch(`${PATIENT_API}/login`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json"
    },
    body: JSON.stringify(data)
  });
}

// Get patient data (name, id, etc.) by token. Used when booking
// appointments. Returns the patient object, or null on failure.
export async function getPatientData(token) {
  try {
    // Step 1: GET the patient details using the token
    const response = await fetch(`${PATIENT_API}/${token}`);

    // Step 2: Return the patient object if the request succeeded
    const data = await response.json();
    if (response.ok) return data.patient;
    return null;
  } catch (error) {
    // Step 3: Handle errors gracefully and return null
    console.error("Error fetching patient details:", error);
    return null;
  }
}

// Fetch appointments for a patient (visible in the Doctor Dashboard) or
// for the patient themselves (visible in the Patient Dashboard); the
// same endpoint works for both, based on the `user` parameter.
// Returns the appointments array, or null if unsuccessful.
export async function getPatientAppointments(id, token, user) {
  try {
    // Step 1: GET /patient/{id}/{user}/{token}
    const response = await fetch(`${PATIENT_API}/${id}/${user}/${token}`);

    // Step 2: Return the appointments array if the request succeeded
    const data = await response.json();
    if (response.ok) {
      return data.appointments;
    }
    return null;
  }
  catch (error) {
    // Step 3: Log the error and return null
    console.error("Error fetching patient details:", error);
    return null;
  }
}

// Filter appointments by condition ("pending", "consulted", ...) and
// patient name. Returns the response data ({ appointments: [...] }), or
// { appointments: [] } if something fails.
export async function filterAppointments(condition, name, token) {
  try {
    // Step 1: GET /patient/filter/{condition}/{name}/{token}
    const response = await fetch(`${PATIENT_API}/filter/${condition}/${name}/${token}`, {
      method: "GET",
      headers: {
        "Content-Type": "application/json",
      },
    });

    // Step 2: Return the filtered appointments if successful
    if (response.ok) {
      const data = await response.json();
      return data;

    } else {
      console.error("Failed to fetch appointments:", response.statusText);
      return { appointments: [] };

    }
  } catch (error) {
    // Step 3: Log the error, alert the user, return an empty list
    console.error("Error:", error);
    alert("Something went wrong!");
    return { appointments: [] };
  }
}
