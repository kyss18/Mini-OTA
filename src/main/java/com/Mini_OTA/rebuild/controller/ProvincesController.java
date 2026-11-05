package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.Province;
import com.Mini_OTA.rebuild.domain.response.Province.ResProvinceItemDTO;
import com.Mini_OTA.rebuild.repository.ProvinceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/provinces")
@RequiredArgsConstructor
public class ProvincesController {
    private final ProvinceRepository provinceRepository;

    @RequestMapping("")
    public List<ResProvinceItemDTO> getAll(){
        return provinceRepository.findAll().stream()
                .map(province -> new ResProvinceItemDTO(province.getId(), province.getName()))
                .toList();
    }

}
