let allMessages = [];

async function loadStats() {
    const stats = await wildScapeRequest("/api/admin/stats");
    document.getElementById("adminStats").innerHTML = `
        <div class="stat"><span>Users</span><strong>${escapeHtml(stats.users)}</strong></div>
        <div class="stat"><span>Trip Bookings</span><strong>${escapeHtml(stats.bookings)}</strong></div>
        <div class="stat"><span>Pending Trips</span><strong>${escapeHtml(stats.pendingBookings)}</strong></div>
        <div class="stat"><span>Confirmed Trips</span><strong>${escapeHtml(stats.confirmedBookings)}</strong></div>
        <div class="stat"><span>Pending Payments</span><strong>${escapeHtml(stats.pendingPayments)}</strong></div>
        <div class="stat"><span>Unread Messages</span><strong>${escapeHtml(stats.unreadMessages)}</strong></div>
    `;
}

async function loadPayments() {
    const container = document.getElementById("paymentList");
    const payments = await wildScapeRequest("/api/admin/payments");
    if (!payments.length) {
        container.innerHTML = '<p class="empty">No UPI payment submissions yet.</p>';
        return;
    }
    container.innerHTML = `<div class="table-wrap"><table>
        <thead>
            <tr>
                <th>ID</th><th>User</th><th>Hotel</th><th>Amount</th><th>UTR / Reference</th>
                <th>UPI ID</th><th>Status</th><th>Submitted</th><th>Actions</th>
            </tr>
        </thead>
        <tbody>
            ${payments.map(p => `
                <tr>
                    <td>#${escapeHtml(p.id)}<br><small>Res #${escapeHtml(p.reservationId)}</small></td>
                    <td>${escapeHtml(p.userName)}<br><small>${escapeHtml(p.userEmail)}</small></td>
                    <td>${escapeHtml(p.hotelName)}</td>
                    <td>₹${escapeHtml(p.amount)}</td>
                    <td><strong>${escapeHtml(p.utrNumber)}</strong>${p.testMode ? '<br><span class="badge">TEST MODE</span>' : ''}</td>
                    <td>${escapeHtml(p.upiId)}</td>
                    <td><span class="badge">${escapeHtml(p.status)}</span>${p.adminNotes ? '<br><small>' + escapeHtml(p.adminNotes) + '</small>' : ''}</td>
                    <td>${escapeHtml(new Date(p.submittedAt).toLocaleString())}</td>
                    <td>
                        ${p.status === "PENDING_VERIFICATION" ? `
                            <div style="display:flex;gap:6px;flex-wrap:wrap;">
                                <button type="button" onclick="verifyPayment(${p.id})">VERIFY</button>
                                <button type="button" class="danger" onclick="rejectPayment(${p.id})">REJECT</button>
                            </div>
                        ` : escapeHtml(p.verifiedBy || "Reviewed")}
                    </td>
                </tr>
            `).join("")}
        </tbody>
    </table></div>`;
}

async function verifyPayment(id) {
    try {
        await wildScapeRequest(`/api/admin/payments/${id}/verify`, {
            method: "PUT",
            body: { adminNotes: "Verified by admin" }
        });
        await Promise.all([loadPayments(), loadHotelReservations(), loadBookings(), loadStats()]);
    } catch (error) {
        alert(error.message);
    }
}

async function rejectPayment(id) {
    const reason = prompt("Reason for rejecting this payment reference:", "UTR could not be matched.");
    if (reason === null) return;
    try {
        await wildScapeRequest(`/api/admin/payments/${id}/reject`, {
            method: "PUT",
            body: { adminNotes: reason }
        });
        await Promise.all([loadPayments(), loadHotelReservations(), loadStats()]);
    } catch (error) {
        alert(error.message);
    }
}

async function loadUsers() {
    const search = document.getElementById("userSearch").value.trim();
    const role = document.getElementById("userRoleFilter").value;
    const params = new URLSearchParams();
    if (search) params.set("search", search);
    if (role) params.set("role", role);
    const users = await wildScapeRequest("/api/admin/users?" + params.toString());
    const container = document.getElementById("userList");
    if (!users.length) {
        container.innerHTML = '<p class="empty">No matching users found.</p>';
        return;
    }
    container.innerHTML = `<div class="table-wrap"><table>
        <thead><tr><th>Name</th><th>Email</th><th>Phone</th><th>Role</th><th>Actions</th></tr></thead>
        <tbody>
            ${users.map(u => `
                <tr>
                    <td>${escapeHtml(u.name)}</td>
                    <td>${escapeHtml(u.email)}</td>
                    <td>${escapeHtml(u.phone)}</td>
                    <td><span class="badge">${escapeHtml(u.role)}</span></td>
                    <td><button type="button" class="secondary" onclick="viewUser(${u.id})">Details</button></td>
                </tr>
            `).join("")}
        </tbody>
    </table></div>`;
}

async function viewUser(id) {
    const details = document.getElementById("userDetails");
    const u = await wildScapeRequest("/api/admin/users/" + id);
    details.innerHTML = `
        <div class="message-card">
            <strong>${escapeHtml(u.name)}</strong> (${escapeHtml(u.email)}, ${escapeHtml(u.phone)})<br>
            Trip Plans: ${u.bookings.length} &middot; Favorites: ${u.favorites.length}
        </div>`;
}

async function loadContacts() {
    allMessages = await wildScapeRequest("/api/admin/contacts");
    renderContacts();
}

function renderContacts() {
    const search = document.getElementById("messageSearch").value.trim().toLowerCase();
    const filter = document.getElementById("messageFilter").value;
    const unread = allMessages.filter(m => !m.read).length;
    document.getElementById("unreadBadge").textContent = `${unread} unread`;

    const filtered = allMessages.filter(m => {
        if (filter === "unread" && m.read) return false;
        if (filter === "read" && !m.read) return false;
        if (filter === "replied" && !m.adminReply) return false;
        if (search) {
            return (m.name + " " + m.email + " " + m.message).toLowerCase().includes(search);
        }
        return true;
    });

    const container = document.getElementById("contactList");
    if (!filtered.length) {
        container.innerHTML = '<p class="empty">No contact messages match this filter.</p>';
        return;
    }
    container.innerHTML = filtered.map(m => `
        <div class="message-card ${m.read ? "" : "unread"}">
            <p><strong>${escapeHtml(m.name)}</strong> (${escapeHtml(m.email)} &middot; ${escapeHtml(m.phone)})</p>
            <p>${escapeHtml(m.message)}</p>
            ${m.adminReply ? `<p><em>Reply: ${escapeHtml(m.adminReply)}</em></p>` : ""}
            <textarea id="reply-${m.id}" placeholder="Write a reply..."></textarea>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
                ${!m.read ? `<button type="button" class="secondary" onclick="markMessageRead(${m.id})">Mark Read</button>` : ""}
                <button type="button" onclick="replyMessage(${m.id})">Save Reply</button>
                <button type="button" class="danger" onclick="deleteMessage(${m.id})">Delete</button>
            </div>
        </div>
    `).join("");
}

async function markMessageRead(id) {
    await wildScapeRequest(`/api/admin/contacts/${id}/read`, { method: "PUT" });
    await Promise.all([loadContacts(), loadStats()]);
}

async function replyMessage(id) {
    const reply = document.getElementById(`reply-${id}`).value.trim();
    if (!reply) return;
    await wildScapeRequest(`/api/admin/contacts/${id}/reply`, { method: "PUT", body: { reply } });
    await Promise.all([loadContacts(), loadStats()]);
}

async function deleteMessage(id) {
    await wildScapeRequest(`/api/admin/contacts/${id}`, { method: "DELETE" });
    await Promise.all([loadContacts(), loadStats()]);
}

async function loadBookings() {
    const bookings = await wildScapeRequest("/api/admin/bookings");
    const container = document.getElementById("bookingList");
    if (!bookings.length) {
        container.innerHTML = '<p class="empty">No trip bookings yet.</p>';
        return;
    }
    container.innerHTML = `<div class="table-wrap"><table>
        <thead><tr><th>Code</th><th>Traveller</th><th>Destination</th><th>Date</th><th>Visitors</th><th>Status</th><th>Update</th></tr></thead>
        <tbody>
            ${bookings.map(b => `
                <tr>
                    <td>${escapeHtml(b.code)}</td>
                    <td>${escapeHtml(b.name)}</td>
                    <td>${escapeHtml((b.selectedPark ? b.selectedPark + ", " : "") + b.district)}</td>
                    <td>${escapeHtml(b.travelDate)}</td>
                    <td>${escapeHtml(b.visitors)}</td>
                    <td><span class="badge">${escapeHtml(b.status)}</span></td>
                    <td>
                        <select onchange="updateBookingStatus(${b.id}, this.value)">
                            ${["PENDING", "CONFIRMED", "REJECTED", "COMPLETED"].map(s => `<option value="${s}" ${b.status === s ? "selected" : ""}>${s}</option>`).join("")}
                        </select>
                    </td>
                </tr>
            `).join("")}
        </tbody>
    </table></div>`;
}

async function updateBookingStatus(id, status) {
    await wildScapeRequest(`/api/admin/bookings/${id}/status`, { method: "PUT", body: { status } });
    await Promise.all([loadBookings(), loadStats()]);
}

async function loadHotelReservations() {
    const list = await wildScapeRequest("/api/admin/hotel-reservations");
    const container = document.getElementById("hotelReservationList");
    if (!list.length) {
        container.innerHTML = '<p class="empty">No hotel reservations yet.</p>';
        return;
    }
    container.innerHTML = `<div class="table-wrap"><table>
        <thead><tr><th>ID</th><th>Hotel</th><th>Dates</th><th>Rooms</th><th>Total</th><th>Payment</th><th>Status</th><th>Update</th></tr></thead>
        <tbody>
            ${list.map(r => `
                <tr>
                    <td>#${escapeHtml(r.id)}</td>
                    <td>${escapeHtml(r.hotel)}<br><small>${escapeHtml(r.district)}</small></td>
                    <td>${escapeHtml(r.checkIn)} → ${escapeHtml(r.checkOut)}</td>
                    <td>${escapeHtml(r.rooms)}</td>
                    <td>₹${escapeHtml(r.totalAmount)}</td>
                    <td><span class="badge">${escapeHtml(r.paymentStatus)}</span></td>
                    <td><span class="badge">${escapeHtml(r.status)}</span></td>
                    <td>
                        <select onchange="updateHotelReservationStatus(${r.id}, this.value)">
                            ${["PENDING", "CONFIRMED", "REJECTED", "COMPLETED"].map(s => `<option value="${s}" ${r.status === s ? "selected" : ""}>${s}</option>`).join("")}
                        </select>
                    </td>
                </tr>
            `).join("")}
        </tbody>
    </table></div>`;
}

async function updateHotelReservationStatus(id, status) {
    await wildScapeRequest(`/api/admin/hotel-reservations/${id}/status`, { method: "PUT", body: { status } });
    await loadHotelReservations();
}

window.addEventListener("DOMContentLoaded", async () => {
    try {
        await Promise.all([
            loadStats(), loadPayments(), loadUsers(),
            loadContacts(), loadBookings(), loadHotelReservations()
        ]);
    } catch (error) {
        if (error.status === 401 || error.status === 403) {
            window.location.href = "login.html?next=admin.html";
            return;
        }
        alert(error.message);
    }

    document.getElementById("userSearch").addEventListener("input", loadUsers);
    document.getElementById("userRoleFilter").addEventListener("change", loadUsers);
    document.getElementById("messageSearch").addEventListener("input", renderContacts);
    document.getElementById("messageFilter").addEventListener("change", renderContacts);

    document.getElementById("hotelForm").addEventListener("submit", async event => {
        event.preventDefault();
        const fd = new FormData(event.currentTarget);
        const body = {
            name: fd.get("name"),
            district: fd.get("district"),
            address: fd.get("address"),
            rooms: Number(fd.get("rooms")),
            pricePerNight: Number(fd.get("pricePerNight")),
            distanceKm: fd.get("distanceKm") ? Number(fd.get("distanceKm")) : null,
            facilities: fd.get("facilities") || null
        };
        try {
            const res = await wildScapeRequest("/api/admin/hotels", { method: "POST", body });
            alert(res.message);
            event.currentTarget.reset();
        } catch (error) {
            alert(error.message);
        }
    });

    document.getElementById("adminLogoutBtn").addEventListener("click", async () => {
        try { await wildScapeRequest("/api/auth/logout", { method: "POST" }); }
        finally { window.location.href = "index.html"; }
    });
});
