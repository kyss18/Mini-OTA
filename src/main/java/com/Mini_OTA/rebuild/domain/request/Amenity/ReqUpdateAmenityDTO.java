package com.Mini_OTA.rebuild.domain.request.Amenity;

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
}
