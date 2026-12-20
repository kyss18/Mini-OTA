package com.Mini_OTA.rebuild.domain.response.Booking;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// Rút gọn cho GET /bookings/me
@Data
public class ResMyBookingDTO {
    private Long id;
    private LocalDateTime bookingDate;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private BigDecimal amount;
    // docs/modules/Discount/DISCOUNT_API.md mục 5 — cùng nghĩa như ResBookingDTO.
    private BigDecimal subtotalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payableAmount;
    private PaymentStatus paymentStatus;
    // null = chưa bắt đầu thanh toán (xem Booking.getPaymentProvider()).
    private PaymentProvider paymentProvider;
    private String stripePaymentIntentId;
    private List<BookingRoomItem> bookingRooms;

    @Data
    public static class BookingRoomItem {
        private Long id;
        private BigDecimal pricePerNight;
        private RoomItem room;
    }

    @Data
    public static class RoomItem {
        private Long id;
        private String name;
        private String thumbnail;
    }

    public static ResMyBookingDTO from(Booking b) {
        ResMyBookingDTO dto = new ResMyBookingDTO();
        dto.setId(b.getId());
        dto.setBookingDate(b.getBookingDate());
        dto.setCheckIn(b.getCheckIn());
        dto.setCheckOut(b.getCheckOut());
        dto.setAmount(b.getAmount());
        // Booking cũ chưa có snapshot: payable = resolvePayableAmount(), giảm = 0.
        BigDecimal payable = b.resolvePayableAmount();
        dto.setPayableAmount(payable);
        dto.setDiscountAmount(b.getDiscountAmount() != null ? b.getDiscountAmount() : BigDecimal.ZERO);
        dto.setSubtotalAmount(b.getSubtotalAmount() != null ? b.getSubtotalAmount() : payable);
        dto.setPaymentStatus(b.getPaymentStatus());
        dto.setPaymentProvider(b.getPaymentProvider());
        dto.setStripePaymentIntentId(b.getStripePaymentId());
        dto.setBookingRooms(b.getBookingRooms() == null ? List.of() : b.getBookingRooms().stream().map(br -> {
            BookingRoomItem item = new BookingRoomItem();
            item.setId(br.getId());
            item.setPricePerNight(br.getPricePerNight());
            RoomItem room = new RoomItem();
            room.setId(br.getRoom().getId());
            // Room không còn name/thumbnail: tên = "<loại phòng> - <số phòng>",
            // ảnh = thumbnail của loại phòng.
            room.setName(Room.displayName(br.getRoom()));
            room.setThumbnail(br.getRoom().getRoomType() == null ? null : br.getRoom().getRoomType().getThumbnail());
            item.setRoom(room);
            return item;
        }).toList());
        return dto;
    }
}
