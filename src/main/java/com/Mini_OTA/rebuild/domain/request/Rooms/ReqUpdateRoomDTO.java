package com.Mini_OTA.rebuild.domain.request.Rooms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

// roomTypeId null = giữ nguyên loại phòng hiện tại; có giá trị thì phải là
// loại phòng của CÙNG khách sạn với phòng.
@Data
public class ReqUpdateRoomDTO {
    @NotNull(message = "Room id is required")
    private Long roomId;
    private Long roomTypeId;
    @NotBlank(message = "Room name is required")
    private String name;
    @NotNull(message = "Room price is required")
    @Positive
    private BigDecimal price;
    // null = giữ ảnh hiện tại (ảnh tải qua /media, form sửa phòng không gửi lại).
    private String thumbnail;
    private String description;
}
