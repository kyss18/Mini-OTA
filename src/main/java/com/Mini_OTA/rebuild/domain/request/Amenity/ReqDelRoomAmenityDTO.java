package com.Mini_OTA.rebuild.domain.request.Amenity;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ReqDelRoomAmenityDTO {
    @NotNull(message = "Room id is required")
    private Long room_id;
    @NotNull(message = "Amenity id is required")
    private List<Long> amenities_id;
    @NotNull(message = "Views id is required")
    private List<Long> viewIds;
}
