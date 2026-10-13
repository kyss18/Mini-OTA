package com.Mini_OTA.rebuild.domain.response.Booking;

import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ResBookingDTO {
    private Long bookingId;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private PaymentStatus status;
    // Hạn chót thanh toán — quá giờ này cron tự huỷ booking (xem
    // BookingScheduler), FE dùng để hiện đồng hồ đếm ngược.
    private LocalDateTime expirationTime;
    private BigDecimal totalAmount;
    private List<ResBookingRoomDTO> rooms;
    // Cho trang success (hiển thị hoá đơn trong lúc chờ webhook xác nhận
    // thanh toán) — trước đây không endpoint booking nào trả tên/địa chỉ
    // khách sạn (Room.hotel có @JsonIgnore), FE phải tự giữ trong state lúc
    // checkout nên mất hết nếu refresh trang. Tất cả room trong 1 booking
    // luôn cùng 1 hotel (ràng buộc lúc tạo, xem BookingService.create).
    private String hotelName;
    private String hotelAddress;
    // Cho trang /checkout/payment hiện lại để khách tự đối chiếu. Khách vãng
    // lai lấy thẳng từ Booking.guest*; đã đăng nhập thì Booking không lưu
    // riêng field này (guestFullName/Email/Phone chỉ set khi KHÔNG đăng nhập,
    // xem BookingService.create) nên lấy từ User liên kết — xem toDTO().
    private String guestFullName;
    private String guestEmail;
    private String guestPhone;
}
