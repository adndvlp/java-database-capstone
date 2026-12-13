// doctorCard.js
// Reusable card component for a doctor (name, specialty, email,
// availability) with role-based action buttons: Delete (admin),
// Book Now (patient / logged-in patient).

import { deleteDoctor } from '../services/doctorServices.js';
import { getPatientData } from '../services/patientServices.js';
import { showBookingOverlay } from '../loggedPatient.js';

export function createDoctorCard(doctor) {
    const card = document.createElement("div");
    card.classList.add("doctor-card");

    const role = localStorage.getItem("userRole");

    // Doctor Info Section
    const infoDiv = document.createElement("div");
    infoDiv.classList.add("doctor-info");

    const name = document.createElement("h3");
    name.textContent = doctor.name ?? "";

    const specialization = document.createElement("p");
    specialization.textContent = doctor.specialty ?? doctor.specialization ?? "";

    const email = document.createElement("p");
    email.textContent = doctor.email ?? "";

    const availability = document.createElement("p");
    const times = doctor.availableTimes ?? doctor.availability ?? [];
    availability.textContent = Array.isArray(times) ? times.join(", ") : times;

    infoDiv.appendChild(name);
    infoDiv.appendChild(specialization);
    infoDiv.appendChild(email);
    infoDiv.appendChild(availability);

    // Button Container
    const actionsDiv = document.createElement("div");
    actionsDiv.classList.add("card-actions");

    if (role === "admin") {
        const removeBtn = document.createElement("button");
        removeBtn.textContent = "Delete";
        removeBtn.addEventListener("click", async () => {
            if (!confirm(`Delete ${doctor.name}?`)) {
                return;
            }
            const token = localStorage.getItem("token");
            if (!token) {
                alert("Session expired or invalid login. Please log in again.");
                return;
            }
            const { success, message } = await deleteDoctor(doctor.id, token);
            if (success) {
                alert(message || "Doctor deleted successfully.");
                card.remove();
            } else {
                alert(message || "Failed to delete the doctor.");
            }
        });
        actionsDiv.appendChild(removeBtn);
    } else if (role === "patient") {
        const bookNow = document.createElement("button");
        bookNow.textContent = "Book Now";
        bookNow.addEventListener("click", () => {
            alert("Patient needs to login first.");
        });
        actionsDiv.appendChild(bookNow);
    } else if (role === "loggedPatient") {
        const bookNow = document.createElement("button");
        bookNow.textContent = "Book Now";
        bookNow.addEventListener("click", async (e) => {
            const token = localStorage.getItem("token");
            if (!token) {
                alert("Session expired or invalid login. Please log in again.");
                return;
            }
            const patientData = await getPatientData(token);
            if (patientData) {
                showBookingOverlay(e, doctor, patientData);
            }
        });
        actionsDiv.appendChild(bookNow);
    }

    card.appendChild(infoDiv);
    card.appendChild(actionsDiv);

    return card;
}
