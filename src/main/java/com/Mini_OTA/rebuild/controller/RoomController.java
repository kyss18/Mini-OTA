package com.Mini_OTA.rebuild.controller;

import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqDelRoomAmenityDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqCreateRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUnavailableRangesDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUpdateRoomDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDTo;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomPaginate;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomUnavailableRange;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import com.google.api.client.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
public class RoomController {
    private final RoomService roomService;
    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PostMapping("/rooms")
    @PreAuthorize("hasAuthority('ROOM_CREATE')")
    @ResponseBody
    @ApiMessage("Create room")
    public ResponseEntity<Room> create(@Valid @RequestBody ReqCreateRoomDTO reqCreateRoomDTO) throws ExceptionMessageArrayList {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.roomService.create_room(reqCreateRoomDTO));
    }
//    @GetMapping("/rooms/{id}/thumbnail")
//    @ResponseBody
//    @ApiMessage("Get thumbnal of a room")
//    public ResponseEntity<Resource> getThumbnail(@PathVariable("id") Long id) throws Exception {
//        return this.roomService.get_thumbnail(id);
//    }
    // Public — cùng lý do ở HotelController.getById (xem SecurityConfig.PUBLIC_GET_ENDPOINTS)
    @GetMapping("/rooms/{id}")
    @ResponseBody
    @ApiMessage("Fetch id Room")
    public ResponseEntity<ResRoomDTo> fetch_room(@PathVariable("id") Long id) throws Exception {
        return ResponseEntity.ok(this.roomService.fetch_id(id));
    }
    // Public — cùng lý do fetch_room / HotelController.getById
    // (xem SecurityConfig.PUBLIC_GET_ENDPOINTS). Có token thì mỗi phòng kèm cờ
    // wishlisted, không token thì wishlisted = false.
    @GetMapping("/hotel/{id_hotel}/rooms")
    @ResponseBody
    @ApiMessage("Get all rooms from a hotel")
    public ResponseEntity<ResRoomPaginate> get_all_room_from_hotel(@PathVariable("id_hotel") Long idHotel,
                                                                   Pageable pageable) throws Exception {
        return ResponseEntity.ok(this.roomService.get_rooms_from_hotel(idHotel, pageable));
    }
    @DeleteMapping("/rooms/{id}")
    @PreAuthorize("hasAnyAuthority('ROOM_DELETE_OWN', 'ROOM_DELETE_ALL')")
    @ResponseBody
    @ApiMessage("Delete a room")
    public ResponseEntity<Void> delete_room(@PathVariable("id") Long id,
                                            @RequestParam(defaultValue = "false") boolean cascade) throws Exception {
        // cascade=false + panorama của phòng đang được hotspot ngoài phòng trỏ tới -> 409
        // kèm danh sách; cascade=true -> xoá luôn. Xem RoomService.delete_room.
        this.roomService.delete_room(id, cascade);
        return ResponseEntity.ok().build();
    }
    @PutMapping("/rooms")
    @PreAuthorize("hasAnyAuthority('ROOM_UPDATE_OWN', 'ROOM_UPDATE_ALL')")
    @ResponseBody
    @ApiMessage("Update a room")
    public Room  update_room(@Valid @RequestBody ReqUpdateRoomDTO reqUpdateRoomDTO) throws Exception {
        return  this.roomService.update_room(reqUpdateRoomDTO);
    }
    @DeleteMapping("/relationships")
    @PreAuthorize("hasAnyAuthority('ROOM_UPDATE_OWN', 'ROOM_UPDATE_ALL')")
    @ResponseBody
    @ApiMessage("Delete room_amenities")
    public ResponseEntity<Room> delete_relationship_room(@Valid @RequestBody ReqDelRoomAmenityDTO reqDelRoomAmenityDTO)throws ExceptMessage{
        return ResponseEntity.ok(this.roomService.delete_relationship_room((reqDelRoomAmenityDTO)));
    }
    // JWT only, no permission needed: rooms of the caller's own hotel (User.hotel),
    // 403 if they have none. See SecurityConfig for the authenticated() rule.
    @GetMapping("/rooms/me")
    @ResponseBody
    @ApiMessage("Get all room from User")
    public List<Room> get_all_room_by_user() throws Exception {
        return this.roomService.show_available_room();
    }

    // Public — khách vãng lai cũng cần check phòng trống trước khi đặt
    // (xem SecurityConfig.PUBLIC_POST_ENDPOINTS).
    @PostMapping("/rooms/unavailable-ranges")
    @ResponseBody
    @ApiMessage("Get unavailable ranges for rooms")
    public ResponseEntity<List<ResRoomUnavailableRange>> get_unavailable_ranges(
            @Valid @RequestBody ReqUnavailableRangesDTO reqUnavailableRangesDTO) throws Exception {
        return ResponseEntity.ok(this.roomService.get_unavailable_ranges(reqUnavailableRangesDTO));
    }
}
