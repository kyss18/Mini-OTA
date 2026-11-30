package com.Mini_OTA.rebuild.domain.response.Booking;

import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import lombok.Data;

import java.math.BigDecimal;

// 1 dòng rooms[].discounts[] của ResBookingDTO (docs/modules/Discount/
// DISCOUNT_API.md mục 5): discount đã áp mấy đêm, giảm bao nhiêu. Lấy từ
// snapshot BookingRoomDiscount — vẫn trả đủ sau khi discount bị sửa/xoá.
@Data
public class ResBookingRoomDiscountDTO {
    private Long discountId;
    private String name;
    private BigDecimal discountValue;
    private DiscountUnit discountUnit;
    private Integer nights;
    private BigDecimal amount;
}
