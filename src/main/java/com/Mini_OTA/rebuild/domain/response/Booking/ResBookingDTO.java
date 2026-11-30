package com.Mini_OTA.rebuild.domain.response.Booking;

import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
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
    // Giữ "status" cho FE cũ; paymentStatus là cùng giá trị theo tên mới.
    private PaymentStatus status;
    private PaymentStatus paymentStatus;
    // null = chưa bắt đầu thanh toán (xem Booking.getPaymentProvider()).
    private PaymentProvider paymentProvider;
    private String stripePaymentIntentId;
    // Hạn chót thanh toán — quá giờ này cron tự huỷ booking (xem
    // BookingScheduler), FE dùng để hiện đồng hồ đếm ngược.
    private LocalDateTime expirationTime;
    // Giờ hiện tại của server, cùng đồng hồ với expirationTime — FE lấy hiệu
    // 2 mốc này để tính thời gian còn lại, không phải đoán múi giờ server.
    private LocalDateTime serverTime;
    // Số đêm ở = checkOut - checkIn.
    private Long nights;
    // Giữ nguyên nghĩa cũ cho tương thích (Booking.amount — tổng giá gốc), FE
    // không còn dựa vào; dùng payableAmount.
    private BigDecimal totalAmount;
    // docs/modules/Discount/DISCOUNT_API.md mục 5:
    // subtotalAmount = Σ phòng (giá/đêm × số đêm), discountAmount = tổng giảm
    // cả kỳ, payableAmount = subtotalAmount - discountAmount = số tiền phải trả
    // (Stripe/SePay dùng đúng số này).
    private BigDecimal subtotalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payableAmount;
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
    // Chỉ có trong response tạo booking của khách vãng lai (trả đúng 1 lần,
    // DB chỉ lưu hash) — gửi lại qua header X-Booking-Token khi gọi
    // POST /payments/{id}/sync. lookup() không bao giờ trả field này.
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String guestAccessToken;
}
