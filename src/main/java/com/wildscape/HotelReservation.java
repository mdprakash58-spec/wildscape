package com.wildscape;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PostLoad;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "hotel_reservations")
public class HotelReservation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id")
    private AppUser user;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "trip_booking_id")
    private TripBooking tripBooking;
    @Column(length = 180)
    private String destination;
    @Column(name = "check_in", nullable = false)
    private LocalDate checkIn;
    @Column(name = "check_out", nullable = false)
    private LocalDate checkOut;
    @Column(nullable = false)
    private int rooms;
    @Column(name = "total_amount", precision = 10, scale = 2)
    private BigDecimal totalAmount;
    @Enumerated(EnumType.STRING) @Column(name = "booking_status", nullable = false, length = 20)
    private BookingStatus status = BookingStatus.PENDING;
    @Enumerated(EnumType.STRING) @Column(name = "payment_status", length = 30)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected HotelReservation() {}

    public HotelReservation(Hotel hotel, AppUser user, LocalDate checkIn, LocalDate checkOut, int rooms) {
        this(hotel, user, null, hotel.getDistrict(), checkIn, checkOut, rooms, null);
    }

    public HotelReservation(Hotel hotel, AppUser user, TripBooking tripBooking, String destination,
                            LocalDate checkIn, LocalDate checkOut, int rooms, BigDecimal totalAmount) {
        this.hotel = hotel;
        this.user = user;
        this.tripBooking = tripBooking;
        this.destination = destination;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.rooms = rooms;
        this.totalAmount = totalAmount;
        this.paymentStatus = PaymentStatus.UNPAID;
    }

    @PostLoad
    private void defaultPaymentStatus() {
        if (paymentStatus == null) {
            paymentStatus = PaymentStatus.UNPAID;
        }
    }

    public Long getId() { return id; }
    public Hotel getHotel() { return hotel; }
    public AppUser getUser() { return user; }
    public TripBooking getTripBooking() { return tripBooking; }
    public String getDestination() { return destination; }
    public LocalDate getCheckIn() { return checkIn; }
    public LocalDate getCheckOut() { return checkOut; }
    public int getRooms() { return rooms; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public BookingStatus getStatus() { return status; }
    public PaymentStatus getPaymentStatus() { return paymentStatus == null ? PaymentStatus.UNPAID : paymentStatus; }
    public Instant getCreatedAt() { return createdAt; }

    public void setStatus(BookingStatus status) { this.status = status; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public void setDestination(String destination) { this.destination = destination; }
}
