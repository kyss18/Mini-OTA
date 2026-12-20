package com.Mini_OTA.rebuild.domain.request.Rooms;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReqUpdateRoomTypeDTO {
    @NotNull(message = "Room type id is required")
    private Long roomTypeId;
    @NotBlank(message = "Room type is required")
    private String roomTypeName;
}
