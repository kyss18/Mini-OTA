package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqCreateAmenityDTO;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqUpdateAmenityDTO;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqHotelAmenitiesDTO;
import com.Mini_OTA.rebuild.domain.response.Amenity.ResAmenityDTO;
import com.Mini_OTA.rebuild.service.crud.AmenityCrud;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AmenityController {
    private final AmenityCrud amenityService;

    public AmenityController(AmenityCrud amenityService) {
        this.amenityService = amenityService;
    }
    @PostMapping("/v1/amenity")
    @PreAuthorize("hasAuthority('AMENITY_CREATE')")
    @ApiMessage("Create a amenity")
    public ResponseEntity<Amenities> create(@Valid @RequestBody ReqCreateAmenityDTO reqCreateAmenityDTO) throws ExceptMessage{
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(this.amenityService.create(reqCreateAmenityDTO));
    }
    @GetMapping("/v1/amenity")
    @ApiMessage("Get amenities")
    public ResponseEntity<List<Amenities>> get(@RequestParam(value = "scope", required = false) AmenityScope scope) {
        return ResponseEntity.ok(this.amenityService.get_all(scope));
    }
    @PutMapping("/v1/amenity")
    @PreAuthorize("hasAuthority('AMENITY_UPDATE')")
    @ApiMessage("Update a amenity")
    public ResponseEntity<Amenities> update(@Valid @RequestBody ReqUpdateAmenityDTO reqUpdateAmenityDTO) throws ExceptMessage{
        return ResponseEntity.ok(this.amenityService.update(reqUpdateAmenityDTO.getId(), reqUpdateAmenityDTO));
    }
    @DeleteMapping("/v1/amenity/{id}")
    @PreAuthorize("hasAuthority('AMENITY_DELETE')")
    @ApiMessage("Delete a amenity")
    public ResponseEntity<Map<String, List<Long>>> delete(@PathVariable("id") Long id) throws ExceptMessage{
        return ResponseEntity.ok(this.amenityService.deleteAndDetach(id));
    }
    @PostMapping("/v1/amenity_list")
    @PreAuthorize("hasAuthority('AMENITY_CREATE')")
    @ApiMessage("Create a amenity")
    public ResponseEntity<List<Amenities>> create_list(@RequestBody List<ReqCreateAmenityDTO> reqCreateAmenityDTO) throws ExceptMessage{
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(this.amenityService.create(reqCreateAmenityDTO));
    }

    @PutMapping("/manager/hotel/amenities")
    @PreAuthorize("hasAnyAuthority('HOTEL_UPDATE_OWN', 'HOTEL_UPDATE_ALL')")
    @ApiMessage("Set amenities of my hotel")
    public ResponseEntity<List<ResAmenityDTO>> setHotelAmenities(@Valid @RequestBody ReqHotelAmenitiesDTO req) {
        return ResponseEntity.ok(this.amenityService.setHotelAmenities(req));
    }
}
