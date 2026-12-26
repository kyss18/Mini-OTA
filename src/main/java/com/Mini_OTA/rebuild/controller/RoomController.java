package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.request.Rooms.ReqBulkRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqRoomStatusDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUnavailableRangesDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDetailDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomPaginate;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomUnavailableRange;
import com.Mini_OTA.rebuild.service.crud.RoomCrud;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class RoomController {
    private final RoomCrud roomService;
    public RoomController(RoomCrud roomService) {
        this.roomService = roomService;
    }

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
        this.roomService.delete(id, cascade);
        return ResponseEntity.ok().build();
    }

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

    @GetMapping("/v1/rooms/me")
    @ApiMessage("Get all room from User")
    public List<ResRoomDTO> get_all_room_by_user() {
        return this.roomService.show_available_room();
    }

    @GetMapping("/v1/rooms/{id}")
    @ApiMessage("Fetch id Room")
    public ResponseEntity<ResRoomDetailDTO> fetch_room(@PathVariable("id") Long id) throws Exception {
        return ResponseEntity.ok(this.roomService.findById(id));
    }

    @GetMapping("/v1/hotel/{id_hotel}/rooms")
    @ApiMessage("Get all rooms from a hotel")
    public ResponseEntity<ResRoomPaginate> get_all_room_from_hotel(@PathVariable("id_hotel") Long idHotel,
                                                                   Pageable pageable) {
        return ResponseEntity.ok(this.roomService.get_rooms_from_hotel(idHotel, pageable));
    }

    @PostMapping("/v1/rooms/unavailable-ranges")
    @ApiMessage("Get unavailable ranges for rooms")
    public ResponseEntity<List<ResRoomUnavailableRange>> get_unavailable_ranges(
            @Valid @RequestBody ReqUnavailableRangesDTO reqUnavailableRangesDTO) {
        return ResponseEntity.ok(this.roomService.get_unavailable_ranges(reqUnavailableRangesDTO));
    }
}
