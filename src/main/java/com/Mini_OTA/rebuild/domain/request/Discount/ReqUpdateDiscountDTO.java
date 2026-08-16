package com.Mini_OTA.rebuild.domain.request.Discount;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ReqUpdateDiscountDTO {
    @NotNull(message = "Discount id is required")
    private Long id;
    private Integer discountPercent;

    private LocalDate startDate;

    private LocalDate endDate;
}
