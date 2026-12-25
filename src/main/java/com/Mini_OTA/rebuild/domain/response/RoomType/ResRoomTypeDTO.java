package com.Mini_OTA.rebuild.domain.response.RoomType;

import com.Mini_OTA.rebuild.domain.response.Amenity.ResAmenityDTO;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountTagDTO;
import com.Mini_OTA.rebuild.domain.response.View.ResViewDTO;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// Response loại phòng (manager + công khai). KHÔNG có hotel/rooms
// (back-reference) -> không lặp vô hạn, không lộ dữ liệu hotel.
//  - views: DISTINCT các view gộp từ phòng thuộc loại này
//  - totalRooms: tổng số phòng vật lý của loại này
//  - availableRooms: chỉ có khi gọi API công khai kèm checkIn/checkOut, còn lại null
//  - discounts: luôn là mảng (rỗng nếu không có)
@Getter
@Setter
public class ResRoomTypeDTO {
    private Long id;
    private String name;
    // Giá/đêm của loại phòng (null = loại phòng cũ chưa nhập giá, chưa đặt được).
    private BigDecimal price;
    private Integer capacity;
    private Boolean allowSmoking;
    private Boolean allowPets;
    private Boolean cancellationPolicy;
    private String description;
    private String thumbnail;
    private List<ResAmenityDTO> amenities = new ArrayList<>();
    private List<ResViewDTO> views = new ArrayList<>();
    private Long totalRooms;
    private Long availableRooms;
    private List<ResDiscountTagDTO> discounts = new ArrayList<>();
}
