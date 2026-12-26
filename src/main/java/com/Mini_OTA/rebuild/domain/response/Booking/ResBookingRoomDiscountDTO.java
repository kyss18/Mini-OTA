package com.Mini_OTA.rebuild.domain.response.Booking;

import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ResBookingRoomDiscountDTO {
    private Long discountId;
    private String name;
    private BigDecimal discountValue;
    private DiscountUnit discountUnit;
    private Integer nights;
    private BigDecimal amount;
}
