// adminDashboard.js - Managing Doctors
// Admin dashboard: lists doctor cards, searches/filters them and adds
// new doctors through the "Add Doctor" modal.

import { openModal } from './components/modals.js';
import { getDoctors, filterDoctors, saveDoctor } from './services/doctorServices.js';
import { createDoctorCard } from './components/doctorCard.js';

// Event Binding: the header's "Add Doctor" button opens the add-doctor modal
const addDocBtn = document.getElementById('addDocBtn');
if (addDocBtn) {
    addDocBtn.addEventListener('click', () => {
        openModal('addDoctor');
    });
}

// Load Doctor Cards on Page Load
document.addEventListener('DOMContentLoaded', () => {
    loadDoctorCards();
});

async function loadDoctorCards() {
    const doctors = await getDoctors();
    renderDoctorCards(doctors);
}

// Utility: renders a list of doctors as cards in #content
function renderDoctorCards(doctors) {
    const contentDiv = document.getElementById("content");
    contentDiv.innerHTML = "";

    doctors.forEach(doctor => {
        const card = createDoctorCard(doctor);
        contentDiv.appendChild(card);
    });
}

// Search and Filter Logic
document.getElementById("searchBar").addEventListener("input", filterDoctorsOnChange);
document.getElementById("filterTime").addEventListener("change", filterDoctorsOnChange);
document.getElementById("filterSpecialty").addEventListener("change", filterDoctorsOnChange);

function filterDoctorsOnChange() {
    const searchBar = document.getElementById("searchBar").value.trim();
    const filterTime = document.getElementById("filterTime").value;
    const filterSpecialty = document.getElementById("filterSpecialty").value;

    // Normalize empty values to null (as expected by the backend)
    const name = searchBar.length > 0 ? searchBar : null;
    const time = filterTime.length > 0 ? filterTime : null;
    const specialty = filterSpecialty.length > 0 ? filterSpecialty : null;

    filterDoctors(name, time, specialty)
        .then(response => {
            const doctors = response?.doctors || [];
            if (doctors.length > 0) {
                renderDoctorCards(doctors);
            } else {
                document.getElementById("content").innerHTML = "<p>No doctors found with the given filters.</p>";
            }
        })
        .catch(error => {
            console.error("Failed to filter doctors:", error);
            alert("❌ An error occurred while filtering doctors.");
        });
}

// Handle Add Doctor Modal: collects the modal form data and saves the
// doctor through the service layer. Global because modals.js calls
// adminAddDoctor() from the modal's Save button.
window.adminAddDoctor = async function () {
    try {
        // Step 1: Collect the form values (ids defined in modals.js)
        const name = document.getElementById("doctorName").value;
        const specialty = document.getElementById("specialization").value;
        const email = document.getElementById("doctorEmail").value;
        const password = document.getElementById("doctorPassword").value;
        const phone = document.getElementById("doctorPhone").value;
        const availableTimes = [...document.querySelectorAll('input[name="availability"]:checked')]
            .map(checkbox => checkbox.value);

        // Step 2: Verify that a valid login token exists
        const token = localStorage.getItem("token");
        if (!token) {
            alert("Session expired or invalid login. Please log in again.");
            return;
        }

        // Step 3: Build the doctor object and send it through the service
        const doctor = { name, specialty, email, password, phone, availableTimes };
        const { success, message } = await saveDoctor(doctor, token);

        // Step 4: Report the result
        if (success) {
            alert(message || "Doctor added successfully.");
            document.getElementById("modal").style.display = "none";
            window.location.reload();
        } else {
            alert(message || "Failed to add the doctor.");
        }
    } catch (error) {
        console.error("Error adding doctor:", error);
        alert("❌ An error occurred while adding the doctor.");
    }
};
