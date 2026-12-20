package com.Mini_OTA.rebuild.domain.request.Amenity;

import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReqUpdateAmenityDTO {
    @NotNull(message = "Amenity id is required")
    private Long id;
    @NotBlank(message = "Amenity name is required")
    private String name;
    @NotBlank(message = "Amenity icon is required")
    private String icon;
    // null = giữ nguyên scope hiện tại.
    private AmenityScope scope;
}
