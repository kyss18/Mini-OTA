package com.Mini_OTA.rebuild.domain.response.Rooms;

import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.Mini_OTA.rebuild.domain.response.View.ResViewDTO;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ResRoomDTO {
    private Long id;
    private String roomNumber;
    private Integer floor;
    private RoomStatus status;
    private RoomTypeRef roomType;
    private List<ResViewDTO> views = new ArrayList<>();

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<ResDiscountTagDTO> discounts;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoomTypeRef {
        private Long id;
        private String name;
        private BigDecimal price;
    }
}
