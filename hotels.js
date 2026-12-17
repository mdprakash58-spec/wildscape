const FALLBACK_HOTEL_SVG = "data:image/svg+xml;utf8," + encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" width="600" height="360" viewBox="0 0 600 360">' +
    '<rect width="600" height="360" fill="#1D382A"/>' +
    '<text x="50%" y="48%" dominant-baseline="middle" text-anchor="middle" fill="#C5A66A" font-family="Georgia,serif" font-size="24">WildScape Eco Stay</text>' +
    '<text x="50%" y="60%" dominant-baseline="middle" text-anchor="middle" fill="#E8E5D9" font-family="Georgia,serif" font-size="14">Forest Accommodation</text>' +
    '</svg>'
);

function addDaysIso(isoDate, days) {
    if (!isoDate) return "";
    const parts = isoDate.split("-").map(Number);
    if (parts.length !== 3 || parts.some(Number.isNaN)) return "";
    const base = new Date(Date.UTC(parts[0], parts[1] - 1, parts[2]));
    base.setUTCDate(base.getUTCDate() + days);
    return base.toISOString().split("T")[0];
}

function todayLocalIso() {
    const now = new Date();
    const y = now.getFullYear();
    const m = String(now.getMonth() + 1).padStart(2, "0");
    const d = String(now.getDate()).padStart(2, "0");
    return `${y}-${m}-${d}`;
}

let hotelSearchContext = {
    district: "",
    park: "",
    bookingId: null,
    checkIn: "",
    checkOut: "",
    rooms: 1
};

async function runHotelSearch() {
    const districtEl = document.getElementById("hotelDistrict");
    const checkinEl = document.getElementById("checkin");
    const checkoutEl = document.getElementById("checkout");
    const roomsEl = document.getElementById("roomsInput");
    const guestsEl = document.getElementById("guestsInput");
    const sortEl = document.getElementById("sortSelect");
    const resultBox = document.getElementById("hotelResults");

    const district = districtEl.value;
    const checkIn = checkinEl.value;
    const checkOut = checkoutEl.value;
    const rooms = Number(roomsEl.value || 1);
    const guests = Number(guestsEl.value || 1);

    if (!district || !checkIn || !checkOut) {
        return;
    }
    if (checkOut <= checkIn) {
        resultBox.innerHTML = '<p class="note">Check-out date must be after check-in date.</p>';
        return;
    }

    hotelSearchContext.district = district;
    hotelSearchContext.checkIn = checkIn;
    hotelSearchContext.checkOut = checkOut;
    hotelSearchContext.rooms = rooms;

    const params = new URLSearchParams({
        district,
        checkin: checkIn,
        checkout: checkOut,
        rooms: String(rooms),
        guests: String(guests),
        sort: sortEl.value || "distance"
    });

    resultBox.innerHTML = '<p class="note">Checking nearest available stays...</p>';

    try {
        const hotels = await wildScapeRequest("/api/hotels/search?" + params.toString());
        const destLabel = hotelSearchContext.park
            ? `${hotelSearchContext.park} (${district})`
            : district;
        document.getElementById("resultsTitle").textContent = `Hotels Near ${destLabel}`;

        if (!hotels.length) {
            resultBox.innerHTML = '<p class="note">No rooms are available for those dates and guest numbers.</p>';
            return;
        }

        resultBox.innerHTML = '<div class="hotel-grid">' + hotels.map(hotel => {
            const mapUrl = "https://www.google.com/maps/search/?api=1&query=" +
                encodeURIComponent(`${hotel.name}, ${hotel.address}, ${hotel.district}, Karnataka, India`);
            const distanceText = hotel.distanceKm != null
                ? `${hotel.distanceKm} km from ${destLabel}` + (hotel.demoListing ? " (Demo sample)" : "")
                : `Located in ${hotel.district}`;
            const ratingText = hotel.ratingVerified && hotel.rating != null
                ? `★ ${escapeHtml(hotel.rating)} / 5 (Verified)`
                : "Not verified (Demo listing)";
            const imgSrc = hotel.image || FALLBACK_HOTEL_SVG;

            return `
                <article class="hotel-result" data-hotel-id="${hotel.id}">
                    <div>
                        <img class="hotel-img" src="${escapeHtml(imgSrc)}" alt="${escapeHtml(hotel.name)}"
                             onerror="this.onerror=null; this.src='${FALLBACK_HOTEL_SVG}';">
                        ${hotel.demoListing ? '<span class="ws-badge pending">DEMO LISTING</span>' : '<span class="ws-badge verified">VERIFIED LISTING</span>'}
                        <h3>${escapeHtml(hotel.name)}</h3>
                        <p class="hotel-meta"><strong>Address:</strong> ${escapeHtml(hotel.address)}, ${escapeHtml(hotel.district)}</p>
                        <p class="hotel-meta"><strong>Distance:</strong> ${escapeHtml(distanceText)}</p>
                        <p class="hotel-meta"><strong>Available Rooms:</strong> ${escapeHtml(hotel.availableRooms)} rooms</p>
                        <p class="hotel-meta"><strong>Facilities:</strong> ${escapeHtml(hotel.facilities || "Standard eco-stay amenities")}</p>
                        <p class="hotel-meta"><strong>Rating:</strong> ${escapeHtml(ratingText)}</p>
                        <p class="hotel-price">₹${escapeHtml(hotel.pricePerNight)} <span style="font-size:13px;font-weight:normal;color:#E8E5D9;">per night / room</span></p>
                        <div class="hotel-links" id="hotelLinks-${hotel.id}">
                            <a href="${mapUrl}" target="_blank" rel="noopener noreferrer"
                               class="map-link" onclick="wsShowMapsReturnNotice(document.getElementById('hotelLinks-${hotel.id}'))">
                                📍 View on Google Maps
                            </a>
                        </div>
                    </div>
                    <button type="button" class="book-hotel-btn" onclick="bookThisHotel(${hotel.id})">
                        BOOK THIS HOTEL
                    </button>
                </article>`;
        }).join("") + "</div>";
    } catch (error) {
        resultBox.innerHTML = `<p class="note">${escapeHtml(error.message)}</p>`;
    }
}

async function bookThisHotel(hotelId) {
    if (!hotelSearchContext.checkIn || !hotelSearchContext.checkOut) {
        alert("Please select check-in and check-out dates first.");
        return;
    }
    const destination = hotelSearchContext.park
        ? `${hotelSearchContext.park}, ${hotelSearchContext.district}`
        : hotelSearchContext.district;

    try {
        const result = await wildScapeRequest(`/api/hotels/${hotelId}/reservations`, {
            method: "POST",
            body: {
                checkIn: hotelSearchContext.checkIn,
                checkOut: hotelSearchContext.checkOut,
                rooms: hotelSearchContext.rooms,
                tripBookingId: hotelSearchContext.bookingId || null,
                destination
            }
        });
        window.location.href = "payment.html?reservationId=" + encodeURIComponent(result.reservationId);
    } catch (error) {
        if (error.status === 401) {
            const returnUrl = "hotels.html" + window.location.search;
            window.location.href = "login.html?next=" + encodeURIComponent(returnUrl);
            return;
        }
        alert(error.message);
    }
}

window.addEventListener("DOMContentLoaded", () => {
    const checkin = document.getElementById("checkin");
    const checkout = document.getElementById("checkout");
    const districtEl = document.getElementById("hotelDistrict");
    const guestsEl = document.getElementById("guestsInput");
    const sortEl = document.getElementById("sortSelect");
    const destBanner = document.getElementById("destinationBanner");

    const todayIso = todayLocalIso();
    checkin.min = todayIso;

    checkin.addEventListener("change", function() {
        checkout.min = addDaysIso(this.value, 1) || this.value;
        if (!checkout.value || checkout.value <= this.value) {
            checkout.value = addDaysIso(this.value, 1);
        }
    });

    const params = new URLSearchParams(window.location.search);
    const activeTrip = typeof wsLoadActiveTrip === "function" ? wsLoadActiveTrip() : null;
    const savedPark = (() => {
        try { return JSON.parse(localStorage.getItem("selectedPark") || "null"); } catch (e) { return null; }
    })();

    const district = params.get("district") || activeTrip?.district || savedPark?.district || "";
    const park = params.get("park") || activeTrip?.selectedPark || savedPark?.name || "";
    const bookingIdParam = params.get("bookingId") || activeTrip?.id || "";
    const checkInParam = params.get("checkin") || activeTrip?.travelDate || addDaysIso(todayIso, 1);
    const checkOutParam = params.get("checkout") || "";
    const guestsParam = params.get("guests") || activeTrip?.visitors || "2";

    hotelSearchContext.park = park;
    hotelSearchContext.bookingId = bookingIdParam ? Number(bookingIdParam) : null;

    if (district) districtEl.value = district;
    const validCheckIn = checkInParam >= todayIso ? checkInParam : addDaysIso(todayIso, 1);
    checkin.value = validCheckIn;
    checkout.min = addDaysIso(validCheckIn, 1);
    checkout.value = (checkOutParam && checkOutParam > validCheckIn)
        ? checkOutParam
        : addDaysIso(validCheckIn, 1);
    guestsEl.value = guestsParam;

    if (district || park) {
        const label = park && district ? `${park} (${district})` : (park || district);
        destBanner.innerHTML = `Showing nearest accommodations for your selected destination: <strong>${escapeHtml(label)}</strong>`;
        destBanner.style.display = "block";
    }

    document.getElementById("hotelForm").addEventListener("submit", async event => {
        event.preventDefault();
        await runHotelSearch();
    });

    sortEl.addEventListener("change", () => {
        runHotelSearch();
    });

    if (district) {
        runHotelSearch();
    }
});
