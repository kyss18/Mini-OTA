package com.Mini_OTA.rebuild.domain.response.Rooms;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

// Một khoảng ngày KHÔNG đặt được của room, đã được cắt (clamp) về trong
// booking window [minDate, maxDate] của ResRoomDTo. Sinh động từ Booking mỗi
// lần fetch room, không có bảng availability riêng.
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ResUnavailableRange {
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate endDate;
}
