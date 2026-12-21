const CONNECTOR_TYPES = ["TYPE1", "TYPE2", "CCS2", "CHADEMO", "GBT"];
const CHARGER_STATUSES = ["AVAILABLE", "OCCUPIED", "MAINTENANCE"];
const CONNECTOR_LABELS = {
  TYPE1: "Type 1", TYPE2: "Type 2", CCS2: "CCS2", CHADEMO: "CHAdeMO", GBT: "GB/T"
};

let pickerMap = null;
let pickerMarker = null;
let lastCreatedStationId = null;

document.addEventListener("DOMContentLoaded", async function () {
  requireRole("STATION_OWNER");
  wireNewStationToggle();
  wireAddressSearch();
  wireCreateStationForm();
  await loadStations();
  await loadOwnerBookings();
});

function wireNewStationToggle() {
  const toggle = document.getElementById("toggleNewStation");
  const panel = document.getElementById("newStationPanel");

  toggle.addEventListener("click", function () {
    const hidden = panel.classList.toggle("d-none");
    toggle.textContent = hidden ? "+ New station" : "Cancel";
    if (!hidden) {
      // Panel just opened — the map needs sizing after becoming visible.
      setTimeout(initPickerMap, 50);
    }
  });
}

function initPickerMap() {
  if (pickerMap) {
    pickerMap.invalidateSize();
    return;
  }

  pickerMap = L.map("pickerMap").setView([26.8467, 80.9462], 12); // Lucknow, as a sane default
  L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
    attribution: "&copy; OpenStreetMap contributors",
    maxZoom: 19
  }).addTo(pickerMap);

  pickerMap.on("click", function (e) {
    setPickerLocation(e.latlng.lat, e.latlng.lng);
  });
}

function setPickerLocation(lat, lng) {
  document.getElementById("stLat").value = lat.toFixed(6);
  document.getElementById("stLng").value = lng.toFixed(6);

  if (pickerMarker) {
    pickerMarker.setLatLng([lat, lng]);
  } else {
    pickerMarker = L.marker([lat, lng], { draggable: true }).addTo(pickerMap);
    pickerMarker.on("dragend", function () {
      const pos = pickerMarker.getLatLng();
      setPickerLocation(pos.lat, pos.lng);
    });
  }
}

function wireAddressSearch() {
  document.getElementById("addressSearchBtn").addEventListener("click", doAddressSearch);
  document.getElementById("addressSearch").addEventListener("keydown", function (e) {
    if (e.key === "Enter") { e.preventDefault(); doAddressSearch(); }
  });
}

async function doAddressSearch() {
  const text = document.getElementById("addressSearch").value.trim();
  if (!text) return;
  hideAlert("createAlert");

  try {
    const url = "https://nominatim.openstreetmap.org/search?format=json&limit=1&q=" + encodeURIComponent(text);
    const res = await fetch(url, { headers: { "Accept": "application/json" } });
    const results = await res.json();
    if (!results.length) {
      showAlert("createAlert", "Couldn't find that address — try clicking the map directly.");
      return;
    }
    const lat = parseFloat(results[0].lat), lng = parseFloat(results[0].lon);
    initPickerMap();
    pickerMap.setView([lat, lng], 15);
    setPickerLocation(lat, lng);
    if (!document.getElementById("stAddress").value) {
      document.getElementById("stAddress").value = results[0].display_name;
    }
  } catch (err) {
    showAlert("createAlert", "Address lookup failed: " + err.message);
  }
}

function wireCreateStationForm() {
  document.getElementById("createStationForm").addEventListener("submit", async function (e) {
    e.preventDefault();
    hideAlert("createAlert");

    const lat = document.getElementById("stLat").value;
    const lng = document.getElementById("stLng").value;

    if (!lat || !lng) {
      showAlert("createAlert", "Click the map (or search an address) to set the station's location first.");
      return;
    }

    const payload = {
      name: document.getElementById("stName").value.trim(),
      address: document.getElementById("stAddress").value.trim(),
      latitude: parseFloat(lat),
      longitude: parseFloat(lng)
    };

    try {
      const created = await apiFetch("/stations", {
        method: "POST",
        body: JSON.stringify(payload)
      });
      lastCreatedStationId = created.id;

      document.getElementById("createStationForm").reset();
      if (pickerMarker) { pickerMap.removeLayer(pickerMarker); pickerMarker = null; }
      document.getElementById("newStationPanel").classList.add("d-none");
      document.getElementById("toggleNewStation").textContent = "+ New station";

      await loadStations();

      // Jump straight to "add a charger" for the station just created.
      const collapseEl = document.getElementById("chargers-" + created.id);
      if (collapseEl) {
        new bootstrap.Collapse(collapseEl, { toggle: true });
        await loadChargers(created.id);
        collapseEl.scrollIntoView({ behavior: "smooth", block: "center" });
      }
    } catch (err) {
      showAlert("createAlert", err.message);
    }
  });
}

async function loadStations() {
  hideAlert("listAlert");
  const container = document.getElementById("stationsContainer");

  try {
    const stations = await apiFetch("/stations/my");

    updateStatCards(stations);

    if (!stations.length) {
      container.innerHTML = `
        <div class="empty-state panel">
          <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.4">
            <rect x="3" y="3" width="18" height="18" rx="4"/>
            <circle cx="9" cy="9" r="1"/>
            <circle cx="15" cy="9" r="1"/>
          </svg>
          <p class="mb-0">You haven't registered any stations yet. Use "+ New station" to add one.</p>
        </div>
      `;
      return;
    }

    container.innerHTML = stations.map(renderStationCard).join("");

    stations.forEach(function (s) {
      wireAddChargerForm(s.id);
    });
  } catch (err) {
    showAlert("listAlert", "Could not load your stations: " + err.message);
  }
}

async function updateStatCards(stations) {
  document.getElementById("statStations").textContent = stations.length;
  document.getElementById("statPending").textContent =
    stations.filter(function (s) { return s.status === "PENDING"; }).length;

  try {
    const chargerCounts = await Promise.all(stations.map(function (s) {
      return apiFetch("/stations/" + s.id + "/chargers").catch(function () { return []; });
    }));
    document.getElementById("statChargers").textContent =
      chargerCounts.reduce(function (sum, list) { return sum + list.length; }, 0);
  } catch (e) {
    document.getElementById("statChargers").textContent = "–";
  }

  try {
    const bookings = await apiFetch("/bookings/owner");
    document.getElementById("statBookings").textContent = bookings.length;
  } catch (e) {
    document.getElementById("statBookings").textContent = "–";
  }
}

function renderStationCard(s) {
  return `
    <div class="panel mb-0">
      <div class="d-flex justify-content-between align-items-start">
        <div>
          <h6 class="mb-1">${escapeHtml(s.name)}</h6>
          <p class="text-muted mb-1" style="font-size: var(--fs-sm);">${escapeHtml(s.address)}</p>
          <p class="text-muted mono mb-0" style="font-size: var(--fs-xs);">${s.latitude}, ${s.longitude}</p>
        </div>
        <span class="badge badge-status-${s.status}">${s.status}</span>
      </div>

      <button class="btn btn-outline btn-sm mt-3 disclosure-trigger" type="button"
              data-bs-toggle="collapse" data-bs-target="#chargers-${s.id}"
              aria-expanded="false"
              onclick="loadChargers(${s.id})">
        Manage chargers
        <svg class="chev" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M6 9l6 6 6-6"/>
        </svg>
      </button>

      <div class="collapse mt-4" id="chargers-${s.id}">
        <div id="chargerAlert-${s.id}" class="alert alert-danger d-none"></div>

        <table class="mb-4">
          <thead>
            <tr><th>Connector</th><th>Power</th><th>Status</th><th></th></tr>
          </thead>
          <tbody id="chargerTable-${s.id}">
            <tr><td colspan="4" class="text-muted">Loading…</td></tr>
          </tbody>
        </table>

        <form class="row g-2 align-items-end add-charger-form" data-station-id="${s.id}">
          <div class="col-md-4 field mb-0">
            <label for="connType-${s.id}">Connector type</label>
            <select id="connType-${s.id}">
              ${CONNECTOR_TYPES.map(function (c) { return `<option value="${c}">${CONNECTOR_LABELS[c]}</option>`; }).join("")}
            </select>
          </div>
          <div class="col-md-3 field mb-0">
            <label for="power-${s.id}">Power (kW)</label>
            <input type="number" step="any" min="0" id="power-${s.id}" required>
          </div>
          <div class="col-md-3 field mb-0">
            <label for="chargerStatus-${s.id}">Status</label>
            <select id="chargerStatus-${s.id}">
              ${CHARGER_STATUSES.map(function (st) { return `<option value="${st}">${st}</option>`; }).join("")}
            </select>
          </div>
          <div class="col-md-2">
            <button type="submit" class="btn btn-primary btn-sm w-100">Add</button>
          </div>
        </form>
      </div>
    </div>
  `;
}

function wireAddChargerForm(stationId) {
  const form = document.querySelector('.add-charger-form[data-station-id="' + stationId + '"]');
  if (!form) return;

  form.addEventListener("submit", async function (e) {
    e.preventDefault();
    hideAlert("chargerAlert-" + stationId);

    const payload = {
      connectorType: document.getElementById("connType-" + stationId).value,
      power: parseFloat(document.getElementById("power-" + stationId).value),
      status: document.getElementById("chargerStatus-" + stationId).value
    };

    try {
      await apiFetch("/stations/" + stationId + "/chargers", {
        method: "POST",
        body: JSON.stringify(payload)
      });
      form.reset();
      await loadChargers(stationId);
    } catch (err) {
      showAlert("chargerAlert-" + stationId, err.message);
    }
  });
}

async function loadChargers(stationId) {
  const tbody = document.getElementById("chargerTable-" + stationId);
  tbody.innerHTML = `<tr><td colspan="4" class="text-muted">Loading…</td></tr>`;

  try {
    const chargers = await apiFetch("/stations/" + stationId + "/chargers");

    if (!chargers.length) {
      tbody.innerHTML = `<tr><td colspan="4" class="text-muted">No chargers added yet.</td></tr>`;
      return;
    }

    tbody.innerHTML = chargers.map(function (c) {
      return `
        <tr>
          <td class="mono">${CONNECTOR_LABELS[c.connectorType] || c.connectorType}</td>
          <td class="mono">${c.power} kW</td>
          <td><span class="badge badge-status-${c.status}">${c.status}</span></td>
          <td>
            <div class="d-flex gap-2">
              <select id="statusSelect-${c.id}" style="width: 150px;">
                ${CHARGER_STATUSES.map(function (st) {
                  return `<option value="${st}" ${st === c.status ? "selected" : ""}>${st}</option>`;
                }).join("")}
              </select>
              <button class="btn btn-outline btn-sm" type="button" onclick="updateChargerStatus(${c.id}, ${stationId})">Update</button>
            </div>
          </td>
        </tr>
      `;
    }).join("");
  } catch (err) {
    tbody.innerHTML = `<tr><td colspan="4" class="text-danger">${err.message}</td></tr>`;
  }
}

async function updateChargerStatus(chargerId, stationId) {
  const select = document.getElementById("statusSelect-" + chargerId);
  const status = select.value;

  try {
    await apiFetch("/chargers/" + chargerId + "/status", {
      method: "PUT",
      body: JSON.stringify({ status })
    });
    await loadChargers(stationId);
  } catch (err) {
    showAlert("chargerAlert-" + stationId, err.message);
  }
}

async function loadOwnerBookings() {
  hideAlert("bookingsAlert");
  const tbody = document.getElementById("ownerBookingsTable");
  tbody.innerHTML = `<tr><td colspan="7" class="text-muted">Loading…</td></tr>`;

  try {
    const bookings = await apiFetch("/bookings/owner");

    if (!bookings.length) {
      tbody.innerHTML = `<tr><td colspan="7" class="text-muted">No bookings yet.</td></tr>`;
      return;
    }

    tbody.innerHTML = bookings.map(function (b) {
      const actions = [];
      if (b.status === "PENDING") {
        actions.push(`<button class="btn btn-sm btn-success" onclick="setBookingStatus(${b.id}, 'CONFIRMED')">Confirm</button>`);
      }
      if (b.status === "PENDING" || b.status === "CONFIRMED") {
        actions.push(`<button class="btn btn-sm btn-danger-outline" onclick="setBookingStatus(${b.id}, 'CANCELLED')">Cancel</button>`);
      }
      if (b.status === "CONFIRMED") {
        actions.push(`<button class="btn btn-sm btn-outline" onclick="setBookingStatus(${b.id}, 'COMPLETED')">Complete</button>`);
      }

      return `
        <tr>
          <td>${escapeHtml(b.station ? b.station.name : "—")}</td>
          <td class="mono">${b.charger ? (CONNECTOR_LABELS[b.charger.connectorType] || b.charger.connectorType) : "—"}</td>
          <td>${b.user ? escapeHtml(b.user.name) : "—"}</td>
          <td class="mono">${formatDateTime(b.startTime)}</td>
          <td class="mono">${formatDateTime(b.endTime)}</td>
          <td><span class="badge badge-status-${b.status}">${b.status}</span></td>
          <td><div class="d-flex gap-2">${actions.join("")}</div></td>
        </tr>
      `;
    }).join("");
  } catch (err) {
    showAlert("bookingsAlert", "Could not load bookings: " + err.message);
    tbody.innerHTML = "";
  }
}

async function setBookingStatus(id, status) {
  try {
    await apiFetch("/bookings/" + id + "/status", {
      method: "PUT",
      body: JSON.stringify({ status })
    });
    await loadOwnerBookings();
  } catch (err) {
    showAlert("bookingsAlert", err.message);
  }
}
