package com.Mini_OTA.rebuild.domain.response.Booking;

import com.Mini_OTA.rebuild.util.constant.PaymentProvider;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class ResManagerBookingDTO {
    private Long bookingId;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private Long nights;
    private PaymentStatus paymentStatus;
    private LocalDateTime expirationTime;
    private BigDecimal payableAmount;
    private PaymentProvider paymentProvider;
    private String customerName;
    private String customerEmail;
    private String customerPhone;
    private List<RoomItem> rooms = new ArrayList<>();
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;

    @Data
    public static class RoomItem {
        private Long bookingRoomId;
        private Long roomId;
        private String roomNumber;
        private String roomName;
        private Long roomTypeId;
        private String roomTypeName;
        private BigDecimal pricePerNight;
    }
}
