// header.js
// Reusable header component: renders a role-based header (admin, doctor,
// patient, loggedPatient) into the <div id="header"> placeholder of each page.

function renderHeader() {
    const headerDiv = document.getElementById("header");
    if (!headerDiv) {
        return;
    }

    // Don't show the role-based header on the homepage (role selection):
    // clear the session and show only the logo and site title.
    if (window.location.pathname.endsWith("/")) {
        localStorage.removeItem("userRole");
        localStorage.removeItem("token");
        headerDiv.innerHTML = `
          <header class="header">
            <div class="logo-section">
              <img src="../assets/images/logo/logo.png" alt="Hospital CRM Logo" class="logo-img">
              <span class="logo-title">Hospital CMS</span>
            </div>
          </header>`;
        return;
    }

    const role = localStorage.getItem("userRole");
    const token = localStorage.getItem("token");

    // Handle session expiry or invalid login
    if ((role === "loggedPatient" || role === "admin" || role === "doctor") && !token) {
        localStorage.removeItem("userRole");
        alert("Session expired or invalid login. Please log in again.");
        window.location.href = "/";
        return;
    }

    let headerContent = `<header class="header">
        <div class="logo-section">
          <img src="../assets/images/logo/logo.png" alt="Hospital CRM Logo" class="logo-img">
          <span class="logo-title">Hospital CMS</span>
        </div>
        <nav>`;

    if (role === "admin") {
        headerContent += `
          <button id="addDocBtn" class="adminBtn" onclick="openModal('addDoctor')">Add Doctor</button>
          <a href="#" onclick="logout()">Logout</a>`;
    } else if (role === "doctor") {
        headerContent += `
          <button class="adminBtn" onclick="selectRole('doctor')">Home</button>
          <a href="#" onclick="logout()">Logout</a>`;
    } else if (role === "patient") {
        headerContent += `
          <button id="patientLogin" class="adminBtn">Login</button>
          <button id="patientSignup" class="adminBtn">Sign Up</button>`;
    } else if (role === "loggedPatient") {
        headerContent += `
          <button id="home" class="adminBtn" onclick="window.location.href='/pages/loggedPatientDashboard.html'">Home</button>
          <button id="patientAppointments" class="adminBtn" onclick="window.location.href='/pages/patientAppointments.html'">Appointments</button>
          <a href="#" onclick="logoutPatient()">Logout</a>`;
    }

    headerContent += `
        </nav>
      </header>`;

    headerDiv.innerHTML = headerContent;
    attachHeaderButtonListeners();
}

// The patient Login / Sign Up buttons are created dynamically, so their
// listeners must be attached after the header HTML is injected. (The other
// buttons use inline onclick handlers: openModal, selectRole, logout...)
// modals.js is an ES module, so it is loaded dynamically here; its
// openModal(type) shows the login/signup modal.
function attachHeaderButtonListeners() {
    const patientLoginBtn = document.getElementById("patientLogin");
    if (patientLoginBtn) {
        patientLoginBtn.addEventListener("click", async () => {
            const { openModal } = await import("/js/components/modals.js");
            openModal("patientLogin");
        });
    }

    const patientSignupBtn = document.getElementById("patientSignup");
    if (patientSignupBtn) {
        patientSignupBtn.addEventListener("click", async () => {
            const { openModal } = await import("/js/components/modals.js");
            openModal("patientSignup");
        });
    }
}

// Clearing the session and going back to the start (role selection).
function logout() {
    localStorage.removeItem("token");
    localStorage.removeItem("userRole");
    window.location.href = "/";
}

// Patient logout: drop the token but keep the plain "patient" role so the
// patient dashboard shows Login / Sign Up again.
function logoutPatient() {
    localStorage.removeItem("token");
    localStorage.setItem("userRole", "patient");
    window.location.href = "/pages/patientDashboard.html";
}

// The admin "Add Doctor" button calls openModal() from an inline onclick,
// so expose the module's openModal globally (window.openModal). The other
// inline handlers (selectRole, logout, logoutPatient) are already global
// functions from render.js / this file.
import("/js/components/modals.js")
    .then(({ openModal }) => {
        window.openModal = openModal;
    })
    .catch(() => {});

renderHeader();
