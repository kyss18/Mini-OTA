package com.Mini_OTA.rebuild.domain.response.Discount;

import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

// Đối tượng Discount dùng chung cho mọi response quản trị
// (docs/modules/Discount/DISCOUNT_API.md mục 2). roomIds rỗng = mọi phòng.
@Data
public class ResDiscountDTO {
    private Long id;
    private Long hotelId;
    private String hotelName;
    private String name;
    private BigDecimal discountValue;
    private DiscountUnit discountUnit;
    private LocalDate startDate;
    private LocalDate endDate;
    private Boolean active;
    private List<Long> roomIds;
    private Instant createdAt;
    private Instant updatedAt;
    private String createdBy;
}
