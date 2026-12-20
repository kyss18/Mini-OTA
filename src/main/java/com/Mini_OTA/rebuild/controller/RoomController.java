package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.request.Rooms.ReqBulkRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqRoomStatusDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUnavailableRangesDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDetailDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomPaginate;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomUnavailableRange;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Phòng vật lý (docs/modules/Room/RemakeRelationshipApi.md mục 2).
//  - /api/manager/rooms/**: manager quản lý phòng của CHÍNH hotel mình; hotel
//    của phòng luôn = roomType.hotel, không nhận hotelId từ request.
//  - /api/v1/rooms/{id}, /api/v1/hotel/{id}/rooms, /api/v1/rooms/unavailable-ranges: công khai.
@RestController
@RequestMapping("/api")
public class RoomController {
    private final RoomService roomService;
    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    // ===================== Manager =====================

    @PostMapping("/manager/rooms")
    @PreAuthorize("hasAuthority('ROOM_CREATE')")
    @ApiMessage("Create room")
    public ResponseEntity<ResRoomDTO> create(@Valid @RequestBody ReqRoomDTO req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.roomService.create(req));
    }

    @PostMapping("/manager/rooms/bulk")
    @PreAuthorize("hasAuthority('ROOM_CREATE')")
    @ApiMessage("Create rooms in bulk")
    public ResponseEntity<List<ResRoomDTO>> createBulk(@Valid @RequestBody ReqBulkRoomDTO req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.roomService.createBulk(req));
    }

    @PutMapping("/manager/rooms/{id}")
    @PreAuthorize("hasAnyAuthority('ROOM_UPDATE_OWN', 'ROOM_UPDATE_ALL')")
    @ApiMessage("Update a room")
    public ResponseEntity<ResRoomDTO> update(@PathVariable("id") Long id, @Valid @RequestBody ReqRoomDTO req) {
        return ResponseEntity.ok(this.roomService.update(id, req));
    }

    @PatchMapping("/manager/rooms/{id}/status")
    @PreAuthorize("hasAnyAuthority('ROOM_UPDATE_OWN', 'ROOM_UPDATE_ALL')")
    @ApiMessage("Update room status")
    public ResponseEntity<ResRoomDTO> updateStatus(@PathVariable("id") Long id, @Valid @RequestBody ReqRoomStatusDTO req) {
        return ResponseEntity.ok(this.roomService.updateStatus(id, req));
    }

    @DeleteMapping("/manager/rooms/{id}")
    @PreAuthorize("hasAnyAuthority('ROOM_DELETE_OWN', 'ROOM_DELETE_ALL')")
    @ApiMessage("Delete a room")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id,
                                       @RequestParam(defaultValue = "false") boolean cascade) {
        // cascade=false + panorama của phòng đang được hotspot ngoài phòng trỏ tới -> 409
        // kèm danh sách; cascade=true -> xoá luôn. Xem RoomService.delete.
        this.roomService.delete(id, cascade);
        return ResponseEntity.ok().build();
    }

    // Chỉ cần đăng nhập + thuộc 1 hotel (403 nếu không) — giống GET /rooms/me.
    @GetMapping("/manager/rooms")
    @ApiMessage("Get rooms of my hotel")
    public ResponseEntity<List<ResRoomDTO>> getMine(@RequestParam(value = "roomTypeId", required = false) Long roomTypeId) {
        return ResponseEntity.ok(this.roomService.getMine(roomTypeId));
    }

    @GetMapping("/manager/rooms/{id}")
    @ApiMessage("Get a room of my hotel")
    public ResponseEntity<ResRoomDTO> getMineById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(this.roomService.getMineById(id));
    }

    // JWT only, no permission needed: rooms of the caller's own hotel (User.hotel),
    // 403 if they have none. See SecurityConfig for the authenticated() rule.
    @GetMapping("/v1/rooms/me")
    @ApiMessage("Get all room from User")
    public List<ResRoomDTO> get_all_room_by_user() {
        return this.roomService.show_available_room();
    }

    // ===================== Public =====================

    // Public — xem SecurityConfig.PUBLIC_GET_ENDPOINTS
    @GetMapping("/v1/rooms/{id}")
    @ApiMessage("Fetch id Room")
    public ResponseEntity<ResRoomDetailDTO> fetch_room(@PathVariable("id") Long id) throws Exception {
        return ResponseEntity.ok(this.roomService.fetch_id(id));
    }

    // Public — có token thì mỗi phòng kèm cờ wishlisted, không token thì wishlisted = false.
    @GetMapping("/v1/hotel/{id_hotel}/rooms")
    @ApiMessage("Get all rooms from a hotel")
    public ResponseEntity<ResRoomPaginate> get_all_room_from_hotel(@PathVariable("id_hotel") Long idHotel,
                                                                   Pageable pageable) {
        return ResponseEntity.ok(this.roomService.get_rooms_from_hotel(idHotel, pageable));
    }

    // Public — khách vãng lai cũng cần check phòng trống trước khi đặt
    // (xem SecurityConfig.PUBLIC_POST_ENDPOINTS).
    @PostMapping("/v1/rooms/unavailable-ranges")
    @ApiMessage("Get unavailable ranges for rooms")
    public ResponseEntity<List<ResRoomUnavailableRange>> get_unavailable_ranges(
            @Valid @RequestBody ReqUnavailableRangesDTO reqUnavailableRangesDTO) {
        return ResponseEntity.ok(this.roomService.get_unavailable_ranges(reqUnavailableRangesDTO));
    }
}
