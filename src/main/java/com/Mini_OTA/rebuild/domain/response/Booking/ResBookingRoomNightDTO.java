package com.Mini_OTA.rebuild.domain.response.Booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

// 1 phần tử rooms[].nightly[] của ResBookingDTO: giá 1 đêm của phòng.
// final = price - discount; discountId = null nếu đêm đó không được giảm.
@Data
public class ResBookingRoomNightDTO {
    private LocalDate date;
    private BigDecimal price;
    private BigDecimal discount;
    // "final" là từ khoá Java nên field tên finalPrice, JSON vẫn là "final".
    @JsonProperty("final")
    private BigDecimal finalPrice;
    private Long discountId;
}
