package com.Mini_OTA.rebuild.domain.request.Discount;

import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
//rule
//start date < end date
//start date >= today
//end date >= today
//if DTO value == unit  && start date > end date in the database
@Data
public class ReqUpdateDiscountDTO {
    @NotNull(message = "Discount id is required")
    private Long id;
    private BigDecimal discountValue;
    private DiscountUnit discountUnit;
    private LocalDate startDate;
    private LocalDate endDate;
}
