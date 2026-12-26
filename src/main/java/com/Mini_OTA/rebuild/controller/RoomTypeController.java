package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.request.RoomType.ReqRoomTypeDTO;
import com.Mini_OTA.rebuild.domain.response.RoomType.ResRoomTypeDTO;
import com.Mini_OTA.rebuild.service.crud.RoomTypeCrud;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class RoomTypeController {
    private final RoomTypeCrud roomTypeService;

    public RoomTypeController(RoomTypeCrud roomTypeService) {
        this.roomTypeService = roomTypeService;
    }

    @PostMapping("/manager/room-types")
    @PreAuthorize("hasAuthority('ROOM_TYPE_CREATE')")
    @ApiMessage("Create a room type")
    public ResponseEntity<ResRoomTypeDTO> create(@Valid @RequestBody ReqRoomTypeDTO req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.roomTypeService.create(req));
    }

    @PutMapping("/manager/room-types/{id}")
    @PreAuthorize("hasAuthority('ROOM_TYPE_UPDATE')")
    @ApiMessage("Update a room type")
    public ResponseEntity<ResRoomTypeDTO> update(@PathVariable("id") Long id, @Valid @RequestBody ReqRoomTypeDTO req) {
        return ResponseEntity.ok(this.roomTypeService.update(id, req));
    }

    @DeleteMapping("/manager/room-types/{id}")
    @PreAuthorize("hasAuthority('ROOM_TYPE_DELETE')")
    @ApiMessage("Delete a room type")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        this.roomTypeService.delete(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/manager/room-types")
    @ApiMessage("Get room types of my hotel")
    public ResponseEntity<List<ResRoomTypeDTO>> getMine() {
        return ResponseEntity.ok(this.roomTypeService.getMine());
    }

    @GetMapping("/manager/room-types/{id}")
    @ApiMessage("Get a room type of my hotel")
    public ResponseEntity<ResRoomTypeDTO> getMineById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(this.roomTypeService.findById(id));
    }

    @GetMapping("/v1/hotels/{id}/room-types")
    @ApiMessage("Get room types of a hotel")
    public ResponseEntity<List<ResRoomTypeDTO>> getByHotel(
            @PathVariable("id") Long hotelId,
            @RequestParam(value = "checkIn", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam(value = "checkOut", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        return ResponseEntity.ok(this.roomTypeService.getByHotel(hotelId, checkIn, checkOut));
    }

    @GetMapping("/v1/room-types/{id}")
    @ApiMessage("Get a room type")
    public ResponseEntity<ResRoomTypeDTO> getDetail(
            @PathVariable("id") Long id,
            @RequestParam(value = "checkIn", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam(value = "checkOut", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        return ResponseEntity.ok(this.roomTypeService.getDetail(id, checkIn, checkOut));
    }
}
