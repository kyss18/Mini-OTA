package com.Mini_OTA.rebuild.domain.request.Discount;

import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class ReqCreateDiscountDTO {
    @NotNull(message = "Percent is required")
    private BigDecimal discountValue;
    @NotNull(message = "Discount unit is required")
    private DiscountUnit discountUnit;
    @NotNull(message = "Start date is required")
    private LocalDate startDate;
@NotNull(message = "End date is required")
    private LocalDate endDate;

    private List<Long> roomIds;
}
