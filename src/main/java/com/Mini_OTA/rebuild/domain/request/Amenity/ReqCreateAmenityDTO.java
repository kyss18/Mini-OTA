package com.Mini_OTA.rebuild.domain.request.Amenity;

import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReqCreateAmenityDTO {
    @NotBlank(message = "Amenity name is required")
    private String name;
    @NotBlank(message = "Amenity icon is required")
    private String icon;
    // HOTEL | ROOM — null = ROOM (giữ tương thích client cũ chưa gửi scope).
    private AmenityScope scope;
}
