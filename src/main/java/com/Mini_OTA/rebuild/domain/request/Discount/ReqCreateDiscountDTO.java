package com.Mini_OTA.rebuild.domain.request.Discount;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ReqCreateDiscountDTO {
    @NotNull(message = "Percent is required")
    private Integer discountPercent;
    @NotNull(message = "Start date is required")
    private LocalDate startDate;
@NotNull(message = "End date is required")
    private LocalDate endDate;
}
