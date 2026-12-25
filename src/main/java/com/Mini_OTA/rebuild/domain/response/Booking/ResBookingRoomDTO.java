package com.Mini_OTA.rebuild.domain.response.Booking;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class ResBookingRoomDTO {
    private Long roomId;
    private String roomName;
    private BigDecimal pricePerNight;
    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private BigDecimal total;
    private List<ResBookingRoomDiscountDTO> discounts = new ArrayList<>();
    private List<ResBookingRoomNightDTO> nightly = new ArrayList<>();
}
