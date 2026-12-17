function statusBadge(status) {
    const val = String(status || "");
    let cls = "ws-badge pending";
    if (val === "VERIFIED" || val === "CONFIRMED" || val === "COMPLETED") cls = "ws-badge verified";
    else if (val === "REJECTED") cls = "ws-badge rejected";
    return `<span class="${cls}">${escapeHtml(val.replaceAll("_", " "))}</span>`;
}

function formatDateTime(iso) {
    if (!iso) return "N/A";
    const d = new Date(iso);
    return Number.isNaN(d.getTime()) ? String(iso) : d.toLocaleString();
}

function buildExploreHotelsUrl(tripPlans) {
    if (!tripPlans || !tripPlans.length) {
        const active = typeof wsLoadActiveTrip === "function" ? wsLoadActiveTrip() : null;
        if (active && active.district) {
            const p = new URLSearchParams({
                district: active.district,
                park: active.selectedPark || "",
                checkin: active.travelDate || "",
                guests: String(active.visitors || 2),
                bookingId: active.id ? String(active.id) : ""
            });
            return "hotels.html?" + p.toString();
        }
        return "hotels.html";
    }
    const latest = tripPlans[0];
    const p = new URLSearchParams({
        district: latest.district || "",
        park: latest.selectedPark || "",
        checkin: latest.travelDate || "",
        guests: String(latest.visitors || 2),
        bookingId: String(latest.id || "")
    });
    return "hotels.html?" + p.toString();
}

window.addEventListener("DOMContentLoaded", async () => {
    const params = new URLSearchParams(window.location.search);
    if (params.get("saved") === "1") {
        document.getElementById("savedPlanBanner").style.display = "block";
    }

    let data;
    try {
        data = await wildScapeRequest("/api/trip-plans");
    } catch (error) {
        if (error.status === 401) {
            window.location.href = "login.html?next=trip-plans.html";
            return;
        }
        document.getElementById("userDetailsContent").textContent = error.message;
        return;
    }

    const { user, tripPlans, hotelBookings } = data;

    if (user.role === "ADMIN") {
        document.getElementById("adminLinkWrap").innerHTML =
            '<a href="admin.html" class="ws-nav-btn primary">Admin Dashboard</a>';
    }

    document.getElementById("userDetailsContent").innerHTML = `
        <div class="info-grid">
            <div><strong>Name:</strong> ${escapeHtml(user.name)}</div>
            <div><strong>Email:</strong> ${escapeHtml(user.email)}</div>
            <div><strong>Phone Number:</strong> ${escapeHtml(user.phone)}</div>
        </div>
    `;

    const tripContent = document.getElementById("tripDetailsContent");
    if (!tripPlans || tripPlans.length === 0) {
        tripContent.innerHTML = `
            <p>You have not saved any trip plans yet.</p>
            <a href="districts.html" class="btn-gold">EXPLORE DESTINATIONS</a>
        `;
    } else {
        wsSaveActiveTrip(tripPlans[0]);
        tripContent.innerHTML = tripPlans.map(plan => {
            const destination = plan.selectedPark
                ? `${plan.selectedPark}, ${plan.district}`
                : plan.district;
            return `
                <article class="item-card">
                    <div class="info-grid">
                        <div><strong>Selected Destination:</strong> ${escapeHtml(destination)}</div>
                        <div><strong>Trip Date:</strong> ${escapeHtml(plan.travelDate)}</div>
                        <div><strong>Number of Travellers:</strong> ${escapeHtml(plan.visitors)}</div>
                        <div><strong>Confirmation Code:</strong> ${escapeHtml(plan.code)}</div>
                        <div><strong>Hotel Required:</strong> ${plan.hotelRequired ? "Yes" : "No"}</div>
                        <div><strong>Trip Status:</strong> ${statusBadge(plan.status)}</div>
                        <div><strong>Saved On:</strong> ${escapeHtml(formatDateTime(plan.createdAt))}</div>
                    </div>
                </article>`;
        }).join("");
    }

    const hotelContent = document.getElementById("hotelStatusContent");
    const exploreUrl = buildExploreHotelsUrl(tripPlans);
    if (!hotelBookings || hotelBookings.length === 0) {
        hotelContent.innerHTML = `
            <p style="font-size:17px;">You have not booked a hotel yet.</p>
            <a href="${exploreUrl}" class="btn-gold">EXPLORE HOTELS</a>
        `;
    } else {
        hotelContent.innerHTML = hotelBookings.map(booking => {
            const needsPayment = booking.paymentStatus === "UNPAID" || booking.paymentStatus === "REJECTED";
            const actionLabel = needsPayment ? "COMPLETE UPI PAYMENT" : "VIEW PAYMENT STATUS";
            return `
                <article class="item-card">
                    <div class="info-grid">
                        <div><strong>Hotel Name:</strong> ${escapeHtml(booking.hotel)}</div>
                        <div><strong>Hotel Address:</strong> ${escapeHtml(booking.hotelAddress)}, ${escapeHtml(booking.district)}</div>
                        <div><strong>Booking Date:</strong> ${escapeHtml(formatDateTime(booking.createdAt))}</div>
                        <div><strong>Check-in Date:</strong> ${escapeHtml(booking.checkIn)}</div>
                        <div><strong>Check-out Date:</strong> ${escapeHtml(booking.checkOut)}</div>
                        <div><strong>Number of Rooms:</strong> ${escapeHtml(booking.rooms)}</div>
                        <div><strong>Total Amount:</strong> ₹${escapeHtml(booking.totalAmount)}</div>
                        <div><strong>Payment Verification Status:</strong> ${statusBadge(booking.paymentStatus)}</div>
                        <div><strong>Hotel Booking Status:</strong> ${statusBadge(booking.status)}</div>
                    </div>
                    <div>
                        <a href="payment.html?reservationId=${booking.id}" class="btn-gold">${actionLabel}</a>
                    </div>
                </article>`;
        }).join("") + `<div style="margin-top:16px;"><a href="${exploreUrl}" class="btn-outline">EXPLORE HOTELS</a></div>`;
    }

    document.getElementById("logoutBtn").addEventListener("click", async () => {
        try {
            await wildScapeRequest("/api/auth/logout", { method: "POST" });
        } finally {
            window.location.href = "index.html";
        }
    });

    const pwForm = document.getElementById("changePasswordForm");
    pwForm.addEventListener("submit", async event => {
        event.preventDefault();
        const msgBox = document.getElementById("passwordMsg");
        msgBox.textContent = "";
        const fd = new FormData(pwForm);
        const btn = pwForm.querySelector('button[type="submit"]');
        btn.disabled = true;
        try {
            const res = await wildScapeRequest("/api/account/password", {
                method: "PUT",
                body: {
                    currentPassword: fd.get("currentPassword"),
                    newPassword: fd.get("newPassword"),
                    confirmNewPassword: fd.get("confirmNewPassword")
                }
            });
            msgBox.style.color = "#9bf0ba";
            msgBox.textContent = res.message;
            pwForm.reset();
        } catch (err) {
            msgBox.style.color = "#ffb8b0";
            msgBox.textContent = err.message;
        } finally {
            btn.disabled = false;
        }
    });
});
