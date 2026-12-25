package com.Mini_OTA.rebuild.domain;

import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;


@Entity
@Table(name = "bookings",
        indexes = {
                @Index(
                        name = "idx_payment_status_expires",
                        columnList = "PaymentStatus,ExpirationTime"
                ),
                @Index(name = "idx_booking_hotel", columnList = "hotel_id")
        }
)
@Data
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "UserID", nullable = true)
    private User user;

    @Column(name = "GuestFullName")
    private String guestFullName;

    @Column(name = "GuestEmail")
    private String guestEmail;

    @Column(name = "GuestPhone")
    private String guestPhone;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hotel_id")
    @JsonIgnore
    private Hotel hotel;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BookingRoom> bookingRooms;

    @Column(name = "CheckIn", nullable = false)
    private LocalDate checkIn;

    @Column(name = "CheckOut", nullable = false)
    private LocalDate checkOut;

    @Column(name = "Amount", nullable = false)
    private BigDecimal amount;

    @Column(name = "SubtotalAmount")
    private BigDecimal subtotalAmount;

    @Column(name = "DiscountAmount")
    private BigDecimal discountAmount;

    @Column(name = "PayableAmount")
    private BigDecimal payableAmount;

    @Column(name = "PaymentStatus")
    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus;

    @Column(name = "BookingDate", nullable = false)
    private LocalDateTime bookingDate;

    @Column(name = "ExpirationTime", nullable = false)
    private LocalDateTime expirationTime;

    @Column(name = "stripe_payment_id", unique = true)
    private String stripePaymentId;

    @Column(name = "capture_status")
    @Enumerated(EnumType.STRING)
    private CaptureStatus captureStatus;

    @Column(name = "capture_started_at")
    private LocalDateTime captureStartedAt;

    @Column(name = "idempotency_key", unique = true, length = 100)
    @JsonIgnore
    private String idempotencyKey;

    @Column(name = "guest_access_token_hash", length = 64)
    @JsonIgnore
    private String guestAccessTokenHash;

    public static final String SYSTEM_ACTOR = "System";

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_by")
    private String updatedBy;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        String actor = JwtUtils.getCurrentUserLogin().filter(e -> !e.isBlank()).orElse(null);
        if (actor == null) {
            actor = guestEmail != null && !guestEmail.isBlank() ? guestEmail : SYSTEM_ACTOR;
        }
        this.createdBy = actor;
        this.createdAt = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedBy = JwtUtils.getCurrentUserLogin().filter(e -> !e.isBlank()).orElse(SYSTEM_ACTOR);
        this.updatedAt = LocalDateTime.now();
    }

    public BigDecimal resolvePayableAmount() {
        if (payableAmount != null) {
            return payableAmount;
        }
        if (bookingRooms != null && !bookingRooms.isEmpty() && checkIn != null && checkOut != null) {
            long nights = Math.max(java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut), 1);
            BigDecimal total = BigDecimal.ZERO;
            for (BookingRoom bookingRoom : bookingRooms) {
                if (bookingRoom.getPricePerNight() != null) {
                    total = total.add(bookingRoom.getPricePerNight().multiply(BigDecimal.valueOf(nights)));
                }
            }
            return total;
        }
        return amount;
    }

    public PaymentProvider getPaymentProvider() {
        if (stripePaymentId != null) {
            return PaymentProvider.STRIPE;
        }
        if (paymentStatus == PaymentStatus.Completed
                || paymentStatus == PaymentStatus.REFUND_PENDING
                || paymentStatus == PaymentStatus.REFUNDED) {
            return PaymentProvider.SEPAY;
        }
        return null;
    }
}
