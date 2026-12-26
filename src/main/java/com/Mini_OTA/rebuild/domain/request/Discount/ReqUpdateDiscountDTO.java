package com.Mini_OTA.rebuild.domain.request.Discount;

import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class ReqUpdateDiscountDTO {
    private Long hotelId;
    private String name;
    private BigDecimal discountValue;
    private DiscountUnit discountUnit;
    private LocalDate startDate;
    private LocalDate endDate;
    private List<Long> roomTypeIds;
    private Boolean active;
}
