// index.js - Role-Based Login Handling
// Opens the admin/doctor login modals from the role-selection buttons on
// the homepage and handles the login requests against the backend.

import { openModal } from '../components/modals.js';
import { API_BASE_URL } from '../config/config.js';

const ADMIN_API = API_BASE_URL + '/admin';
const DOCTOR_API = API_BASE_URL + '/doctor/login';

// Setup Button Event Listeners: attach them once the page is fully loaded.
// The homepage role buttons are #admin / #doctor; #adminLogin / #doctorLogin
// are also accepted for compatibility.
window.onload = function () {
    const adminBtn = document.getElementById('adminLogin') || document.getElementById('admin');
    if (adminBtn) {
        adminBtn.addEventListener('click', () => {
            openModal('adminLogin');
        });
    }

    const doctorBtn = document.getElementById('doctorLogin') || document.getElementById('doctor');
    if (doctorBtn) {
        doctorBtn.addEventListener('click', () => {
            openModal('doctorLogin');
        });
    }
};

// Admin Login Handler (global: modals.js calls adminLoginHandler when the
// "Login" button inside the admin login modal is clicked)
window.adminLoginHandler = async function () {
    try {
        const username = document.getElementById('username').value;
        const password = document.getElementById('password').value;

        const admin = { username, password };

        const response = await fetch(ADMIN_API, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(admin)
        });

        if (response.ok) {
            const result = await response.json();
            localStorage.setItem('token', result.token);
            selectRole('admin');
        } else {
            alert('Invalid credentials!');
        }
    } catch (error) {
        console.error('Admin login failed:', error);
        alert('An error occurred while logging in. Please try again later.');
    }
};

// Doctor Login Handler (global: modals.js calls doctorLoginHandler when the
// "Login" button inside the doctor login modal is clicked)
window.doctorLoginHandler = async function () {
    try {
        const email = document.getElementById('email').value;
        const password = document.getElementById('password').value;

        const doctor = { email, password };

        const response = await fetch(DOCTOR_API, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(doctor)
        });

        if (response.ok) {
            const result = await response.json();
            localStorage.setItem('token', result.token);
            selectRole('doctor');
        } else {
            alert('Invalid credentials!');
        }
    } catch (error) {
        console.error('Doctor login failed:', error);
        alert('An error occurred while logging in. Please try again later.');
    }
};
