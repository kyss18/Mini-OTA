package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomImage;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqCreateRoomDTO;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import jakarta.transaction.Transactional;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class RoomService {
    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    private final FileService fileService;
    private final RoomImageService roomImageService;
    public RoomService(RoomRepository roomRepository, HotelRepository hotelRepository, FileService fileService, RoomImageService roomImageService) {
        this.roomRepository = roomRepository;
        this.hotelRepository = hotelRepository;
        this.fileService = fileService;
        this.roomImageService = roomImageService;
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
    @Transactional
    public void delete_room(Long id) throws Exception {
        Optional<Room> optionalRoom=this.roomRepository.findById(id);
        if (optionalRoom.isPresent()){
            Room room=optionalRoom.get();
            this.roomRepository.deleteById(id);
            this.fileService.delete_room(room.getHotel().getId(),room.getId());
        }
        else {
            throw new ExceptMessage("This room is not exist");
        }
    }
}
