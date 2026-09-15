package com.Mini_OTA.rebuild.domain.response.Booking;

import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class ResBookingDTO {
    private Long bookingId;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private PaymentStatus status;
    private BigDecimal totalAmount;
    private List<ResBookingRoomDTO> rooms;
}
