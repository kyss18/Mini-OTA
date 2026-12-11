package com.Mini_OTA.rebuild.repository;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    // GET /api/v1/manager/bookings — mọi booking của 1 hotel (Booking.hotel),
    // lọc thêm theo phòng / trạng thái thanh toán nếu có. Fetch luôn
    // user + bookingRooms + room (+ roomType cho tên phòng) để không N+1.
    @Query("""
select distinct b from Booking b
left join fetch b.user
left join fetch b.bookingRooms br
left join fetch br.room r
left join fetch r.roomType
where b.hotel.id = :hotelId
  and (:roomId is null or exists (
        select 1 from BookingRoom x where x.booking = b and x.room.id = :roomId))
  and (:status is null or b.paymentStatus = :status)
order by b.bookingDate desc
""")
    List<Booking> findAllByHotelForManager(@Param("hotelId") Long hotelId,
                                           @Param("roomId") Long roomId,
                                           @Param("status") PaymentStatus status);

    @Query("""
select distinct b from Booking b
join fetch b.bookingRooms br
join fetch br.room room
join fetch room.hotel hotel
where b.id = :id
""")
    Optional<Booking> findBookingByUser_Authorize(Long id);

    @Query("select b from Booking b left join b.user u where b.id = :id and (b.guestEmail = :email or u.email = :email)")
    Optional<Booking> findByIdAndEmail(@Param("id") Long id, @Param("email") String email);

    // Cho cron huỷ booking hết hạn — dùng đúng index idx_payment_status_expires.
    List<Booking> findByPaymentStatusAndExpirationTimeBefore(PaymentStatus paymentStatus, LocalDateTime now);

    // Lấy booking + khoá dòng ngay lúc SELECT (SELECT ... FOR UPDATE) — chỉ
    // gọi bên trong @Transactional (CaptureTransactionService), lock nhả khi
    // commit/rollback.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    Optional<Booking> findByStripePaymentId(String stripePaymentId);

    Optional<Booking> findByIdempotencyKey(String idempotencyKey);

    // Cho job reconcile: booking đang PROCESSING (webhook có thể bị miss) +
    // capture kẹt IN_PROGRESS quá cutoff.
    @Query("""
    SELECT b FROM Booking b
    WHERE b.stripePaymentId IS NOT NULL
    AND (
        b.paymentStatus = :processing
        OR b.paymentStatus = :pending
        OR (
            b.captureStatus = :inProgress
            AND b.captureStartedAt < :cutoff
        )
    )
""")
    List<Booking> findForPaymentReconcile(
            @Param("processing") PaymentStatus processing,
            @Param("pending") PaymentStatus pending,
            @Param("inProgress") CaptureStatus inProgress,
            @Param("cutoff") LocalDateTime cutoff
    );

    // Booking Stripe đã Cancelled gần đây — job reconcile kiểm tra Stripe có
    // còn giữ/đã nhận tiền không (query trên không lấy Cancelled).
    @Query("""
    SELECT b FROM Booking b
    WHERE b.stripePaymentId IS NOT NULL
    AND b.paymentStatus = :cancelled
    AND b.expirationTime > :since
""")
    List<Booking> findCancelledStripeSince(
            @Param("cancelled") PaymentStatus cancelled,
            @Param("since") LocalDateTime since
    );
}
