package com.Mini_OTA.rebuild.controller.Hotels;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Province;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqCreateHotelDTO;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelPaginate;
import com.Mini_OTA.rebuild.repository.ProvinceRepository;
import com.Mini_OTA.rebuild.service.HotelService;
import com.turkraft.springfilter.boot.Filter;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/hotel")
public class HotelController {
    private final HotelService hotelService;
    private final ProvinceRepository provinceRepository;
    public HotelController(HotelService hotelService, ProvinceRepository provinceRepository) {
        this.hotelService = hotelService;
        this.provinceRepository = provinceRepository;
    }
    @PostMapping("/create")
    @ResponseBody
    public Hotel create(@Valid  @RequestBody ReqCreateHotelDTO reqCreateHotelDTO) throws ExceptMessage {
        return this.hotelService.create(reqCreateHotelDTO);
    }
    @GetMapping("/{id}")
    @ResponseBody
    public ResHotelDTo getById(@PathVariable Long id) throws ExceptMessage {
        return this.hotelService.getById(id);
    }
    @GetMapping("/")
    @ResponseBody
    public ResHotelPaginate hotelPaginate(@Filter Specification<Hotel> specification, Pageable pageable) throws ExceptMessage {
        return this.hotelService.getAll(specification,pageable);
    }
}
