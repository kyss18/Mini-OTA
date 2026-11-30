package com.Mini_OTA.rebuild.domain.request.Discount;

import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// PUT /api/v1/discounts/{id} (docs/modules/Discount/DISCOUNT_API.md mục 3.4).
// Body giống POST, gửi đủ field. hotelId (nếu có) bị bỏ qua — discount không
// đổi hotel được. Validation do DiscountService làm (lỗi luôn là mảng chuỗi).
@Data
public class ReqUpdateDiscountDTO {
    private Long hotelId;
    private String name;
    private BigDecimal discountValue;
    private DiscountUnit discountUnit;
    private LocalDate startDate;
    private LocalDate endDate;
    private List<Long> roomIds;
    private Boolean active;
}
