document.addEventListener("DOMContentLoaded", function () {
  if (new URLSearchParams(window.location.search).get("registered") === "1") {
    showAlert("alertBox", "Account created — please log in.", "success");
  }
});

document.getElementById("loginForm").addEventListener("submit", async function (e) {
  e.preventDefault();
  hideAlert("alertBox");

  const email = document.getElementById("email").value.trim();
  const password = document.getElementById("password").value;

  try {
    const data = await apiFetch("/auth/login", {
      method: "POST",
      body: JSON.stringify({ email, password })
    });

    setAuth(data.token, data.role);

    if (data.role === "ADMIN") {
      window.location.href = "admin-dashboard.html";
    } else if (data.role === "STATION_OWNER") {
      window.location.href = "owner-dashboard.html";
    } else {
      window.location.href = "index.html";
    }
  } catch (err) {
    showAlert("alertBox", err.message);
  }
});
