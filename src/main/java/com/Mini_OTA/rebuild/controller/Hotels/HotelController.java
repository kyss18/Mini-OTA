package com.Mini_OTA.rebuild.controller.Hotels;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Province;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqCreateHotelDTO;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqUpdateHotelDTO;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelPaginate;
import com.Mini_OTA.rebuild.repository.ProvinceRepository;
import com.Mini_OTA.rebuild.service.HotelService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import com.turkraft.springfilter.boot.Filter;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/")
public class HotelController {
    private final HotelService hotelService;
    private final ProvinceRepository provinceRepository;
    public HotelController(HotelService hotelService, ProvinceRepository provinceRepository) {
        this.hotelService = hotelService;
        this.provinceRepository = provinceRepository;
    }
    @PostMapping("/hotels")
    @ResponseBody
    public ResponseEntity <Hotel> create(@Valid  @ModelAttribute ReqCreateHotelDTO reqCreateHotelDTO,
                                       @RequestPart("thumbnail") MultipartFile multipartFile) throws ExceptMessage,Exception {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.hotelService.create(reqCreateHotelDTO,multipartFile));
    }
    @PutMapping("/hotels")
    @ResponseBody
    public ResponseEntity<Void> uploadHotelImg(@Valid @ModelAttribute ReqUpdateHotelDTO reqUpdateHotelDTO) throws Exception{
        this.hotelService.update_hotel(reqUpdateHotelDTO);
        return ResponseEntity.ok().build();
    }
    @GetMapping("/hotels/{id}/thumbnail")
    @ResponseBody
    public ResponseEntity<Resource> getHotelImg(@PathVariable("id") Long id) throws ExceptMessage {
        return this.hotelService.getImg(id);
    }
    @GetMapping("/hotels/{id}")
    @ResponseBody
    public ResHotelDTo getById(@PathVariable Long id) throws ExceptMessage {
        return this.hotelService.getById(id);
    }

    @GetMapping("/hotels")
    @ResponseBody
    public ResHotelPaginate hotelPaginate(@Filter Specification<Hotel> specification, Pageable pageable) throws ExceptMessage {
        return this.hotelService.getAll(specification,pageable);
    }
    @DeleteMapping("/hotels/{id}")
    @ResponseBody
    @ApiMessage("Delete a hotel")
    public ResponseEntity<Void> delete_hotel(@PathVariable("id") Long id) throws IOException,ExceptMessage {
        this.hotelService.delete_hotel(id);
        return ResponseEntity.ok().build();
    }
}
