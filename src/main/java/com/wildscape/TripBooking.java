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
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "bookings")
public class TripBooking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "confirmation_code", nullable = false, unique = true, length = 36)
    private String confirmationCode = UUID.randomUUID().toString();
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id")
    private AppUser user;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, length = 100)
    private String district;
    @Column(name = "travel_date", nullable = false)
    private LocalDate travelDate;
    @Column(nullable = false)
    private int visitors;
    @Column(nullable = false)
    private boolean hotelRequired;
    @Column(name = "selected_park", length = 150)
    private String selectedPark;
    @Column(name = "booking_status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private BookingStatus status = BookingStatus.PENDING;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected TripBooking() {}
    public TripBooking(AppUser user, String name, String district, LocalDate travelDate, int visitors, boolean hotelRequired, String selectedPark) {
        this.user = user; this.name = name; this.district = district; this.travelDate = travelDate;
        this.visitors = visitors; this.hotelRequired = hotelRequired; this.selectedPark = selectedPark;
    }
    public Long getId() { return id; }
    public String getConfirmationCode() { return confirmationCode; }
    public AppUser getUser() { return user; }
    public String getName() { return name; }
    public String getDistrict() { return district; }
    public LocalDate getTravelDate() { return travelDate; }
    public int getVisitors() { return visitors; }
    public boolean isHotelRequired() { return hotelRequired; }
    public String getSelectedPark() { return selectedPark; }
    public BookingStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setStatus(BookingStatus status) { this.status = status; }
}
