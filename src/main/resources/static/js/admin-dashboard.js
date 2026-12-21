let adminMap = null;
let adminMarkers = [];

const STATUS_COLORS = { APPROVED: "#16A34A", PENDING: "#F5A800", REJECTED: "#DC2626" };
const CONNECTOR_LABELS = {
  TYPE1: "Type 1", TYPE2: "Type 2", CCS2: "CCS2", CHADEMO: "CHAdeMO", GBT: "GB/T"
};

document.addEventListener("DOMContentLoaded", async function () {
  requireRole("ADMIN");
  initMap();
  await Promise.all([
    loadStats(),
    loadPending(),
    loadAllStationsOnMap(),
    loadUsers(),
    loadAllBookings()
  ]);
});

function initMap() {
  adminMap = L.map("map").setView([20.5937, 78.9629], 5);
  L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
    attribution: "&copy; OpenStreetMap contributors",
    maxZoom: 19
  }).addTo(adminMap);
}

async function loadAllStationsOnMap() {
  try {
    const stations = await apiFetch("/admin/stations");

    adminMarkers.forEach(function (m) { adminMap.removeLayer(m); });
    adminMarkers = [];

    stations.forEach(function (s) {
      if (s.latitude == null || s.longitude == null) return;
      const marker = L.circleMarker([s.latitude, s.longitude], {
        radius: 8,
        color: STATUS_COLORS[s.status] || "#64748B",
        fillColor: STATUS_COLORS[s.status] || "#64748B",
        fillOpacity: 0.85,
        weight: 2
      }).addTo(adminMap);
      const ownerLabel = s.owner ? escapeHtml(s.owner.name) : "—";
      marker.bindPopup(`<strong>${escapeHtml(s.name)}</strong><br>${escapeHtml(s.address)}<br>Owner: ${ownerLabel}<br>Status: ${s.status}`);
      adminMarkers.push(marker);
    });

    if (adminMarkers.length) {
      adminMap.fitBounds(L.featureGroup(adminMarkers).getBounds().pad(0.3));
    }
  } catch (err) {
    showAlert("alertBox", "Could not load the stations map: " + err.message);
  }
}

async function loadStats() {
  hideAlert("alertBox");

  try {
    const stats = await apiFetch("/admin/dashboard/stats");

    document.getElementById("statUsers").textContent = stats.totalUsers;
    document.getElementById("statStations").textContent = stats.totalStations;
    document.getElementById("statChargers").textContent = stats.totalChargers;
    document.getElementById("statBookings").textContent = stats.totalBookings;

    document.getElementById("statUsersDelta").textContent = "↑ " + stats.newUsersThisWeek + " new this week";
    document.getElementById("statStationsDelta").textContent = "↑ " + stats.newStationsThisWeek + " new this week";
    document.getElementById("statChargersDelta").textContent = "↑ " + stats.newChargersThisWeek + " new this week";
    document.getElementById("statBookingsDelta").textContent = "↑ " + stats.newBookingsThisWeek + " new this week";

    renderActivityFeed(stats.recentActivity || []);
  } catch (err) {
    showAlert("alertBox", "Could not load dashboard stats: " + err.message);
  }
}

function renderActivityFeed(items) {
  const feed = document.getElementById("activityFeed");

  if (!items.length) {
    feed.innerHTML = `<p class="text-muted mb-0">No activity yet.</p>`;
    return;
  }

  const ICONS = {
    USER: { chip: "icon-chip-blue", svg: '<circle cx="9" cy="8" r="3.2"/><path d="M2.5 20c0-3.5 3-6 6.5-6s6.5 2.5 6.5 6"/><circle cx="17.5" cy="8.5" r="2.5"/><path d="M15.5 14.2c2.7.3 5 2.4 5 5.8"/>' },
    STATION: { chip: "icon-chip-green", svg: '<path d="M12 21s-7-6.1-7-11a7 7 0 0 1 14 0c0 4.9-7 11-7 11z"/><circle cx="12" cy="10" r="2.4"/>' },
    BOOKING: { chip: "icon-chip-amber", svg: '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/>' }
  };

  feed.innerHTML = items.map(function (a) {
    const icon = ICONS[a.type] || ICONS.BOOKING;
    return `
      <div class="d-flex gap-3">
        <div class="icon-chip icon-chip-sm ${icon.chip}">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8">${icon.svg}</svg>
        </div>
        <div class="flex-grow-1">
          <p class="mb-0" style="font-weight:600; font-size: var(--fs-sm);">${escapeHtml(a.title)}</p>
          <p class="text-muted mb-0" style="font-size: var(--fs-xs);">${escapeHtml(a.subtitle || "")}</p>
        </div>
        <div class="text-muted mono" style="font-size: var(--fs-xs); white-space:nowrap;">${formatDateTime(a.timestamp)}</div>
      </div>
    `;
  }).join("");
}

async function loadPending() {
  const tbody = document.getElementById("pendingTable");

  try {
    const stations = await apiFetch("/admin/stations/pending");

    if (!stations.length) {
      tbody.innerHTML = `<tr><td colspan="5" class="text-muted">Nothing pending right now — the queue is clear.</td></tr>`;
      return;
    }

    tbody.innerHTML = stations.map(function (s) {
      const ownerLabel = s.owner ? (escapeHtml(s.owner.name) + " · " + escapeHtml(s.owner.email)) : "—";
      return `
        <tr>
          <td>${escapeHtml(s.name)}</td>
          <td>${escapeHtml(s.address)}</td>
          <td>${ownerLabel}</td>
          <td class="mono">${s.latitude}, ${s.longitude}</td>
          <td class="text-end">
            <div class="d-flex gap-2 justify-content-end">
              <button class="btn btn-sm btn-success" onclick="decide(${s.id}, 'approve')">Approve</button>
              <button class="btn btn-sm btn-danger-outline" onclick="decide(${s.id}, 'reject')">Reject</button>
            </div>
          </td>
        </tr>
      `;
    }).join("");
  } catch (err) {
    showAlert("alertBox", "Could not load pending stations: " + err.message);
  }
}

async function decide(stationId, action) {
  try {
    await apiFetch("/admin/stations/" + stationId + "/" + action, { method: "PUT" });
    await Promise.all([loadPending(), loadAllStationsOnMap(), loadStats()]);
  } catch (err) {
    showAlert("alertBox", err.message);
  }
}

async function loadUsers() {
  hideAlert("usersAlert");
  const tbody = document.getElementById("usersTable");

  try {
    const users = await apiFetch("/admin/users");

    if (!users.length) {
      tbody.innerHTML = `<tr><td colspan="5" class="text-muted">No users yet.</td></tr>`;
      return;
    }

    tbody.innerHTML = users.map(function (u) {
      const isSuspended = u.status === "SUSPENDED";
      return `
        <tr>
          <td>${escapeHtml(u.name)}</td>
          <td>${escapeHtml(u.email)}</td>
          <td class="mono">${u.role}</td>
          <td><span class="badge badge-status-${u.status}">${u.status}</span></td>
          <td>
            ${u.role === "ADMIN" ? "" : `
              <button class="btn btn-sm ${isSuspended ? 'btn-success' : 'btn-danger-outline'}"
                      onclick="toggleUserStatus(${u.id}, '${isSuspended ? 'ACTIVE' : 'SUSPENDED'}')">
                ${isSuspended ? "Reactivate" : "Suspend"}
              </button>
            `}
          </td>
        </tr>
      `;
    }).join("");
  } catch (err) {
    showAlert("usersAlert", "Could not load users: " + err.message);
  }
}

async function toggleUserStatus(userId, status) {
  try {
    await apiFetch("/admin/users/" + userId + "/status", {
      method: "PUT",
      body: JSON.stringify({ status })
    });
    await loadUsers();
  } catch (err) {
    showAlert("usersAlert", err.message);
  }
}

async function loadAllBookings() {
  hideAlert("bookingsAlert");
  const tbody = document.getElementById("bookingsTable");

  try {
    const bookings = await apiFetch("/admin/bookings");

    if (!bookings.length) {
      tbody.innerHTML = `<tr><td colspan="5" class="text-muted">No bookings yet.</td></tr>`;
      return;
    }

    tbody.innerHTML = bookings.map(function (b) {
      return `
        <tr>
          <td class="mono">#BK-${b.id}</td>
          <td>${escapeHtml(b.station ? b.station.name : "—")}</td>
          <td>${b.user ? escapeHtml(b.user.name) : "—"}</td>
          <td class="mono">${formatDateTime(b.startTime)}</td>
          <td><span class="badge badge-status-${b.status}">${b.status}</span></td>
        </tr>
      `;
    }).join("");
  } catch (err) {
    showAlert("bookingsAlert", "Could not load bookings: " + err.message);
  }
}
