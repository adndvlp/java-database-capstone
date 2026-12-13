// doctorDashboard.js - Managing Appointments
// Doctor dashboard: lists today's (or a chosen date's) appointments in
// the patient table and lets the doctor search by patient name.

import { getAllAppointments } from './services/appointmentRecordService.js';
import { createPatientRow } from './components/patientRows.js';

// Initialize Global Variables
const tableBody = document.getElementById('patientTableBody');
let selectedDate = new Date().toISOString().split('T')[0];
const token = localStorage.getItem('token');
let patientName = null;

// Search Bar Functionality: filter appointments by patient name
document.getElementById('searchBar').addEventListener('input', (e) => {
    const searchedName = e.target.value.trim();
    patientName = searchedName.length > 0 ? searchedName : "null";
    loadAppointments();
});

// Filter Controls
// "Today's Appointments" button: reset the date to today and reload
document.getElementById('todayButton').addEventListener('click', () => {
    selectedDate = new Date().toISOString().split('T')[0];
    document.getElementById('datePicker').value = selectedDate;
    loadAppointments();
});

// Date picker: load the appointments of the selected date
document.getElementById('datePicker').addEventListener('change', (e) => {
    selectedDate = e.target.value;
    loadAppointments();
});

// Load the appointments for the selected date (and optional patient name)
async function loadAppointments() {
    try {
        // Step 1: Fetch appointments through the service layer
        const data = await getAllAppointments(selectedDate, patientName, token);
        const appointments = Array.isArray(data) ? data : data?.appointments || [];

        // Step 2: Clear the existing rows
        tableBody.innerHTML = "";

        if (appointments.length === 0) {
            // Step 3a: No appointments found for this date
            tableBody.innerHTML = `<tr><td colspan="5" class="noPatientRecord">No Appointments found for today.</td></tr>`;
            return;
        }

        // Step 3b: Render one patient row per appointment
        appointments.forEach(appointment => {
            const patient = {
                id: appointment.patient?.id,
                name: appointment.patient?.name,
                phone: appointment.patient?.phone,
                email: appointment.patient?.email
            };
            const row = createPatientRow(patient, appointment.id, appointment.doctor?.id);
            tableBody.appendChild(row);
        });
    } catch (error) {
        // Step 4: Fallback error message row
        console.error("Failed to load appointments:", error);
        tableBody.innerHTML = `<tr><td colspan="5" class="noPatientRecord">Error loading appointments. Try again later.</td></tr>`;
    }
}

// Initial Render on Page Load
document.addEventListener('DOMContentLoaded', () => {
    renderContent();
    document.getElementById('datePicker').value = selectedDate;
    loadAppointments();
});
