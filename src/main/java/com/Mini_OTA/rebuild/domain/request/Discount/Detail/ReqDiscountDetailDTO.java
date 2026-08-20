package com.Mini_OTA.rebuild.domain.request.Discount.Detail;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ReqDiscountDetailDTO {
    @NotNull(message = "Discount id is required")
    private Long discountId;
    @NotNull(message = "StartDate is required")
    private LocalDate startDate;
    @NotNull(message = "EndDate is required")
    private LocalDate endDate;
}
