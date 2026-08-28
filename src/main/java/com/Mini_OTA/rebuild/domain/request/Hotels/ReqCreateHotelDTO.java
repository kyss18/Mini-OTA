package com.Mini_OTA.rebuild.domain.request.Hotels;

import com.Mini_OTA.rebuild.domain.Province;
import com.Mini_OTA.rebuild.domain.Ward;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data

public class ReqCreateHotelDTO {
    @NotBlank(message = "Hotel name is required")
    private String name;
    @NotBlank(message = "Hotel address is required")
    private String address;
    @NotBlank(message = "Hotel image is required")
    private String image;
    @NotBlank(message = "Hotel latitude is required")
    private String latitude;
    @NotBlank(message = "Hotel longitude is required")
    private String longitude;
    // wardId giờ là mã hành chính VN thật (String, vd. "00004"), không phải
    // id tự tăng nữa — xem Ward.java.
    @NotBlank(message = "Hotel ward_id is required")
    private String wardId;
}
