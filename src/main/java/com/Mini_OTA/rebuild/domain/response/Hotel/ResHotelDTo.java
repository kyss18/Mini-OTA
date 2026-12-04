package com.Mini_OTA.rebuild.domain.response.Hotel;

import com.Mini_OTA.rebuild.domain.Ward;
import com.Mini_OTA.rebuild.domain.response.Amenity.ResAmenityDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResHotelDTo{
    private Long id;

    private String name;

    private String address;

    private String image;
    private String latitude;

    private String longitude;

    private Ward ward;

    // Phòng vật lý của hotel (ResRoomDTO: số phòng, tầng, trạng thái, loại
    // phòng {id, name}, views). Giá/ảnh/tiện nghi phòng xem
    // GET /api/v1/hotels/{id}/room-types.
    private List<ResRoomDTO> rooms = new ArrayList<>();

    // Xem Hotel.averagePrice — AVG(RoomType.price), null nếu hotel chưa có RoomType nào.
    private BigDecimal averagePrice;

    // Tiện nghi chung của hotel (scope = HOTEL).
    private List<ResAmenityDTO> amenities = new ArrayList<>();
}
