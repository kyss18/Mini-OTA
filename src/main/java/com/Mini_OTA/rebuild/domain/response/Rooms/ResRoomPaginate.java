package com.Mini_OTA.rebuild.domain.response.Rooms;

import com.Mini_OTA.rebuild.domain.Meta;
import lombok.Data;

import java.util.List;

// Response DTO cho GET /api/v1/hotel/{id_hotel}/rooms — cùng shape phân trang
// như ResHotelPaginate: Meta + danh sách ResRoomDetailDTO.
@Data
public class ResRoomPaginate {
    Meta meta;
    List<ResRoomDetailDTO> result;
}
