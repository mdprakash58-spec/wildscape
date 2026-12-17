function showAuthMsg(id, text, type) {
    const el = document.getElementById(id);
    if (!el) return;
    el.textContent = text;
    el.className = "auth-msg " + type;
    el.style.display = "block";
}

function isSafeNextTarget(next) {
    if (!next) return false;
    if (next.includes("//") || next.includes(":")) return false;
    const base = next.split("?")[0];
    return [
        "index.html", "admin.html", "districts.html", "account.html",
        "booking.html", "hotels.html", "trip-plans.html", "trip-ready.html", "payment.html"
    ].includes(base);
}

window.addEventListener("DOMContentLoaded", async () => {
    const params = new URLSearchParams(window.location.search);
    const flow = params.get("flow");
    const next = params.get("next");
    const registered = params.get("registered");
    const pendingTrip = typeof wsLoadPendingTrip === "function" ? wsLoadPendingTrip() : null;

    const toLoginLink = document.getElementById("toLoginLink");
    if (toLoginLink && window.location.search) {
        toLoginLink.href = "login.html" + window.location.search;
    }
    const toRegisterLink = document.getElementById("toRegisterLink");
    if (toRegisterLink && window.location.search) {
        const regParams = new URLSearchParams(window.location.search);
        regParams.delete("registered");
        const qs = regParams.toString();
        toRegisterLink.href = qs ? "register.html?" + qs : "register.html";
    }

    const tripBanner = document.getElementById("tripFlowBanner");
    if (tripBanner && (flow === "trip" || pendingTrip)) {
        const dest = pendingTrip?.selectedPark || pendingTrip?.district || "your destination";
        tripBanner.textContent = `Create your account to save your trip plan for ${dest} and continue.`;
        tripBanner.style.display = "block";
    }

    const loginBanner = document.getElementById("loginBanner");
    if (loginBanner) {
        if (registered === "1" && (flow === "trip" || pendingTrip)) {
            loginBanner.textContent = "Registration successful! Log in below to continue your trip plan.";
            loginBanner.style.display = "block";
        } else if (registered === "1") {
            loginBanner.textContent = "Registration successful! Please log in with your new account.";
            loginBanner.style.display = "block";
        } else if (flow === "trip" || pendingTrip) {
            const dest = pendingTrip?.selectedPark || pendingTrip?.district || "your destination";
            loginBanner.textContent = `Log in to continue your saved trip plan for ${dest}.`;
            loginBanner.style.display = "block";
        }
    }

    const registerForm = document.getElementById("registerForm");
    if (registerForm) {
        // Pre-fill name from pending trip plan if user already entered it
        if (pendingTrip?.name) {
            const nameInput = registerForm.querySelector('input[name="name"]');
            if (nameInput && !nameInput.value) nameInput.value = pendingTrip.name;
        }
        registerForm.addEventListener("submit", async event => {
            event.preventDefault();
            const form = new FormData(registerForm);
            const password = form.get("password");
            if (password !== form.get("confirmPassword")) {
                showAuthMsg("registerStatus", "Passwords do not match!", "error");
                return;
            }
            const button = registerForm.querySelector('button[type="submit"]');
            button.disabled = true;
            try {
                const result = await wildScapeRequest("/api/auth/register", {
                    method: "POST",
                    body: {
                        name: form.get("name"),
                        email: form.get("email"),
                        phone: form.get("phone"),
                        password
                    }
                });
                showAuthMsg("registerStatus", result.message || "Registration successful! Redirecting to login...", "success");
                const nextParams = new URLSearchParams(window.location.search);
                nextParams.set("registered", "1");
                window.location.href = "login.html?" + nextParams.toString();
            } catch (error) {
                showAuthMsg("registerStatus", error.message, "error");
            } finally {
                button.disabled = false;
            }
        });
    }

    const loginForm = document.getElementById("loginForm");
    if (loginForm) {
        loginForm.addEventListener("submit", async event => {
            event.preventDefault();
            const form = new FormData(loginForm);
            const button = loginForm.querySelector('button[type="submit"]');
            button.disabled = true;
            try {
                const credentials = new URLSearchParams({
                    email: form.get("email"),
                    password: form.get("password")
                });
                await wildScapeRequest("/api/auth/login", {
                    method: "POST",
                    body: credentials
                });

                const user = await wildScapeRequest("/api/auth/me");
                const savedTrip = typeof wsLoadPendingTrip === "function" ? wsLoadPendingTrip() : null;

                if (savedTrip && savedTrip.district && savedTrip.travelDate) {
                    const booking = await wildScapeRequest("/api/bookings", {
                        method: "POST",
                        body: {
                            name: savedTrip.name || user.name,
                            district: savedTrip.district,
                            travelDate: savedTrip.travelDate,
                            visitors: Number(savedTrip.visitors || 1),
                            hotelRequired: savedTrip.hotelRequired !== false,
                            selectedPark: savedTrip.selectedPark || null
                        }
                    });
                    wsSaveActiveTrip(booking);
                    wsClearPendingTrip();
                    window.location.href = "trip-ready.html";
                    return;
                }

                if (flow === "trip") {
                    window.location.href = "trip-ready.html";
                    return;
                }

                if (isSafeNextTarget(next)) {
                    window.location.href = next;
                } else {
                    window.location.href = user.role === "ADMIN" ? "admin.html" : "trip-plans.html";
                }
            } catch (error) {
                showAuthMsg("loginStatus", error.message, "error");
            } finally {
                button.disabled = false;
            }
        });
    }
});
