package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.response.Province.ResProvinceItemDTO;
import com.Mini_OTA.rebuild.service.LocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/provinces")
@RequiredArgsConstructor
public class ProvincesController {
    private final LocationService locationService;

    // Cached in Redis (location:provinces:all) — see LocationService.
    @RequestMapping("")
    public List<ResProvinceItemDTO> getAll(){
        return locationService.getProvinces();
    }

}
