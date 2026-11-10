package com.Mini_OTA.rebuild.domain;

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
                )
        }
)
@Data
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    // Nullable — khách đặt phòng KHÔNG cần tài khoản (chỉ cần điền
    // guestFullName/guestEmail/guestPhone bên dưới). Có JWT hợp lệ lúc đặt
    // thì set user, không thì để null + bắt buộc 3 field guest*
    // (xem BookingService.create).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "UserID", nullable = true)
    private User user;

    // Chỉ có giá trị khi user == null (khách vãng lai) — dùng để tự điền lại
    // form thanh toán + tra cứu booking qua GET /bookings/lookup (id + email).
    @Column(name = "GuestFullName")
    private String guestFullName;

    @Column(name = "GuestEmail")
    private String guestEmail;

    @Column(name = "GuestPhone")
    private String guestPhone;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BookingRoom> bookingRooms;

    @Column(name = "CheckIn", nullable = false)
    private LocalDate checkIn;

    @Column(name = "CheckOut", nullable = false)
    private LocalDate checkOut;

    // Tổng giá gốc cả kỳ ở = Σ phòng (giá/đêm × số đêm). Giữ nguyên nghĩa cũ
    // (FE cũ đọc qua ResBookingDTO.totalAmount).
    @Column(name = "Amount", nullable = false)
    private BigDecimal amount;

    // Snapshot giá lúc tạo booking (docs/modules/Discount/DISCOUNT_API.md mục 5).
    // Nullable: booking tạo trước khi có discount không có 3 cột này — luôn
    // đọc số tiền phải trả qua resolvePayableAmount(), không đọc thẳng field.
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

    // Nullable — chỉ có giá trị khi booking được thanh toán qua Stripe
    // (lưu id PaymentIntent pi_xxx để đối soát / refund).
    @Column(name = "stripe_payment_id", unique = true)
    private String stripePaymentId;

    // Trạng thái capture Stripe (manual capture) — null = NOT_STARTED. Webhook
    // và cron chỉ đọc/ghi field này khi đang giữ lock PESSIMISTIC_WRITE
    // (xem CaptureTransactionService).
    @Column(name = "capture_status")
    @Enumerated(EnumType.STRING)
    private CaptureStatus captureStatus;

    // Lúc claim capture (-> IN_PROGRESS) — job reconcile dùng để phân biệt
    // capture bị kẹt (server chết giữa chừng) với capture đang chạy thật.
    @Column(name = "capture_started_at")
    private LocalDateTime captureStartedAt;

    // SHA-256 của token truy cập cấp cho khách vãng lai lúc tạo booking (token
    // gốc chỉ trả về 1 lần) — dùng để authorize POST /payments/{id}/sync.
    // Header Idempotency-Key của POST /bookings — FE gửi lại cùng key khi
    // retry (mất response, double-click) thì trả lại booking cũ thay vì tạo
    // booking thứ 2. UNIQUE: 2 request cùng key chạy song song chỉ 1 insert
    // thắng (xem BookingService.create). null cho booking tạo trước khi có key.
    @Column(name = "idempotency_key", unique = true, length = 100)
    @JsonIgnore
    private String idempotencyKey;

    @Column(name = "guest_access_token_hash", length = 64)
    @JsonIgnore
    private String guestAccessTokenHash;

    // Số tiền khách phải trả — DÙNG CHUNG cho Stripe, SePay (QR + webhook) và
    // response booking. Booking mới: payableAmount đã snapshot lúc tạo.
    // Booking cũ (payableAmount null, chưa có discount): tính lại từ giá/đêm
    // đã lưu ở từng BookingRoom × số đêm; không có dữ liệu phòng/ngày thì lùi
    // về amount (từ commit f2ce9b2 amount đã là tổng cả kỳ ở). Không phải
    // getter (không có tiền tố get) nên JPA/Jackson bỏ qua.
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

    // Booking không lưu cổng thanh toán — suy ra: có PaymentIntent -> STRIPE;
    // đã nhận tiền mà không có intent -> SEPAY (chỉ webhook SePay đánh dấu trả
    // tiền kiểu này, xem BookingService.markPaidIfAmountMatches); còn lại
    // null = chưa bắt đầu thanh toán. Getter (không phải field) nên JPA bỏ qua.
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
