/* Shared API helper — used by every page. Loaded before the page-specific JS file. */

const API_BASE = "/api";

function getToken() {
  return localStorage.getItem("token");
}

function getRole() {
  return localStorage.getItem("role");
}

function isLoggedIn() {
  return !!getToken();
}

function setAuth(token, role) {
  localStorage.setItem("token", token);
  localStorage.setItem("role", role);
}

function clearAuth() {
  localStorage.removeItem("token");
  localStorage.removeItem("role");
}

function logout() {
  clearAuth();
  window.location.href = "login.html";
}

/**
 * If the visitor doesn't hold `role`, bounce them to login.
 * Call at the top of any dashboard page.
 */
function requireRole(role) {
  if (getRole() !== role || !getToken()) {
    window.location.href = "login.html";
  }
}

/**
 * Wrapper around fetch() that attaches the JWT, prefixes /api,
 * parses JSON, and turns a non-2xx response into a thrown Error
 * whose message is the backend's { message: "..." } body.
 */
async function apiFetch(path, options = {}) {
  const headers = Object.assign(
    { "Content-Type": "application/json" },
    options.headers || {}
  );

  const token = getToken();
  if (token) {
    headers["Authorization"] = "Bearer " + token;
  }

  const res = await fetch(API_BASE + path, Object.assign({}, options, { headers }));

  let data = null;
  const text = await res.text();
  if (text) {
    try {
      data = JSON.parse(text);
    } catch (e) {
      data = null;
    }
  }

  if (res.status === 401 || res.status === 403) {
    // Expired/invalid token, or insufficient role for a protected endpoint.
    if (path !== "/auth/login") {
      clearAuth();
    }
  }

  if (!res.ok) {
    const message = (data && data.message) ? data.message : ("Request failed (" + res.status + ")");
    throw new Error(message);
  }

  return data;
}

/** Renders the shared navbar auth area (#navAuthArea) on every page. */
function renderNavAuth() {
  const el = document.getElementById("navAuthArea");
  if (!el) return;

  if (!isLoggedIn()) {
    el.innerHTML = `
      <a class="nav-link-light" href="login.html">Log in</a>
      <a class="btn btn-primary btn-sm" href="register.html">Register</a>
    `;
    return;
  }

  const role = getRole();
  let dashboardLink = "";
  if (role === "STATION_OWNER") {
    dashboardLink = `<a class="nav-link-light" href="owner-dashboard.html">Dashboard</a>`;
  } else if (role === "ADMIN") {
    dashboardLink = `<a class="nav-link-light" href="admin-dashboard.html">Dashboard</a>`;
  }

  el.innerHTML = `
    ${dashboardLink}
    <span class="role-chip">${role}</span>
    <button class="btn btn-outline-light btn-sm" onclick="logout()">Log out</button>
  `;
}

document.addEventListener("DOMContentLoaded", renderNavAuth);

/** Small helper to show a dismissible error/success box. */
function showAlert(containerId, message, type) {
  const box = document.getElementById(containerId);
  if (!box) return;
  box.className = "alert alert-" + (type || "danger");
  box.textContent = message;
  box.classList.remove("d-none");
}

function hideAlert(containerId) {
  const box = document.getElementById(containerId);
  if (!box) return;
  box.classList.add("d-none");
}

/** "2026-09-25T14:30" -> "25 Sep, 02:30 PM" (falls back to the raw string). */
function formatDateTime(iso) {
  if (!iso) return "—";
  const d = new Date(iso);
  if (isNaN(d.getTime())) return iso;
  return d.toLocaleString(undefined, {
    day: "2-digit", month: "short",
    hour: "2-digit", minute: "2-digit"
  });
}

/** Local <input type="datetime-local"> value, `minutesFromNow` minutes ahead. */
function defaultDateTimeLocal(minutesFromNow) {
  const d = new Date(Date.now() + minutesFromNow * 60000);
  d.setSeconds(0, 0);
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
  return d.toISOString().slice(0, 16);
}

function escapeHtml(str) {
  const div = document.createElement("div");
  div.textContent = str == null ? "" : str;
  return div.innerHTML;
}
