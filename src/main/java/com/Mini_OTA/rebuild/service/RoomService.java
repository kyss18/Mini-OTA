package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqCreateRoomDTO;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class RoomService {
    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    private final FileService fileService;
    public RoomService(RoomRepository roomRepository, HotelRepository hotelRepository, FileService fileService) {
        this.roomRepository = roomRepository;
        this.hotelRepository = hotelRepository;
        this.fileService = fileService;
    }

    public Room create_room(ReqCreateRoomDTO reqCreateRoomDTO)throws Exception {
        Optional<Hotel> optionalHotel = this.hotelRepository.findById(reqCreateRoomDTO.getHotelId());
        if (optionalHotel.isEmpty()) {
            throw new ExceptMessage("Hotel not found");
        }
        Room room = new Room();

        room.setName(reqCreateRoomDTO.getName());
        room.setPrice(reqCreateRoomDTO.getPrice());
        room.setHotel(optionalHotel.get());
        room.setCapacity(reqCreateRoomDTO.getCapacity());

        room.setAllowSmoking(reqCreateRoomDTO.getAllowSmoking());
        room.setAllowPets(reqCreateRoomDTO.getAllowPets());
        room.setCancellationPolicy(reqCreateRoomDTO.getCancellationPolicy());
        room.setDescription(reqCreateRoomDTO.getDescription());
        Room created= this.roomRepository.save(room);
        this.fileService.upload_room_ThumbImg(reqCreateRoomDTO.getThumbnail(),
                optionalHotel.get().getId(), created.getId());
        created.setThumbnail("/api/v1/rooms/"+created.getId()+"/thumbnail");
        return this.roomRepository.save(created);
    }
    public ResponseEntity<Resource> get_thumbnail(Long id) throws ExceptMessage {
        Optional<Room> optionalRoom = this.roomRepository.findById(id);
        if (optionalRoom.isEmpty()){
            throw new ExceptMessage("This room is not exist");
        }
        return this.fileService.get_RoomImg_Thumbnail(optionalRoom.get().getHotel().getId(),id);
    }
    public Room fetch_id(Long id) throws ExceptMessage{
        Optional<Room> optionalRoom=this.roomRepository.findById(id);
        if (optionalRoom.isPresent()){
            return optionalRoom.get();
        }
        else {
            throw new ExceptMessage("This room is not exist");
        }
    }
}
