package com.Mini_OTA.rebuild.domain.response.Hotel;

import com.Mini_OTA.rebuild.domain.response.Province.ProvinceResponseDto;

public record ResHotelDTo(
        Long id,

        String name,

        String address,

        String image,

        String latitude,

        String longitude,

        ProvinceResponseDto province
) {
}
