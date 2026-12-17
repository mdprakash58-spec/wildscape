(async function() {
    const details = document.getElementById("bookingDetails");
    const code = new URLSearchParams(window.location.search).get("code");
    if (!code) {
        details.textContent = "No booking confirmation was provided.";
        return;
    }
    try {
        const booking = await wildScapeRequest("/api/bookings/confirmation/" + encodeURIComponent(code));
        details.innerHTML = `
            <h3>Your Trip Details</h3>
            <p><strong>Confirmation:</strong> ${escapeHtml(booking.code)}</p>
            <p><strong>Name:</strong> ${escapeHtml(booking.name)}</p>
            <p><strong>Selected Park:</strong> ${escapeHtml(booking.selectedPark || "Not selected")}</p>
            <p><strong>District:</strong> ${escapeHtml(booking.district)}</p>
            <p><strong>Travel Date:</strong> ${escapeHtml(booking.travelDate)}</p>
            <p><strong>Visitors:</strong> ${escapeHtml(booking.visitors)}</p>
            <p><strong>Hotel Required:</strong> ${booking.hotelRequired ? "Yes" : "No"}</p>
            <p><strong>Status:</strong> ${escapeHtml(booking.status)}</p>`;
    } catch (error) {
        details.textContent = error.message;
    }
})();
