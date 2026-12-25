package com.Mini_OTA.rebuild.domain.request.Booking;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class ReqCreateBookingDTO {
    @NotEmpty(message = "Room ids are required")
    private List<Long> roomIds;
    private Long viewId;
@NotNull(message = "Check in date is required")
    private LocalDate checkIn;
@NotNull(message = "Check out date is required")
    private LocalDate checkOut;

    private String guestFullName;
    private String guestEmail;
    private String guestPhone;
}
