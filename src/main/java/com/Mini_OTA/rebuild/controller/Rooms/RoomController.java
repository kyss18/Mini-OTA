package com.Mini_OTA.rebuild.controller.Rooms;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqCreateRoomDTO;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1")
public class RoomController {
    private final RoomService roomService;
    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PostMapping("/rooms")
    @ResponseBody
    @ApiMessage("Create room")
    public ResponseEntity<Room> create(@Valid @ModelAttribute ReqCreateRoomDTO reqCreateRoomDTO) throws Exception {

        return ResponseEntity.status(HttpStatus.CREATED).body(this.roomService.create_room(reqCreateRoomDTO));
    }
    @GetMapping("/rooms/{id}/thumbnail")
    @ResponseBody
    @ApiMessage("Get thumbnal of a room")
    public ResponseEntity<Resource> getThumbnail(@PathVariable("id") Long id) throws Exception {
        return this.roomService.get_thumbnail(id);
    }
    @PostMapping("/rooms/{id}/uploads_img")
    @ResponseBody
    @ApiMessage("Upload room_images")
    public void upload_room_images(@PathVariable("id") Long id, @RequestParam("files") Resource[] files) throws Exception {

    }
    @GetMapping("/rooms/{id}")
    @ResponseBody
    @ApiMessage("Fetch id Room")
    public ResponseEntity<Room> fetch_room(@PathVariable("id") Long id) throws Exception {
        return ResponseEntity.ok(this.roomService.fetch_id(id));
    }
    @DeleteMapping("/rooms/{id}")
    @ResponseBody
    @ApiMessage("Delete a room")
    public ResponseEntity<Void> delete_room(@PathVariable("id") Long id) throws Exception {
        this.roomService.delete_room(id);
        return ResponseEntity.ok().build();
    }
}
