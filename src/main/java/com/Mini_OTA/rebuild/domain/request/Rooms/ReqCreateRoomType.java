package com.Mini_OTA.rebuild.domain.request.Rooms;


import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReqCreateRoomType {
    @NotBlank(message = "Room type is required")
    private String roomTypeName;
}
