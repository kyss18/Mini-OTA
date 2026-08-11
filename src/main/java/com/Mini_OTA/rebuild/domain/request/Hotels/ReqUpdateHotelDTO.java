package com.Mini_OTA.rebuild.domain.request.Hotels;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class ReqUpdateHotelDTO {
    @NotNull(message = "Hotel id is required")
    private Long id;
    @NotBlank(message = "Hotel name is required")
    private String name;
    //@NotBlank(message = "Hotel address is required")
    private String address;
    //@NotBlank(message = "Hotel description is required")
    private String description;
    //@NotBlank(message = "Hotel image is required")
    //@NotBlank(message = "Hotel latitude is required")
    private String latitude;
    //@NotBlank(message = "Hotel longitude is required")
    private String longitude;
    private MultipartFile thumbnail;
    @NotNull(message = "Hotel province_id is required")
    private Long provinceId;
}
