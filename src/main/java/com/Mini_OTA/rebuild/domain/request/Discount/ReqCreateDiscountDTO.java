package com.Mini_OTA.rebuild.domain.request.Discount;

import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// POST /api/v1/discounts (docs/modules/Discount/DISCOUNT_API.md mục 3.3).
// Không dùng Bean Validation ở đây: lỗi validation của discount phải luôn trả
// "error" là MẢNG chuỗi (mục 3.6), DiscountService tự kiểm tra và gom lỗi.
@Data
public class ReqCreateDiscountDTO {
    // Chỉ admin (hotelId = 0) dùng. Owner/staff gửi gì cũng bị ép về hotel của mình.
    private Long hotelId;
    private String name;
    private BigDecimal discountValue;
    private DiscountUnit discountUnit;
    private LocalDate startDate;
    private LocalDate endDate;
    // [] = áp dụng mọi phòng của hotel. Bắt buộc gửi (kể cả []).
    private List<Long> roomIds;
    // Không gửi -> true.
    private Boolean active;
}
