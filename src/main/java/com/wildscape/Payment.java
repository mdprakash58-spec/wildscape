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

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments")
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private HotelReservation reservation;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "upi_id", nullable = false, length = 120)
    private String upiId;

    @Column(name = "utr_number", nullable = false, length = 64)
    private String utrNumber;

    @Column(name = "test_mode", nullable = false)
    private boolean testMode = true;

    @Column(name = "recipient_confirmed", nullable = false)
    private boolean recipientConfirmed = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status = PaymentStatus.PENDING_VERIFICATION;

    @Column(name = "admin_notes", length = 500)
    private String adminNotes;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "verified_by", length = 254)
    private String verifiedBy;

    protected Payment() {}

    public Payment(HotelReservation reservation, AppUser user, BigDecimal amount, String upiId,
                   String utrNumber, boolean testMode, boolean recipientConfirmed) {
        this.reservation = reservation;
        this.user = user;
        this.amount = amount;
        this.upiId = upiId;
        this.utrNumber = utrNumber;
        this.testMode = testMode;
        this.recipientConfirmed = recipientConfirmed;
        this.status = PaymentStatus.PENDING_VERIFICATION;
        this.submittedAt = Instant.now();
    }

    public Long getId() { return id; }
    public HotelReservation getReservation() { return reservation; }
    public AppUser getUser() { return user; }
    public BigDecimal getAmount() { return amount; }
    public String getUpiId() { return upiId; }
    public String getUtrNumber() { return utrNumber; }
    public boolean isTestMode() { return testMode; }
    public boolean isRecipientConfirmed() { return recipientConfirmed; }
    public PaymentStatus getStatus() { return status; }
    public String getAdminNotes() { return adminNotes; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public String getVerifiedBy() { return verifiedBy; }

    public void markVerified(String adminEmail, String notes) {
        this.status = PaymentStatus.VERIFIED;
        this.verifiedAt = Instant.now();
        this.verifiedBy = adminEmail;
        this.adminNotes = notes;
    }

    public void markRejected(String adminEmail, String notes) {
        this.status = PaymentStatus.REJECTED;
        this.verifiedAt = Instant.now();
        this.verifiedBy = adminEmail;
        this.adminNotes = notes;
    }
}
