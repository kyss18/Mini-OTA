package com.Mini_OTA.rebuild.controller.Rooms;

import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqRoomTypeDTO;
import com.Mini_OTA.rebuild.service.RoomTypeService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Loại phòng theo từng khách sạn (wen-go/docs/ROOM_TYPE_API.md). 2 GET công khai
// (SecurityConfig.PUBLIC_GET_ENDPOINTS); tạo/sửa/xoá cần quyền + đúng khách sạn
// của người gọi (kiểm ở RoomTypeService).
@RestController
@RequestMapping("/api/v1")
public class RoomTypeController {
    private final RoomTypeService roomTypeService;

    public RoomTypeController(RoomTypeService roomTypeService) {
        this.roomTypeService = roomTypeService;
    }

    @GetMapping("/hotels/{hotelId}/room-types")
    @ApiMessage("Get room types of a hotel")
    public ResponseEntity<List<RoomType>> listByHotel(@PathVariable("hotelId") Long hotelId) {
        return ResponseEntity.ok(this.roomTypeService.listByHotel(hotelId));
    }

    @GetMapping("/room-types/{id}")
    @ApiMessage("Get a room type")
    public ResponseEntity<RoomType> fetch_id(@PathVariable("id") Long id) {
        return ResponseEntity.ok(this.roomTypeService.fetch_id(id));
    }

    @PostMapping("/hotels/{hotelId}/room-types")
    @PreAuthorize("hasAuthority('ROOM_TYPE_CREATE')")
    @ApiMessage("Create a room type")
    public ResponseEntity<RoomType> create(@PathVariable("hotelId") Long hotelId,
                                           @Valid @RequestBody ReqRoomTypeDTO req) throws Exception {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.roomTypeService.create(hotelId, req));
    }

    @PutMapping("/room-types/{id}")
    @PreAuthorize("hasAuthority('ROOM_TYPE_UPDATE')")
    @ApiMessage("Update a room type")
    public ResponseEntity<RoomType> update(@PathVariable("id") Long id,
                                           @Valid @RequestBody ReqRoomTypeDTO req) {
        return ResponseEntity.ok(this.roomTypeService.update(id, req));
    }

    @DeleteMapping("/room-types/{id}")
    @PreAuthorize("hasAuthority('ROOM_TYPE_DELETE')")
    @ApiMessage("Delete a room type")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        this.roomTypeService.delete(id);
        return ResponseEntity.ok().build();
    }
}
