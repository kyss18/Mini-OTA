package com.Mini_OTA.rebuild.domain.response.Booking;

import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// GET /api/v1/manager/bookings — bản gọn cho owner/staff: booking + các phòng
// đã đặt + thông tin liên hệ cơ bản của khách + ngày ở. Có số tiền
// phải trả + cổng thanh toán, không có chi tiết từng đêm / giảm giá / id Stripe (xem ResBookingDTO cho bản đầy đủ).
@Data
public class ResManagerBookingDTO {
    private Long bookingId;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private Long nights;
    // Để manager biết booking nào còn huỷ được (Pending) trước khi gọi cancel.
    private PaymentStatus paymentStatus;
    // Hạn chót thanh toán — quá giờ này booking Pending tự huỷ.
    private LocalDateTime expirationTime;
    // Số tiền khách phải trả (đã trừ giảm giá) — Booking.resolvePayableAmount().
    private BigDecimal payableAmount;
    // null = chưa bắt đầu thanh toán (xem Booking.getPaymentProvider()).
    private PaymentProvider paymentProvider;
    // Khách: tài khoản -> lấy từ User; vãng lai -> Booking.guest*.
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private List<RoomItem> rooms = new ArrayList<>();
    // Audit (Booking @PrePersist/@PreUpdate): email người tạo / người sửa cuối
    // (vd. owner huỷ -> email owner), "System" = cron hết hạn / webhook thanh
    // toán. updatedBy/updatedAt null = chưa sửa lần nào.
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;

    @Data
    public static class RoomItem {
        private Long bookingRoomId;
        private Long roomId;
        private String roomNumber;
        // "<loại phòng> - <số phòng>" (Room.displayName).
        private String roomName;
        // Loại phòng HIỆN TẠI của phòng.
        private Long roomTypeId;
        private String roomTypeName;
        // Giá/đêm chốt lúc đặt (BookingRoom.pricePerNight), không phải giá hiện tại.
        private BigDecimal pricePerNight;
    }
}
