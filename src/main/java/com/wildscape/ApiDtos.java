package com.wildscape;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {}

    public record Message(String status, String message) {}

    public record UserView(Long id, String name, String email, String phone, String role) {
        static UserView from(AppUser user) {
            return new UserView(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(), user.getRole().name());
        }
    }

    public record ProfileView(Long id, String name, String email, String phone, Instant registeredAt,
                              List<BookingView> bookings, List<ParkView> favorites) {}

    public record ProfileUpdateRequest(@NotBlank @Size(max=120) String name,
                                       @NotBlank @Pattern(regexp="\\d{10}") String phone) {}

    public record PasswordChangeRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min=8, max=72) String newPassword,
        @NotBlank String confirmNewPassword
    ) {}

    public record AdminUserView(Long id, String name, String email, String phone, String role, Instant registeredAt) {}

    public record DashboardStats(long users, long bookings, long pendingBookings, long confirmedBookings,
                                 long messages, long unreadMessages, long pendingPayments) {}

    public record RegisterRequest(
        @NotBlank @Size(max=120) String name,
        @NotBlank @Email @Size(max=254) String email,
        @NotBlank @Pattern(regexp="\\d{10}") String phone,
        @NotBlank @Size(min=8, max=72) String password
    ) {}

    public record ParkView(Long id, String name, String district, String place, String category, String image, String description) {
        static ParkView from(Park park) {
            return new ParkView(park.getId(), park.getName(), park.getDistrict(), park.getPlace(), park.getCategory(), park.getImageUrl(), park.getDescription());
        }
    }

    public record BookingRequest(
        @NotBlank @Size(max=120) String name,
        @NotBlank @Size(max=100) String district,
        @NotNull LocalDate travelDate,
        @Min(1) @Max(20) int visitors,
        boolean hotelRequired,
        @Size(max=150) String selectedPark
    ) {}

    public record BookingView(Long id, String code, String name, String district, LocalDate travelDate, int visitors,
                              boolean hotelRequired, String selectedPark, String status, Instant createdAt) {
        static BookingView from(TripBooking b) {
            return new BookingView(b.getId(), b.getConfirmationCode(), b.getName(), b.getDistrict(), b.getTravelDate(),
                b.getVisitors(), b.isHotelRequired(), b.getSelectedPark(), b.getStatus().name(), b.getCreatedAt());
        }
    }

    public record StatusRequest(@NotNull BookingStatus status) {}

    public record HotelView(Long id, String name, String district, String address, int availableRooms,
                            BigDecimal pricePerNight, String image, boolean demoListing,
                            BigDecimal distanceKm, String facilities, BigDecimal rating, boolean ratingVerified) {}

    public record HotelReservationView(Long id, Long hotelId, String hotel, String hotelAddress, String district,
                                       String destination, LocalDate checkIn, LocalDate checkOut, long nights,
                                       int rooms, BigDecimal totalAmount, String status, String paymentStatus,
                                       Instant createdAt, Long tripBookingId) {
        static HotelReservationView from(HotelReservation r) {
            long nights = Math.max(1, ChronoUnit.DAYS.between(r.getCheckIn(), r.getCheckOut()));
            BigDecimal total = r.getTotalAmount() != null ? r.getTotalAmount()
                : r.getHotel().getPricePerNight().multiply(BigDecimal.valueOf(nights)).multiply(BigDecimal.valueOf(r.getRooms()));
            return new HotelReservationView(
                r.getId(), r.getHotel().getId(), r.getHotel().getName(), r.getHotel().getAddress(),
                r.getHotel().getDistrict(), r.getDestination(), r.getCheckIn(), r.getCheckOut(), nights,
                r.getRooms(), total, r.getStatus().name(), r.getPaymentStatus().name(), r.getCreatedAt(),
                r.getTripBooking() != null ? r.getTripBooking().getId() : null
            );
        }
    }

    public record HotelReservationRequest(
        @NotNull LocalDate checkIn,
        @NotNull LocalDate checkOut,
        @Min(1) @Max(10) int rooms,
        Long tripBookingId,
        @Size(max=180) String destination
    ) {}

    public record PaymentView(Long id, Long reservationId, String hotelName, String userName, String userEmail,
                              BigDecimal amount, String upiId, String utrNumber, boolean testMode,
                              boolean recipientConfirmed, String status, String adminNotes,
                              Instant submittedAt, Instant verifiedAt, String verifiedBy) {
        static PaymentView from(Payment p) {
            return new PaymentView(
                p.getId(), p.getReservation().getId(), p.getReservation().getHotel().getName(),
                p.getUser().getFullName(), p.getUser().getEmail(), p.getAmount(), p.getUpiId(),
                p.getUtrNumber(), p.isTestMode(), p.isRecipientConfirmed(), p.getStatus().name(),
                p.getAdminNotes(), p.getSubmittedAt(), p.getVerifiedAt(), p.getVerifiedBy()
            );
        }
    }

    public record PaymentReservationSummary(Long reservationId, String hotelName, String hotelAddress, String district,
                                            String destination, LocalDate checkIn, LocalDate checkOut, long nights,
                                            int rooms, BigDecimal pricePerNight, BigDecimal totalAmount,
                                            String bookingStatus, String paymentStatus, String upiId,
                                            String payeeName, boolean testMode, boolean demoListing,
                                            PaymentView latestPayment) {}

    public record PaymentQrRequest(@NotNull Long reservationId, boolean recipientConfirmed, @NotBlank String confirmedUpiId) {}

    public record PaymentQrResponse(String upiUri, String qrDataUrl, BigDecimal amount, String upiId, String payeeName, boolean testMode) {}

    public record PaymentSubmitRequest(
        @NotNull Long reservationId,
        boolean recipientConfirmed,
        @NotBlank @Pattern(regexp="^[A-Za-z0-9\\-]{8,35}$", message="Enter a valid 8 to 35 character UPI UTR / reference number.") String utrNumber
    ) {}

    public record AdminPaymentActionRequest(@Size(max=500) String adminNotes) {}

    public record TripPlansResponse(UserView user, List<BookingView> tripPlans, List<HotelReservationView> hotelBookings) {}

    public record ContactRequest(
        @NotBlank @Size(max=120) String name,
        @NotBlank @Email @Size(max=254) String email,
        @NotBlank @Pattern(regexp="\\d{10}") String phone,
        @NotBlank @Size(max=3000) String message
    ) {}

    public record ContactView(Long id, String name, String email, String phone, String message, Instant createdAt,
                              boolean read, String adminReply, Instant repliedAt) {}

    public record ReplyRequest(@NotBlank @Size(max=3000) String reply) {}
}
