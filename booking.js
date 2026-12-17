window.addEventListener("DOMContentLoaded", async () => {
    const travelDateEl = document.getElementById("travelDate");
    travelDateEl.min = new Date().toISOString().split("T")[0];

    const parkInput = document.getElementById("selectedPark");
    const districtSelect = document.getElementById("districtSelect");
    const nameInput = document.getElementById("travellerName");
    const visitorsInput = document.getElementById("visitorsInput");
    const hotelReqSelect = document.getElementById("hotelRequiredSelect");
    const statusBox = document.getElementById("bookingStatus");

    const savedParkRaw = localStorage.getItem("selectedPark");
    let savedPark = null;
    if (savedParkRaw) {
        try {
            savedPark = JSON.parse(savedParkRaw);
            if (savedPark.name) parkInput.value = savedPark.name;
            if (savedPark.district) districtSelect.value = savedPark.district;
        } catch (e) {
            localStorage.removeItem("selectedPark");
        }
    }

    const pending = wsLoadPendingTrip();
    if (pending) {
        if (pending.selectedPark && !parkInput.value) parkInput.value = pending.selectedPark;
        if (pending.district) districtSelect.value = pending.district;
        if (pending.name) nameInput.value = pending.name;
        if (pending.travelDate) travelDateEl.value = pending.travelDate;
        if (pending.visitors) visitorsInput.value = pending.visitors;
        if (pending.hotelRequired !== undefined) {
            hotelReqSelect.value = pending.hotelRequired ? "Yes" : "No";
        }
    }

    let currentUser = null;
    try {
        currentUser = await wildScapeRequest("/api/auth/me");
        if (currentUser && !nameInput.value) {
            nameInput.value = currentUser.name || "";
        }
    } catch (e) {
        currentUser = null;
    }

    document.getElementById("bookingForm").addEventListener("submit", async event => {
        event.preventDefault();
        statusBox.style.display = "none";

        const form = event.currentTarget;
        const data = new FormData(form);
        const button = form.querySelector('button[type="submit"]');
        button.disabled = true;

        const tripPlan = {
            name: String(data.get("name") || "").trim(),
            district: String(data.get("district") || "").trim(),
            travelDate: String(data.get("travelDate") || ""),
            visitors: Number(data.get("visitors")),
            hotelRequired: data.get("hotelRequired") === "Yes",
            selectedPark: parkInput.value ? parkInput.value.trim() : null
        };

        wsSavePendingTrip(tripPlan);

        try {
            if (!currentUser) {
                try {
                    currentUser = await wildScapeRequest("/api/auth/me");
                } catch (authErr) {
                    currentUser = null;
                }
            }

            if (!currentUser) {
                window.location.href = "register.html?flow=trip";
                return;
            }

            const booking = await wildScapeRequest("/api/bookings", {
                method: "POST",
                body: tripPlan
            });
            wsSaveActiveTrip(booking);
            wsClearPendingTrip();
            window.location.href = "trip-ready.html";
        } catch (error) {
            if (error.status === 401) {
                window.location.href = "register.html?flow=trip";
                return;
            }
            statusBox.textContent = error.message;
            statusBox.style.display = "block";
        } finally {
            button.disabled = false;
        }
    });
});
