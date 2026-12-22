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

// Tiện nghi (scope HOTEL | ROOM). CRUD chỉ ADMIN (permission AMENITY_*, owner
// không còn được cấp). Manager chỉ gán tiện nghi HOTEL cho hotel của mình qua
// PUT /api/manager/hotel/amenities.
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
    // Public — cần hiển thị danh sách tiện nghi lúc render trang chi tiết
    // cho khách chưa đăng nhập (xem SecurityConfig.PUBLIC_GET_ENDPOINTS).
    // ?scope=HOTEL|ROOM để lọc, bỏ trống = tất cả.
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
    // Trả về id các loại phòng / hotel vừa bị gỡ tiện nghi này.
    @DeleteMapping("/v1/amenity/{id}")
    @PreAuthorize("hasAuthority('AMENITY_DELETE')")
    @ApiMessage("Delete a amenity")
    public ResponseEntity<Map<String, List<Long>>> delete(@PathVariable("id") Long id) throws ExceptMessage{
        return ResponseEntity.ok(this.amenityService.deleteAndDetach(id));
    }
    // No @Valid on purpose: blank / duplicate / existing items are skipped by the
    // service (AmenityService.create(List)), not rejected with 400.
    @PostMapping("/v1/amenity_list")
    @PreAuthorize("hasAuthority('AMENITY_CREATE')")
    @ApiMessage("Create a amenity")
    public ResponseEntity<List<Amenities>> create_list(@RequestBody List<ReqCreateAmenityDTO> reqCreateAmenityDTO) throws ExceptMessage{
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(this.amenityService.create(reqCreateAmenityDTO));
    }

    // Manager gán tiện nghi HOTEL cho hotel của mình (thay toàn bộ).
    @PutMapping("/manager/hotel/amenities")
    @PreAuthorize("hasAnyAuthority('HOTEL_UPDATE_OWN', 'HOTEL_UPDATE_ALL')")
    @ApiMessage("Set amenities of my hotel")
    public ResponseEntity<List<ResAmenityDTO>> setHotelAmenities(@Valid @RequestBody ReqHotelAmenitiesDTO req) {
        return ResponseEntity.ok(this.amenityService.setHotelAmenities(req));
    }
}
