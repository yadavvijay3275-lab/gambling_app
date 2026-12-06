/**
 * auth.js
 * Handles backend authentication via fetch() for register and login.
 * Uses server-side HttpSession cookies.
 * Does NOT store passwords or tokens in localStorage.
 */
document.addEventListener("DOMContentLoaded", () => {
    const loginForm = document.getElementById("loginForm");
    const registerForm = document.getElementById("registerForm");
    const authMessage = document.getElementById("authMessage");

    function showMessage(text, isError = false) {
        if (!authMessage) return;
        authMessage.textContent = text;
        authMessage.style.display = "block";
        if (isError) {
            authMessage.style.backgroundColor = "rgba(224, 82, 82, 0.15)";
            authMessage.style.color = "var(--danger)";
            authMessage.style.border = "1px solid rgba(224, 82, 82, 0.35)";
        } else {
            authMessage.style.backgroundColor = "rgba(62, 207, 142, 0.15)";
            authMessage.style.color = "var(--success)";
            authMessage.style.border = "1px solid rgba(62, 207, 142, 0.35)";
        }
    }

    // Check if user came from registration
    const urlParams = new URLSearchParams(window.location.search);
    if (urlParams.get("registered") === "true") {
        showMessage("Account created successfully! Please sign in with your credentials.", false);
    }

    if (loginForm) {
        apiFetch("/api/auth/me")
            .then(response => {
                if (response.ok) window.location.replace("index.html");
            })
            .catch(() => {});
    }

    // Handle Registration
    if (registerForm) {
        registerForm.addEventListener("submit", async (e) => {
            e.preventDefault();

            const fullName = document.getElementById("fullName").value.trim();
            const email = document.getElementById("email").value.trim();
            const username = document.getElementById("username").value.trim();
            const password = document.getElementById("password").value;

            const btnRegister = document.getElementById("btnRegister");
            if (btnRegister) {
                btnRegister.disabled = true;
                btnRegister.textContent = "Creating Account...";
            }

            try {
                const response = await apiFetch("/api/auth/register", {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/json"
                    },
                    body: JSON.stringify({ fullName, email, username, password })
                });

                const data = await response.json().catch(() => ({}));

                if (response.ok) {
                    showMessage("Registration successful! Opening your account...", false);
                    setTimeout(() => {
                        window.location.href = "index.html";
                    }, 1200);
                } else {
                    const errorMsg = data.message || data.error || "Registration failed. Please check your information.";
                    showMessage(errorMsg, true);
                    if (btnRegister) {
                        btnRegister.disabled = false;
                        btnRegister.textContent = "Create Account";
                    }
                }
            } catch (err) {
                console.error("Registration error:", err);
                showMessage("Network error. Unable to reach server.", true);
                if (btnRegister) {
                    btnRegister.disabled = false;
                    btnRegister.textContent = "Create Account";
                }
            }
        });
    }

    // Handle Login
    if (loginForm) {
        loginForm.addEventListener("submit", async (e) => {
            e.preventDefault();

            const username = document.getElementById("username").value.trim();
            const password = document.getElementById("password").value;

            const btnLogin = document.getElementById("btnLogin");
            if (btnLogin) {
                btnLogin.disabled = true;
                btnLogin.textContent = "Signing In...";
            }

            try {
                const response = await apiFetch("/api/auth/login", {
                    method: "POST",
                    headers: {
                        "Content-Type": "application/json"
                    },
                    body: JSON.stringify({ username, password })
                });

                const data = await response.json().catch(() => ({}));

                if (response.ok) {
                    showMessage("Login successful! Entering the lounge...", false);
                    setTimeout(() => {
                        window.location.href = "index.html";
                    }, 600);
                } else {
                    const errorMsg = data.message || data.error || "Invalid username or password";
                    showMessage(errorMsg, true);
                    if (btnLogin) {
                        btnLogin.disabled = false;
                        btnLogin.textContent = "Sign In";
                    }
                }
            } catch (err) {
                console.error("Login error:", err);
                showMessage("Network error. Unable to reach server.", true);
                if (btnLogin) {
                    btnLogin.disabled = false;
                    btnLogin.textContent = "Sign In";
                }
            }
        });
    }
});
