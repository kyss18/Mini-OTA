package com.Mini_OTA.rebuild.domain.response.Booking;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ResBookingRoomDTO {
    private Long roomId;
    private String roomName;
    private BigDecimal pricePerNight;
}
