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

// Response phòng vật lý cho API manager (/api/manager/rooms...), GET
// /rooms/me và danh sách phòng trong hotel. Có giá/đêm + ảnh của phòng;
// tiện nghi/chính sách thuộc roomType (xem ResRoomTypeDTO).
@Getter
@Setter
public class ResRoomDTO {
    private Long id;
    private String roomNumber;
    private Integer floor;
    private RoomStatus status;
    private BigDecimal price;
    private List<String> images = new ArrayList<>();
    private RoomTypeRef roomType;
    private List<ResViewDTO> views = new ArrayList<>();

    // Tag khuyến mãi (docs/modules/Discount/DISCOUNT_API.md mục 4) — chỉ đổ ở
    // danh sách phòng trong hotel cho khách (GET /hotels/{id}, GET /hotels,
    // nearby) qua RoomService.toPublicRoomDTOs, luôn là mảng ở đó. API manager
    // để null -> không xuất hiện trong JSON.
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<ResDiscountTagDTO> discounts;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoomTypeRef {
        private Long id;
        private String name;
    }
}
