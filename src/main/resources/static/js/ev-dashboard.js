let map = null;
let mapInitialized = false;
let originMarker = null;
let destMarker = null;
let originCoords = null; // { lat, lng }
let currentResults = []; // last search results, each a StationSearchResult
let routingControl = null;
let selectedStation = null;

const CONNECTOR_LABELS = {
  TYPE1: "Type 1", TYPE2: "Type 2", CCS2: "CCS2", CHADEMO: "CHAdeMO", GBT: "GB/T"
};

document.addEventListener("DOMContentLoaded", async function () {
  wireSearchForm();
  wireUseMyLocation();
  wireBookingForm();
  document.getElementById("closeMapBtn").addEventListener("click", hideMapPanel);

  if (getRole() === "EV_USER" && isLoggedIn()) {
    document.getElementById("myBookingsPanel").classList.remove("d-none");
    loadMyBookings();
  }

  // Best-effort silent geolocation so the list isn't empty on arrival —
  // this never touches the map, only pre-fills the results below.
  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(
      function (pos) {
        originCoords = { lat: pos.coords.latitude, lng: pos.coords.longitude };
        runSearch();
      },
      function () {
        setSearchStatus("Enter a location above (or allow location access) to see nearby stations.");
      },
      { timeout: 6000 }
    );
  }
});

function setSearchStatus(msg, isError) {
  const el = document.getElementById("searchStatus");
  el.textContent = msg || "";
  el.style.color = isError ? "var(--danger)" : "";
}

function wireUseMyLocation() {
  document.getElementById("useMyLocationBtn").addEventListener("click", function () {
    if (!navigator.geolocation) {
      setSearchStatus("Your browser doesn't support geolocation.", true);
      return;
    }
    setSearchStatus("Locating you…");
    navigator.geolocation.getCurrentPosition(
      function (pos) {
        document.getElementById("locationInput").value = "";
        originCoords = { lat: pos.coords.latitude, lng: pos.coords.longitude };
        runSearch();
      },
      function () {
        setSearchStatus("Couldn't get your location — type it in instead.", true);
      }
    );
  });
}

function wireSearchForm() {
  document.getElementById("searchForm").addEventListener("submit", async function (e) {
    e.preventDefault();
    const text = document.getElementById("locationInput").value.trim();

    if (!text && !originCoords) {
      setSearchStatus("Enter a location, or use \"My location\".", true);
      return;
    }

    if (text) {
      setSearchStatus("Finding \"" + text + "\"…");
      try {
        const place = await geocodeLocation(text);
        originCoords = { lat: place.lat, lng: place.lng };
      } catch (err) {
        setSearchStatus(err.message, true);
        return;
      }
    }

    runSearch();
  });
}

/** Client-side geocoding via OpenStreetMap Nominatim — no API key required. */
async function geocodeLocation(text) {
  const url = "https://nominatim.openstreetmap.org/search?format=json&limit=1&q=" + encodeURIComponent(text);
  const res = await fetch(url, { headers: { "Accept": "application/json" } });
  if (!res.ok) throw new Error("Location lookup failed. Try again.");
  const results = await res.json();
  if (!results.length) throw new Error("Couldn't find \"" + text + "\". Try a nearby city or landmark.");
  return { lat: parseFloat(results[0].lat), lng: parseFloat(results[0].lon), label: results[0].display_name };
}

async function runSearch() {
  if (!originCoords) return;

  hideAlert("alertBox");
  hideMapPanel();
  setSearchStatus("Searching nearby stations…");

  const connectorType = document.getElementById("connectorSelect").value;
  let path = "/stations/search?lat=" + originCoords.lat + "&lng=" + originCoords.lng;
  if (connectorType) path += "&connectorType=" + connectorType;

  try {
    const results = await apiFetch(path);
    currentResults = results;
    renderStationList(results);
    setSearchStatus(results.length
      ? results.length + " station" + (results.length === 1 ? "" : "s") + " found, nearest first."
      : "No approved stations match that search yet.");
  } catch (err) {
    showAlert("alertBox", "Could not search stations: " + err.message);
    setSearchStatus("");
  }
}

function renderStationList(results) {
  const list = document.getElementById("stationList");

  if (!results.length) {
    list.innerHTML = `
      <div class="empty-state panel">
        <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.4">
          <rect x="3" y="3" width="18" height="18" rx="4"/>
          <circle cx="9" cy="9" r="1"/>
          <circle cx="15" cy="9" r="1"/>
        </svg>
        <p class="mb-0">No stations to show. Try a different location or connector type.</p>
      </div>
    `;
    return;
  }

  list.innerHTML = results.map(function (s) {
    const connectorChips = (s.chargers || []).reduce(function (acc, c) {
      if (acc.indexOf(c.connectorType) === -1) acc.push(c.connectorType);
      return acc;
    }, []).map(function (ct) {
      return `<span class="badge mono" style="margin-right:4px; background: var(--circuit-soft); color: var(--circuit);">${CONNECTOR_LABELS[ct] || ct}</span>`;
    }).join("");

    const availableCount = (s.chargers || []).filter(function (c) { return c.status === "AVAILABLE"; }).length;

    return `
      <div class="station-card static" style="cursor: default;">
        <div class="station-tile">
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path d="M13 2 4 14h6l-1 8 9-12h-6l1-8z"/></svg>
        </div>
        <div class="station-card-body">
          <div class="d-flex justify-content-between align-items-start">
            <h6 class="mb-1">${escapeHtml(s.name)}</h6>
            <span class="mono" style="font-size: var(--fs-xs); color: var(--circuit); white-space:nowrap;">${s.distanceKm} km away</span>
          </div>
          <p class="text-muted mb-2" style="font-size: var(--fs-sm);">${escapeHtml(s.address)}</p>
          <div class="mb-3">${connectorChips || '<span class="text-muted" style="font-size: var(--fs-xs);">No chargers listed yet</span>'}</div>
          <p class="text-muted mb-3" style="font-size: var(--fs-xs);">${availableCount} of ${(s.chargers || []).length} chargers available</p>
          <div class="d-flex gap-2">
            <button type="button" class="btn btn-dark btn-sm" onclick="showDirections(${s.id})">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="vertical-align:-2px;margin-right:4px;"><path d="M3 11l18-8-8 18-2-8-8-2z"/></svg>
              Directions
            </button>
            <button type="button" class="btn btn-primary btn-sm" onclick="openBookModal(${s.id})">
              <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" style="vertical-align:-2px;margin-right:4px;"><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/></svg>
              Book slot
            </button>
          </div>
        </div>
      </div>
    `;
  }).join("");
}

/* ---------- Directions (map only exists once this is pressed) ---------- */

function initMapOnce() {
  if (mapInitialized) return;
  mapInitialized = true;

  map = L.map("map").setView([20.5937, 78.9629], 5);
  L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
    attribution: "&copy; OpenStreetMap contributors",
    maxZoom: 19
  }).addTo(map);
}

function hideMapPanel() {
  document.getElementById("mapPanel").classList.add("d-none");
}

function showDirections(stationId) {
  const s = currentResults.find(function (r) { return r.id === stationId; });
  if (!s) return;

  if (!originCoords) {
    setSearchStatus("Set your location first, then ask for directions.", true);
    return;
  }

  selectedStation = s;

  initMapOnce();

  document.getElementById("mapPanel").classList.remove("d-none");
  document.getElementById("mapPanelTitle").textContent = "Directions to " + s.name;
  document.getElementById("routeSummary").textContent = "Calculating route…";

  // Give the now-visible container a size before Leaflet measures it.
  setTimeout(function () { map.invalidateSize(); }, 50);

  if (originMarker) map.removeLayer(originMarker);
  originMarker = L.circleMarker([originCoords.lat, originCoords.lng], {
    radius: 9, color: "#2451E0", fillColor: "#2451E0", fillOpacity: 0.9, weight: 2
  }).addTo(map).bindPopup("Your location");

  if (destMarker) map.removeLayer(destMarker);
  destMarker = L.marker([s.latitude, s.longitude]).addTo(map)
    .bindPopup("<strong>" + escapeHtml(s.name) + "</strong><br>" + escapeHtml(s.address));

  if (routingControl) {
    map.removeControl(routingControl);
    routingControl = null;
  }

  routingControl = L.Routing.control({
    waypoints: [
      L.latLng(originCoords.lat, originCoords.lng),
      L.latLng(s.latitude, s.longitude)
    ],
    routeWhileDragging: false,
    addWaypoints: false,
    draggableWaypoints: false,
    show: false,
    lineOptions: { styles: [{ color: "#2451E0", weight: 5, opacity: 0.85 }] },
    createMarker: function () { return null; } // origin/station already have their own markers
  }).addTo(map);

  routingControl.on("routesfound", function (e) {
    const r = e.routes[0];
    const km = (r.summary.totalDistance / 1000).toFixed(1);
    const mins = Math.round(r.summary.totalTime / 60);
    document.getElementById("routeSummary").textContent = km + " km, about " + mins + " min by road.";
  });
  routingControl.on("routingerror", function () {
    document.getElementById("routeSummary").textContent =
      "Couldn't calculate a road route right now — straight-line distance is " + s.distanceKm + " km.";
  });

  document.getElementById("mapPanel").scrollIntoView({ behavior: "smooth", block: "start" });
}

/* ---------- Booking modal ---------- */

function openBookModal(stationId) {
  const s = currentResults.find(function (r) { return r.id === stationId; });
  if (!s) return;
  selectedStation = s;

  document.getElementById("bookModalTitle").textContent = s.name;
  document.getElementById("bookModalAddress").textContent = s.address;
  document.getElementById("bookModalDistance").textContent = s.distanceKm + " km from your location";

  const tbody = document.getElementById("bookModalChargerBody");
  const emptyMsg = document.getElementById("bookModalChargerEmpty");
  const chargers = s.chargers || [];

  if (!chargers.length) {
    tbody.innerHTML = "";
    emptyMsg.classList.remove("d-none");
  } else {
    emptyMsg.classList.add("d-none");
    tbody.innerHTML = chargers.map(function (c) {
      return `
        <tr>
          <td class="mono">${CONNECTOR_LABELS[c.connectorType] || c.connectorType}</td>
          <td class="mono">${c.power} kW</td>
          <td><span class="badge badge-status-${c.status}">${c.status}</span></td>
        </tr>
      `;
    }).join("");
  }

  const chargerSelect = document.getElementById("bookChargerSelect");
  const availableChargers = chargers.filter(function (c) { return c.status === "AVAILABLE"; });
  chargerSelect.innerHTML = availableChargers.map(function (c) {
    return `<option value="${c.id}">${CONNECTOR_LABELS[c.connectorType] || c.connectorType} · ${c.power} kW</option>`;
  }).join("");

  const canBook = getRole() === "EV_USER" && isLoggedIn();
  hideAlert("bookAlert");
  document.getElementById("bookingForm").classList.toggle("d-none", !canBook || !availableChargers.length);
  document.getElementById("bookLoginPrompt").classList.toggle("d-none", canBook);
  if (canBook && !availableChargers.length) {
    document.getElementById("bookLoginPrompt").classList.remove("d-none");
    document.getElementById("bookLoginPrompt").innerHTML = "No chargers are available to book at this station right now.";
  }

  document.getElementById("bookStart").value = defaultDateTimeLocal(15);
  document.getElementById("bookEnd").value = defaultDateTimeLocal(75);

  const modal = new bootstrap.Modal(document.getElementById("bookModal"));
  modal.show();
}

function wireBookingForm() {
  document.getElementById("bookingForm").addEventListener("submit", async function (e) {
    e.preventDefault();
    hideAlert("bookAlert");

    const payload = {
      chargerId: parseInt(document.getElementById("bookChargerSelect").value, 10),
      startTime: document.getElementById("bookStart").value,
      endTime: document.getElementById("bookEnd").value,
      vehicleNumber: document.getElementById("bookVehicle").value.trim()
    };

    try {
      await apiFetch("/bookings", { method: "POST", body: JSON.stringify(payload) });
      bootstrap.Modal.getOrCreateInstance(document.getElementById("bookModal")).hide();
      if (getRole() === "EV_USER") {
        document.getElementById("myBookingsPanel").classList.remove("d-none");
        await loadMyBookings();
        document.getElementById("myBookingsPanel").scrollIntoView({ behavior: "smooth" });
      }
    } catch (err) {
      showAlert("bookAlert", err.message);
    }
  });
}

/* ---------- My bookings ---------- */

async function loadMyBookings() {
  hideAlert("bookingsAlert");
  const tbody = document.getElementById("myBookingsTable");
  tbody.innerHTML = `<tr><td colspan="6" class="text-muted">Loading…</td></tr>`;

  try {
    const bookings = await apiFetch("/bookings/my");

    if (!bookings.length) {
      tbody.innerHTML = `<tr><td colspan="6" class="text-muted">No bookings yet — find a station above to reserve a slot.</td></tr>`;
      return;
    }

    tbody.innerHTML = bookings.map(function (b) {
      const cancellable = b.status === "PENDING" || b.status === "CONFIRMED";
      return `
        <tr>
          <td>${escapeHtml(b.station ? b.station.name : "—")}</td>
          <td class="mono">${b.charger ? (CONNECTOR_LABELS[b.charger.connectorType] || b.charger.connectorType) : "—"}</td>
          <td class="mono">${formatDateTime(b.startTime)}</td>
          <td class="mono">${formatDateTime(b.endTime)}</td>
          <td><span class="badge badge-status-${b.status}">${b.status}</span></td>
          <td>${cancellable ? `<button class="btn btn-sm btn-danger-outline" onclick="cancelBooking(${b.id})">Cancel</button>` : ""}</td>
        </tr>
      `;
    }).join("");
  } catch (err) {
    showAlert("bookingsAlert", "Could not load your bookings: " + err.message);
    tbody.innerHTML = "";
  }
}

async function cancelBooking(id) {
  try {
    await apiFetch("/bookings/" + id + "/cancel", { method: "PUT" });
    await loadMyBookings();
  } catch (err) {
    showAlert("bookingsAlert", err.message);
  }
}
