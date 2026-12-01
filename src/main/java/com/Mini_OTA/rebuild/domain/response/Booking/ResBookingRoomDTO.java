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
    // docs/modules/Discount/DISCOUNT_API.md mục 5 — số tiền cả kỳ ở của phòng:
    // subtotal = pricePerNight × số đêm, total = subtotal - discountAmount.
    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private BigDecimal total;
    // Mỗi discount đã áp cho phòng (snapshot lúc tạo booking). Không có thì [].
    private List<ResBookingRoomDiscountDTO> discounts = new ArrayList<>();
    // Giá từng đêm ở: {date, price, discount, final, discountId}, theo thứ tự
    // ngày. [] với booking tạo trước khi có snapshot từng đêm.
    private List<ResBookingRoomNightDTO> nightly = new ArrayList<>();
}
