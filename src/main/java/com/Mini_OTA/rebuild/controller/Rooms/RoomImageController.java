package com.Mini_OTA.rebuild.controller.Rooms;

import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomImage;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqCreateImageDTO;
import com.Mini_OTA.rebuild.service.RoomImageService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class RoomImageController {
    private final RoomImageService roomImageService;
    public RoomImageController(RoomImageService roomImageService) {
        this.roomImageService = roomImageService;
    }
    @PostMapping("/room_img")
    @PreAuthorize("hasAuthority('ROOM_IMAGE_CREATE')")
    @ResponseBody
    @ApiMessage("Create a img")
    public ResponseEntity<RoomImage> room_img(@Valid @RequestBody ReqCreateImageDTO reqCreateImageDTO) throws Exception {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.roomImageService.upload_room_image(reqCreateImageDTO));
    }
//    @GetMapping("/rooms/{room_id}/image/{image_id}")
//    @ResponseBody
//    @ApiMessage("Get Room_IMG ")
//    public ResponseEntity<Resource> getRoomImg(@PathVariable("room_id") Long room_id, @PathVariable("image_id") Long image_id) throws Exception {
//    return this.roomImageService.get_RoomImg(room_id,image_id);
//    }
//    @GetMapping("/room_img/{id}")
//    @ResponseBody
//    @ApiMessage("Get Img")
//    public ResponseEntity<Resource> fetchRoomImg(@PathVariable("id") Long id) throws Exception {
//        return this.roomImageService.get_RoomImg_id(id);
//    }
    @DeleteMapping("/room_img/{id}")
    @PreAuthorize("hasAuthority('ROOM_IMAGE_DELETE')")
    @ResponseBody
    @ApiMessage("Get Room_IMG ")
    public ResponseEntity<Void> deleteRoomImg(@PathVariable("id") Long image_id) throws Exception {
        this.roomImageService.delete_room_image(image_id);
        return ResponseEntity.ok().build();
    }
}
