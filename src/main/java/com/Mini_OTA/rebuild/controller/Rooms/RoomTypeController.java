package com.Mini_OTA.rebuild.controller.Rooms;

import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqCreateRoomType;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUpdateRoomTypeDTO;
import com.Mini_OTA.rebuild.service.RoomTypeService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class RoomTypeController {
    private final RoomTypeService roomTypeService;
    public RoomTypeController(RoomTypeService roomTypeService) {
        this.roomTypeService = roomTypeService;
    }
    @GetMapping("/roomtype/{id}")
    @ResponseBody
    @ApiMessage("Get a typeRoom")
    public ResponseEntity<RoomType> fetch_id(@PathVariable("id") Long id) throws Exception {
        return ResponseEntity.ok(this.roomTypeService.fetch_id(id));
    }
    @PostMapping("/roomtype")
    @ResponseBody
    @ApiMessage("Create a typeRoom")
    public ResponseEntity<RoomType> create(@Valid  @RequestBody ReqCreateRoomType reqCreateRoomType) throws Exception {
        return ResponseEntity.ok(this.roomTypeService.create(reqCreateRoomType));
    }
    @PutMapping("/roomtype")
    @ResponseBody
    @ApiMessage("Update a typeRoom")
    public ResponseEntity<RoomType> update(@Valid @RequestBody ReqUpdateRoomTypeDTO reqUpdateRoomTypeDTO) throws Exception {
        return ResponseEntity.ok(this.roomTypeService.update(reqUpdateRoomTypeDTO));
    }
    @DeleteMapping("/roomtype/{id}")
    @ResponseBody
    @ApiMessage("Delete a typeRoom")
    public ResponseEntity<RoomType> delete(@PathVariable("id") Long id) throws Exception {
        this.roomTypeService.delete(id);
        return ResponseEntity.ok().build();
    }
}
