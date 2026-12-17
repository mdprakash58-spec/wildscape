package com.wildscape;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final BookingRepository bookings;
    private final ContactMessageRepository messages;
    private final HotelRepository hotels;
    private final HotelReservationRepository hotelReservations;
    private final PaymentRepository payments;
    private final UserRepository users;
    private final FavoriteRepository favorites;

    public AdminController(BookingRepository bookings, ContactMessageRepository messages, HotelRepository hotels,
                           HotelReservationRepository hotelReservations, PaymentRepository payments,
                           UserRepository users, FavoriteRepository favorites) {
        this.bookings = bookings;
        this.messages = messages;
        this.hotels = hotels;
        this.hotelReservations = hotelReservations;
        this.payments = payments;
        this.users = users;
        this.favorites = favorites;
    }

    @GetMapping("/stats")
    public ApiDtos.DashboardStats stats() {
        long pendingPayments = payments.findAll().stream()
            .filter(p -> p.getStatus() == PaymentStatus.PENDING_VERIFICATION)
            .count();
        return new ApiDtos.DashboardStats(users.count(), bookings.count(), bookings.countByStatus(BookingStatus.PENDING),
            bookings.countByStatus(BookingStatus.CONFIRMED), messages.count(), messages.countByReadFalse(), pendingPayments);
    }

    @GetMapping("/users")
    public List<ApiDtos.AdminUserView> users(@RequestParam(required = false) String search,
                                             @RequestParam(required = false) Role role) {
        String term = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return users.findAll().stream().filter(user -> role == null || user.getRole() == role)
            .filter(user -> term.isEmpty() || user.getFullName().toLowerCase(Locale.ROOT).contains(term)
                || user.getEmail().toLowerCase(Locale.ROOT).contains(term) || user.getPhone().contains(term))
            .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
            .map(user -> new ApiDtos.AdminUserView(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
                user.getRole().name(), user.getCreatedAt())).toList();
    }

    @GetMapping("/users/{id}")
    public ApiDtos.ProfileView userDetails(@PathVariable Long id) {
        AppUser user = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        return new ApiDtos.ProfileView(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(), user.getCreatedAt(),
            bookings.findByUser_IdOrderByCreatedAtDesc(id).stream().map(ApiDtos.BookingView::from).toList(),
            favorites.findByUser_IdOrderByIdDesc(id).stream().map(favorite -> ApiDtos.ParkView.from(favorite.getPark())).toList());
    }

    @GetMapping("/bookings")
    public List<ApiDtos.BookingView> bookings() {
        return bookings.findAllByOrderByCreatedAtDesc().stream().map(ApiDtos.BookingView::from).toList();
    }

    @PutMapping("/bookings/{id}/status")
    public ApiDtos.BookingView updateStatus(@PathVariable Long id, @Valid @RequestBody ApiDtos.StatusRequest body) {
        TripBooking booking = bookings.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found."));
        booking.setStatus(body.status());
        return ApiDtos.BookingView.from(bookings.save(booking));
    }

    @GetMapping("/contacts")
    public List<ApiDtos.ContactView> contacts() {
        return messages.findAllByOrderByCreatedAtDesc().stream()
            .map(this::contactView).toList();
    }

    @PutMapping("/contacts/{id}/read")
    public ApiDtos.ContactView markRead(@PathVariable Long id) {
        ContactMessage message = findMessage(id);
        message.setRead(true);
        return contactView(messages.save(message));
    }

    @PutMapping("/contacts/{id}/reply")
    public ApiDtos.ContactView reply(@PathVariable Long id, @Valid @RequestBody ApiDtos.ReplyRequest body) {
        ContactMessage message = findMessage(id);
        message.setRead(true);
        message.setAdminReply(body.reply().trim());
        return contactView(messages.save(message));
    }

    @DeleteMapping("/contacts/{id}")
    public ApiDtos.Message deleteMessage(@PathVariable Long id) {
        messages.delete(findMessage(id));
        return new ApiDtos.Message("success", "Message deleted.");
    }

    private ContactMessage findMessage(Long id) {
        return messages.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found."));
    }

    private ApiDtos.ContactView contactView(ContactMessage message) {
        return new ApiDtos.ContactView(message.getId(), message.getName(), message.getEmail(), message.getPhone(),
            message.getMessage(), message.getCreatedAt(), message.isRead(), message.getAdminReply(), message.getRepliedAt());
    }

    @GetMapping("/hotel-reservations")
    @Transactional(readOnly = true)
    public List<ApiDtos.HotelReservationView> hotelReservations() {
        return hotelReservations.findAllByOrderByIdDesc().stream().map(ApiDtos.HotelReservationView::from).toList();
    }

    @PutMapping("/hotel-reservations/{id}/status")
    public ApiDtos.HotelReservationView updateHotelReservation(@PathVariable Long id, @Valid @RequestBody ApiDtos.StatusRequest body) {
        HotelReservation reservation = hotelReservations.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Hotel request not found."));
        reservation.setStatus(body.status());
        return ApiDtos.HotelReservationView.from(hotelReservations.save(reservation));
    }

    @GetMapping("/payments")
    @Transactional(readOnly = true)
    public List<ApiDtos.PaymentView> listPayments() {
        return payments.findAllByOrderBySubmittedAtDesc().stream().map(ApiDtos.PaymentView::from).toList();
    }

    @PutMapping("/payments/{id}/verify")
    @Transactional
    public ApiDtos.PaymentView verifyPayment(@PathVariable Long id,
                                             @RequestBody(required = false) ApiDtos.AdminPaymentActionRequest body,
                                             @AuthenticationPrincipal AppUser admin) {
        Payment payment = payments.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment submission not found."));
        String notes = body != null && body.adminNotes() != null ? body.adminNotes().trim() : "Verified by admin";
        payment.markVerified(admin.getEmail(), notes);
        payments.save(payment);

        HotelReservation reservation = payment.getReservation();
        reservation.setPaymentStatus(PaymentStatus.VERIFIED);
        reservation.setStatus(BookingStatus.CONFIRMED);
        hotelReservations.save(reservation);

        if (reservation.getTripBooking() != null && reservation.getTripBooking().getStatus() == BookingStatus.PENDING) {
            reservation.getTripBooking().setStatus(BookingStatus.CONFIRMED);
            bookings.save(reservation.getTripBooking());
        }
        return ApiDtos.PaymentView.from(payment);
    }

    @PutMapping("/payments/{id}/reject")
    @Transactional
    public ApiDtos.PaymentView rejectPayment(@PathVariable Long id,
                                             @RequestBody(required = false) ApiDtos.AdminPaymentActionRequest body,
                                             @AuthenticationPrincipal AppUser admin) {
        Payment payment = payments.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment submission not found."));
        String notes = body != null && body.adminNotes() != null && !body.adminNotes().isBlank()
            ? body.adminNotes().trim()
            : "Transaction reference could not be verified.";
        payment.markRejected(admin.getEmail(), notes);
        payments.save(payment);

        HotelReservation reservation = payment.getReservation();
        reservation.setPaymentStatus(PaymentStatus.REJECTED);
        reservation.setStatus(BookingStatus.REJECTED);
        hotelReservations.save(reservation);
        return ApiDtos.PaymentView.from(payment);
    }

    public record HotelCreateRequest(String name, String district, String address, int rooms, BigDecimal pricePerNight,
                                     BigDecimal distanceKm, String facilities, String imageUrl,
                                     BigDecimal rating, Boolean ratingVerified) {}

    @PostMapping("/hotels")
    public Map<String, Object> addHotel(@RequestBody HotelCreateRequest body) {
        if (body.name() == null || body.name().isBlank() || body.district() == null || body.district().isBlank()
                || body.address() == null || body.address().isBlank() || body.rooms() < 1
                || body.pricePerNight() == null || body.pricePerNight().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter valid hotel details.");
        }
        Hotel hotel = hotels.save(new Hotel(
            body.name().trim(),
            body.district().trim(),
            body.address().trim(),
            body.rooms(),
            body.pricePerNight(),
            body.imageUrl() != null && !body.imageUrl().isBlank() ? body.imageUrl().trim() : null,
            false,
            body.distanceKm(),
            body.facilities() != null && !body.facilities().isBlank() ? body.facilities().trim() : "Wi-Fi, Parking",
            body.rating(),
            Boolean.TRUE.equals(body.ratingVerified())
        ));
        return Map.of("status", "success", "id", hotel.getId(), "message", "Hotel listing created.");
    }
}
