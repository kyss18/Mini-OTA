package com.Mini_OTA.rebuild.domain.request.Discount;

import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ReqDeleteDiscountRoomDTO {
    @NotNull(message = "Room id cannot be null")
    private Long roomId;
    @NotNull(message = "Discount id cannot be null")
    private List<Long> discountId;
}
