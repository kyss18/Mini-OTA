package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.response.Ward.ResWardItemDTO;
import com.Mini_OTA.rebuild.service.LocationService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/wards")
public class WardController {
    private final LocationService locationService;
    @GetMapping("/provinces/{id}")
    @ResponseBody
    @ApiMessage("Get wards from province")
    public List<ResWardItemDTO> getWardsFromProvince(@PathVariable("id") String id){
        // Cached in Redis (location:wards:{id}) — see LocationService.
        return this.locationService.getWardsByProvince(id);
    }
}
