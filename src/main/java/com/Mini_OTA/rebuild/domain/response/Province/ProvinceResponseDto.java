package com.Mini_OTA.rebuild.domain.response.Province;

import com.Mini_OTA.rebuild.domain.response.Region.RegionResponseDto;

public record ProvinceResponseDto(
        Long id,
        String name,
        RegionResponseDto region
) {
}
