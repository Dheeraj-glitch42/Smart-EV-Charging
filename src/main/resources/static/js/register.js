document.getElementById("registerForm").addEventListener("submit", async function (e) {
  e.preventDefault();
  hideAlert("alertBox");

  const payload = {
    name: document.getElementById("name").value.trim(),
    email: document.getElementById("email").value.trim(),
    phone: document.getElementById("phone").value.trim(),
    password: document.getElementById("password").value,
    role: document.getElementById("role").value
  };

  try {
    await apiFetch("/users/register", {
      method: "POST",
      body: JSON.stringify(payload)
    });

    window.location.href = "login.html?registered=1";
  } catch (err) {
    showAlert("alertBox", err.message);
  }
});
