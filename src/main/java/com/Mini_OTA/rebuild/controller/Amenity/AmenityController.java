package com.Mini_OTA.rebuild.controller.Amenity;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqCreateAmenityDTO;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqUpdateAmenityDTO;
import com.Mini_OTA.rebuild.service.AmenityService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class AmenityController {
    private final AmenityService amenityService;

    public AmenityController(AmenityService amenityService) {
        this.amenityService = amenityService;
    }
    @PostMapping("/amenity")
    @PreAuthorize("hasAuthority('AMENITY_CREATE')")
    @ResponseBody
    @ApiMessage("Create a amenity")
    public ResponseEntity<Amenities> create(@Valid @RequestBody ReqCreateAmenityDTO reqCreateAmenityDTO) throws ExceptMessage{
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(this.amenityService.create(reqCreateAmenityDTO));
    }
    // Public — cần hiển thị danh sách tiện nghi lúc render trang chi tiết
    // phòng cho khách chưa đăng nhập (xem SecurityConfig.PUBLIC_GET_ENDPOINTS)
    @GetMapping("/amenity")
    @ResponseBody
    @ApiMessage("Get amenities")
    public ResponseEntity<List<Amenities>> get() {
        return ResponseEntity.ok(this.amenityService.get_all());
    }
    @PutMapping("/amenity")
    @PreAuthorize("hasAuthority('AMENITY_UPDATE')")
    @ResponseBody
    @ApiMessage("Update a amenity")
    public ResponseEntity<Amenities> update(@Valid @RequestBody ReqUpdateAmenityDTO reqUpdateAmenityDTO) throws ExceptMessage{
        return ResponseEntity.ok(this.amenityService.update(reqUpdateAmenityDTO));
    }
    @DeleteMapping("/amenity/{id}")
    @PreAuthorize("hasAuthority('AMENITY_DELETE')")
    @ResponseBody
    @ApiMessage("Delete a amenity")
    public ResponseEntity<List<RoomType>> create(@PathVariable("id") Long id) throws ExceptMessage{

        return ResponseEntity.ok(this.amenityService.delete(id));
    }
    @PostMapping("/amenity_list")
    @PreAuthorize("hasAuthority('AMENITY_CREATE')")
    @ResponseBody
    @ApiMessage("Create a amenity")
    public ResponseEntity<List<Amenities>> create_list(@Valid @RequestBody List<ReqCreateAmenityDTO> reqCreateAmenityDTO) throws ExceptMessage{
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(this.amenityService.create(reqCreateAmenityDTO));
    }
}
