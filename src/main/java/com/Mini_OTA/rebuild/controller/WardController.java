package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.repository.WardRepository;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/wards")
public class WardController {
    private final WardRepository wardRepository;
    @GetMapping("/provinces/{id}")
    @ResponseBody
    @ApiMessage("Get wards from province")
    public List<String> getWardsFromProvince(@PathVariable("id") String id){
        return this.wardRepository.findByProvinceId(id).stream().map(ward -> ward.getName()).toList();
    }
}
