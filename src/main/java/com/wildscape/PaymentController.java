package com.wildscape;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final HotelReservationRepository reservations;
    private final PaymentRepository payments;
    private final QrCodeService qrCodeService;
    private final String upiId;
    private final String payeeName;
    private final boolean testMode;

    public PaymentController(HotelReservationRepository reservations,
                             PaymentRepository payments,
                             QrCodeService qrCodeService,
                             @Value("${wildscape.payment.upi-id:7760939288-z969@ybl}") String upiId,
                             @Value("${wildscape.payment.payee-name:WildScape}") String payeeName,
                             @Value("${wildscape.payment.test-mode:true}") boolean testMode) {
        this.reservations = reservations;
        this.payments = payments;
        this.qrCodeService = qrCodeService;
        this.upiId = upiId.trim();
        this.payeeName = payeeName.trim();
        this.testMode = testMode;
    }

    @GetMapping("/reservation/{reservationId}")
    @Transactional(readOnly = true)
    public ApiDtos.PaymentReservationSummary getReservationSummary(@PathVariable Long reservationId,
                                                                     @AuthenticationPrincipal AppUser user) {
        HotelReservation reservation = loadAuthorizedReservation(reservationId, user);
        long nights = Math.max(1, ChronoUnit.DAYS.between(reservation.getCheckIn(), reservation.getCheckOut()));
        BigDecimal totalAmount = resolveTotalAmount(reservation, nights);
        ApiDtos.PaymentView latest = payments.findFirstByReservation_IdOrderBySubmittedAtDesc(reservationId)
            .map(ApiDtos.PaymentView::from)
            .orElse(null);

        return new ApiDtos.PaymentReservationSummary(
            reservation.getId(),
            reservation.getHotel().getName(),
            reservation.getHotel().getAddress(),
            reservation.getHotel().getDistrict(),
            reservation.getDestination() != null ? reservation.getDestination() : reservation.getHotel().getDistrict(),
            reservation.getCheckIn(),
            reservation.getCheckOut(),
            nights,
            reservation.getRooms(),
            reservation.getHotel().getPricePerNight(),
            totalAmount,
            reservation.getStatus().name(),
            reservation.getPaymentStatus().name(),
            upiId,
            payeeName,
            testMode,
            reservation.getHotel().isDemoListing(),
            latest
        );
    }

    @PostMapping("/qr")
    public ApiDtos.PaymentQrResponse generateUpiQr(@Valid @RequestBody ApiDtos.PaymentQrRequest body,
                                                   @AuthenticationPrincipal AppUser user) {
        if (!body.recipientConfirmed()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Please confirm that " + upiId + " is the authorized payment recipient before generating the QR code.");
        }
        if (!upiId.equalsIgnoreCase(body.confirmedUpiId().trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Recipient UPI ID mismatch. Only the configured authorized UPI recipient may be used.");
        }

        HotelReservation reservation = loadAuthorizedReservation(body.reservationId(), user);
        if (reservation.getPaymentStatus() == PaymentStatus.VERIFIED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This reservation payment has already been verified.");
        }

        long nights = Math.max(1, ChronoUnit.DAYS.between(reservation.getCheckIn(), reservation.getCheckOut()));
        BigDecimal totalAmount = resolveTotalAmount(reservation, nights);
        String txnRef = "WS" + reservation.getId();
        String note = "WildScape Booking #" + reservation.getId();
        String upiUri = qrCodeService.buildUpiUri(upiId, payeeName, totalAmount, txnRef, note);
        String qrDataUrl = qrCodeService.generatePngDataUri(upiUri, 280);

        return new ApiDtos.PaymentQrResponse(upiUri, qrDataUrl, totalAmount, upiId, payeeName, testMode);
    }

    @PostMapping("/submit")
    @Transactional
    public ApiDtos.PaymentView submitPayment(@Valid @RequestBody ApiDtos.PaymentSubmitRequest body,
                                             @AuthenticationPrincipal AppUser user) {
        if (!body.recipientConfirmed()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Please confirm the authorized payment recipient before submitting your transaction reference.");
        }

        HotelReservation reservation = loadAuthorizedReservation(body.reservationId(), user);
        if (reservation.getPaymentStatus() == PaymentStatus.VERIFIED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This reservation payment is already verified.");
        }
        if (reservation.getPaymentStatus() == PaymentStatus.PENDING_VERIFICATION) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "A payment submission is already pending admin verification for this booking.");
        }

        String utr = body.utrNumber().trim().toUpperCase();
        if (payments.existsByUtrNumberIgnoreCaseAndStatusNot(utr, PaymentStatus.REJECTED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This UPI transaction reference (UTR) has already been submitted.");
        }

        if (reservation.getStatus() == BookingStatus.REJECTED) {
            long reserved = reservations.reservedRooms(reservation.getHotel().getId(), reservation.getCheckIn(), reservation.getCheckOut());
            int available = reservation.getHotel().getTotalRooms() - (int) reserved;
            if (available < reservation.getRooms()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Rooms for these dates are no longer available.");
            }
            reservation.setStatus(BookingStatus.PENDING);
        }

        long nights = Math.max(1, ChronoUnit.DAYS.between(reservation.getCheckIn(), reservation.getCheckOut()));
        BigDecimal totalAmount = resolveTotalAmount(reservation, nights);
        reservation.setTotalAmount(totalAmount);
        reservation.setPaymentStatus(PaymentStatus.PENDING_VERIFICATION);
        reservations.save(reservation);

        Payment payment = payments.save(new Payment(
            reservation, user, totalAmount, upiId, utr, testMode, true
        ));
        return ApiDtos.PaymentView.from(payment);
    }

    private HotelReservation loadAuthorizedReservation(Long reservationId, AppUser user) {
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in to continue.");
        }
        HotelReservation reservation = reservations.findById(reservationId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Hotel booking not found."));
        boolean isOwner = reservation.getUser() != null && reservation.getUser().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this hotel booking.");
        }
        return reservation;
    }

    private static BigDecimal resolveTotalAmount(HotelReservation reservation, long nights) {
        if (reservation.getTotalAmount() != null && reservation.getTotalAmount().signum() > 0) {
            return reservation.getTotalAmount();
        }
        return reservation.getHotel().getPricePerNight()
            .multiply(BigDecimal.valueOf(nights))
            .multiply(BigDecimal.valueOf(reservation.getRooms()));
    }
}
