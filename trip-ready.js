window.addEventListener("DOMContentLoaded", async () => {
    const summaryEl = document.getElementById("readyTripSummary");
    const excitedBtn = document.getElementById("excitedBtn");
    const notReadyBtn = document.getElementById("notReadyBtn");

    try {
        await wildScapeRequest("/api/auth/me");
    } catch (e) {
        if (e.status === 401) {
            window.location.href = "login.html?next=trip-ready.html";
            return;
        }
    }

    let activeTrip = wsLoadActiveTrip();
    try {
        const myBookings = await wildScapeRequest("/api/bookings/mine");
        if (myBookings && myBookings.length > 0) {
            if (!activeTrip || !activeTrip.id) {
                activeTrip = myBookings[0];
                wsSaveActiveTrip(activeTrip);
            } else {
                const match = myBookings.find(b => b.id === activeTrip.id);
                if (match) {
                    activeTrip = match;
                    wsSaveActiveTrip(activeTrip);
                }
            }
        }
    } catch (err) {
        console.error("Could not fetch bookings:", err);
    }

    if (!activeTrip) {
        summaryEl.innerHTML = `
            <h2>No Saved Trip Plan Found</h2>
            <p>Please select a destination and enter your trip details first.</p>`;
    } else {
        const destinationLabel = activeTrip.selectedPark
            ? `${activeTrip.selectedPark} (${activeTrip.district})`
            : activeTrip.district;
        summaryEl.innerHTML = `
            <h2>Your Saved Trip Plan</h2>
            <p><strong>Destination:</strong> ${escapeHtml(destinationLabel)}</p>
            <p><strong>District:</strong> ${escapeHtml(activeTrip.district)}</p>
            <p><strong>Travel Date:</strong> ${escapeHtml(activeTrip.travelDate)}</p>
            <p><strong>Travellers:</strong> ${escapeHtml(activeTrip.visitors)}</p>
            <p><strong>Confirmation Code:</strong> ${escapeHtml(activeTrip.code || "Saved")}</p>`;
    }

    excitedBtn.addEventListener("click", () => {
        if (!activeTrip) {
            window.location.href = "hotels.html";
            return;
        }
        const params = new URLSearchParams({
            district: activeTrip.district || "",
            park: activeTrip.selectedPark || "",
            checkin: activeTrip.travelDate || "",
            guests: String(activeTrip.visitors || 1),
            bookingId: activeTrip.id ? String(activeTrip.id) : ""
        });
        window.location.href = "hotels.html?" + params.toString();
    });

    notReadyBtn.addEventListener("click", () => {
        // Keep activeTrip & database booking intact and return to saved trip plans
        window.location.href = "trip-plans.html?saved=1";
    });
});
