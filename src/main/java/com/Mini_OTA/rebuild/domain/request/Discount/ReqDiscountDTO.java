package com.Mini_OTA.rebuild.domain.request.Discount;

import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Body chung của POST /discounts và PUT /discounts/{id}. hotelId: admin hệ thống bắt buộc
// chọn lúc tạo; owner/staff bị ép về hotel của mình; lúc sửa bỏ qua (không đổi hotel).
// Kiểm tra liên field (mức giảm theo đơn vị, ngày, phòng thuộc hotel) ở DiscountService.
@Data
public class ReqDiscountDTO {
    private Long hotelId;

    @NotBlank(message = "Discount name is required")
    @Size(max = 50, message = "Discount name must be at most 50 characters")
    private String name;

    @NotNull(message = "Discount value is required")
    private BigDecimal discountValue;

    @NotNull(message = "Discount unit is required")
    private DiscountUnit discountUnit;

    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    @NotNull(message = "End date is required")
    private LocalDate endDate;

    // Rỗng = áp cho mọi phòng của hotel.
    private List<Long> roomIds = new ArrayList<>();

    private Boolean active = true;
}
