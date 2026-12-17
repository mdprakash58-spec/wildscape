let currentSummary = null;

function badgeClassFor(status) {
    if (status === "VERIFIED" || status === "CONFIRMED") return "ws-badge verified";
    if (status === "REJECTED") return "ws-badge rejected";
    return "ws-badge pending";
}

function renderPaymentSummary(summary) {
    currentSummary = summary;
    const summaryPanel = document.getElementById("bookingSummaryPanel");
    const statusPanel = document.getElementById("paymentStatusPanel");
    const qrPanel = document.getElementById("qrSetupPanel");
    const utrPanel = document.getElementById("utrSubmitPanel");
    const testBanner = document.getElementById("testModeBanner");

    if (!summary.testMode) {
        testBanner.style.display = "none";
    }

    summaryPanel.innerHTML = `
        <h2>Booking Details</h2>
        <div class="summary-grid">
            <div><strong>Hotel:</strong> ${escapeHtml(summary.hotelName)}</div>
            <div><strong>Address:</strong> ${escapeHtml(summary.hotelAddress)}</div>
            <div><strong>Destination:</strong> ${escapeHtml(summary.destination)}</div>
            <div><strong>District:</strong> ${escapeHtml(summary.district)}</div>
            <div><strong>Check-in:</strong> ${escapeHtml(summary.checkIn)}</div>
            <div><strong>Check-out:</strong> ${escapeHtml(summary.checkOut)} (${escapeHtml(summary.nights)} night${summary.nights > 1 ? "s" : ""})</div>
            <div><strong>Rooms:</strong> ${escapeHtml(summary.rooms)} room(s) @ ₹${escapeHtml(summary.pricePerNight)} / night</div>
            <div><strong>Booking Status:</strong> <span class="${badgeClassFor(summary.bookingStatus)}">${escapeHtml(summary.bookingStatus)}</span></div>
        </div>
        <div class="amount-highlight">
            Total Payable Amount: ₹${escapeHtml(summary.totalAmount)}
            <span class="${badgeClassFor(summary.paymentStatus)}" style="margin-left:10px;vertical-align:middle;">
                ${escapeHtml(summary.paymentStatus.replaceAll("_", " "))}
            </span>
        </div>
    `;

    document.getElementById("recipientUpiDisplay").textContent = summary.upiId;
    document.getElementById("payeeNameDisplay").textContent = summary.payeeName;

    if (summary.paymentStatus === "VERIFIED") {
        qrPanel.style.display = "none";
        utrPanel.style.display = "none";
        statusPanel.style.display = "block";
        statusPanel.innerHTML = `
            <div class="status-box verified">
                <h3>✓ Payment Verified &amp; Hotel Booking Confirmed</h3>
                <p>Your payment of <strong>₹${escapeHtml(summary.totalAmount)}</strong> (UTR: <strong>${escapeHtml(summary.latestPayment?.utrNumber || "Verified")}</strong>) has been verified by WildScape admin.</p>
                <p><a href="trip-plans.html" class="ws-nav-btn primary" style="margin-top:10px;">VIEW IN YOUR TRIP PLANS</a></p>
            </div>`;
        return;
    }

    if (summary.paymentStatus === "PENDING_VERIFICATION") {
        qrPanel.style.display = "none";
        utrPanel.style.display = "none";
        statusPanel.style.display = "block";
        statusPanel.innerHTML = `
            <div class="status-box pending">
                <h3>⏳ Payment Submitted — PENDING VERIFICATION</h3>
                <p>UTR / Reference submitted: <strong>${escapeHtml(summary.latestPayment?.utrNumber || "")}</strong></p>
                <p>Your booking will be marked confirmed only after an administrator verifies your payment reference. You can check live status anytime in <a href="trip-plans.html" style="color:#C5A66A;">Your Trip Plans</a>.</p>
            </div>`;
        return;
    }

    if (summary.paymentStatus === "REJECTED") {
        statusPanel.style.display = "block";
        statusPanel.innerHTML = `
            <div class="status-box rejected">
                <h3>Payment Verification Rejected</h3>
                <p>Previous UTR (${escapeHtml(summary.latestPayment?.utrNumber || "N/A")}) could not be verified. Reason: ${escapeHtml(summary.latestPayment?.adminNotes || "Invalid reference")}</p>
                <p>Please generate the QR code again and submit a valid UPI transaction reference.</p>
            </div>`;
    } else {
        statusPanel.style.display = "none";
    }

    qrPanel.style.display = "block";
    utrPanel.style.display = "block";
}

window.addEventListener("DOMContentLoaded", async () => {
    const params = new URLSearchParams(window.location.search);
    const reservationId = params.get("reservationId");
    const summaryPanel = document.getElementById("bookingSummaryPanel");

    if (!reservationId) {
        summaryPanel.innerHTML = `<h2>No Booking Selected</h2><p>Please choose a hotel first.</p><a href="hotels.html" class="ws-nav-btn primary">Explore Hotels</a>`;
        return;
    }

    try {
        const summary = await wildScapeRequest("/api/payments/reservation/" + encodeURIComponent(reservationId));
        renderPaymentSummary(summary);
    } catch (error) {
        if (error.status === 401) {
            window.location.href = "login.html?next=" + encodeURIComponent("payment.html?reservationId=" + reservationId);
            return;
        }
        summaryPanel.innerHTML = `<h2>Could Not Load Booking</h2><p>${escapeHtml(error.message)}</p>`;
        return;
    }

    const confirmCheckbox = document.getElementById("recipientConfirmCheckbox");
    const generateQrBtn = document.getElementById("generateQrBtn");
    const qrDisplayBox = document.getElementById("qrDisplayBox");

    generateQrBtn.addEventListener("click", async () => {
        if (!confirmCheckbox.checked) {
            alert("Please confirm that " + currentSummary.upiId + " is the authorized payment recipient first.");
            return;
        }
        generateQrBtn.disabled = true;
        try {
            const qr = await wildScapeRequest("/api/payments/qr", {
                method: "POST",
                body: {
                    reservationId: Number(reservationId),
                    recipientConfirmed: true,
                    confirmedUpiId: currentSummary.upiId
                }
            });
            document.getElementById("qrPayee").textContent = qr.payeeName;
            document.getElementById("qrUpi").textContent = qr.upiId;
            document.getElementById("qrAmount").textContent = qr.amount;
            document.getElementById("qrImage").src = qr.qrDataUrl;
            qrDisplayBox.style.display = "block";
            qrDisplayBox.scrollIntoView({ behavior: "smooth" });
        } catch (error) {
            alert(error.message);
        } finally {
            generateQrBtn.disabled = false;
        }
    });

    document.getElementById("utrForm").addEventListener("submit", async event => {
        event.preventDefault();
        const errBox = document.getElementById("utrErrorMsg");
        errBox.style.display = "none";

        if (!confirmCheckbox.checked) {
            errBox.textContent = "Please confirm the authorized payment recipient checkbox before submitting.";
            errBox.style.display = "block";
            return;
        }

        const utrNumber = document.getElementById("utrInput").value.trim();
        const btn = event.currentTarget.querySelector('button[type="submit"]');
        btn.disabled = true;

        try {
            await wildScapeRequest("/api/payments/submit", {
                method: "POST",
                body: {
                    reservationId: Number(reservationId),
                    recipientConfirmed: true,
                    utrNumber
                }
            });
            const updated = await wildScapeRequest("/api/payments/reservation/" + encodeURIComponent(reservationId));
            renderPaymentSummary(updated);
        } catch (error) {
            errBox.textContent = error.message;
            errBox.style.display = "block";
        } finally {
            btn.disabled = false;
        }
    });
});
