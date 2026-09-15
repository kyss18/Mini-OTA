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
@NotNull(message = "Check in date is required")
    private LocalDate checkIn;
@NotNull(message = "Check out date is required")
    private LocalDate checkOut;

    // Chỉ bắt buộc khi đặt phòng KHÔNG đăng nhập (không có JWT) — BookingService
    // tự kiểm tra: có JWT thì dùng user đang login, không có JWT thì bắt buộc
    // đủ 3 field này (không @NotBlank ở đây vì validate có điều kiện, không
    // phải lúc nào cũng bắt buộc — xem BookingService.create).
    private String guestFullName;
    private String guestEmail;
    private String guestPhone;
}
