package com.Mini_OTA.rebuild.domain.request.Rooms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

// Phòng chỉ còn những gì khác nhau giữa các phòng cùng loại. Sức chứa, chính
// sách, tiện nghi, hướng nhìn lấy từ loại phòng (roomTypeId — phải thuộc
// đúng khách sạn hotelId).
@Data
public class ReqCreateRoomDTO {
    @NotNull(message = "Hotel id is required")
    private Long hotelId;
    @NotNull(message = "Room type is required")
    private Long roomTypeId;
    @NotBlank(message = "Room name is required")
    private String name;
    @NotNull(message = "Room price is required")
    @Positive
    private BigDecimal price;
    @NotNull(message = "Thumbnail is required")
    private String thumbnail;
    @NotNull(message = "Description is required")
    private String description;
}
