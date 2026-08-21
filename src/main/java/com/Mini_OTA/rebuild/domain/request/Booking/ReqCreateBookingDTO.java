package com.Mini_OTA.rebuild.domain.request.Booking;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ReqCreateBookingDTO {
    @NotNull(message = "Room id is required")
    private Long roomId;
@NotNull(message = "Check in date is required")
    private LocalDate checkIn;
@NotNull(message = "Check out date is required")
    private LocalDate checkOut;
    private Long discountDetailId;
}
