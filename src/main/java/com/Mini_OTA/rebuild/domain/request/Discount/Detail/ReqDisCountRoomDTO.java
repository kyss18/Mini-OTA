package com.Mini_OTA.rebuild.domain.request.Discount.Detail;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ReqDisCountRoomDTO {
    @NotNull(message = "Room id is required")
    private Long roomId;
    @NotNull(message = "Discount id is required")
    private List<Long> discountId;
}
