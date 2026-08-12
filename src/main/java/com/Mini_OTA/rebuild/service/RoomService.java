package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqCreateRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUpdateRoomDTO;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import jakarta.transaction.Transactional;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class RoomService {
    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    private final FileService fileService;
    private final RoomImageService roomImageService;
    private final RoomTypeRepository roomTypeRepository;
    public RoomService(RoomRepository roomRepository, HotelRepository hotelRepository, FileService fileService, RoomImageService roomImageService, RoomTypeRepository roomTypeRepository) {
        this.roomRepository = roomRepository;
        this.hotelRepository = hotelRepository;
        this.fileService = fileService;
        this.roomImageService = roomImageService;
        this.roomTypeRepository = roomTypeRepository;
    }

    public Room create_room(ReqCreateRoomDTO reqCreateRoomDTO)throws ExceptionMessageArrayList {
        Optional<Hotel> optionalHotel = this.hotelRepository.findById(reqCreateRoomDTO.getHotelId());
        Optional<RoomType> optionalRoomType = this.roomTypeRepository.findById(reqCreateRoomDTO.getRoomTypeId());
        List<String> error= new ArrayList<>();
        if (optionalHotel.isEmpty()) {
            error.add("Hotel not found");
        }
        if (optionalRoomType.isEmpty()) {
            error.add("Room type not found");
        }
        if (!error.isEmpty()) {
            throw new ExceptionMessageArrayList(error);
        }
        Room room = new Room();

        room.setName(reqCreateRoomDTO.getName());
        room.setPrice(reqCreateRoomDTO.getPrice());
        room.setHotel(optionalHotel.get());
        room.setRoomType(optionalRoomType.get());
        room.setCapacity(reqCreateRoomDTO.getCapacity());
        room.setThumbnail(reqCreateRoomDTO.getThumbnail());
        room.setAllowSmoking(reqCreateRoomDTO.getAllowSmoking());
        room.setAllowPets(reqCreateRoomDTO.getAllowPets());
        room.setCancellationPolicy(reqCreateRoomDTO.getCancellationPolicy());
        room.setDescription(reqCreateRoomDTO.getDescription());
        Room created= this.roomRepository.save(room);
        //this.fileService.upload_room_ThumbImg(file,
               // optionalHotel.get().getId(), created.getId());
        return created;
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
           // this.fileService.delete_room(room.getHotel().getId(),room.getId());
        }
        else {
            throw new ExceptMessage("This room is not exist");
        }

    }
    public Room update_room(ReqUpdateRoomDTO reqUpdateRoomDTO) throws Exception {
        Optional<Room> optionalRoom=this.roomRepository.findById(reqUpdateRoomDTO.getRoomId());
        if (optionalRoom.isPresent()){
            Room room=optionalRoom.get();
            Long roomId=reqUpdateRoomDTO.getRoomId();
            Long hotelId=room.getHotel().getId();
            if (reqUpdateRoomDTO.getThumbnail()!=null){
                room.setThumbnail(reqUpdateRoomDTO.getThumbnail());
            }
            room.setName(reqUpdateRoomDTO.getName());
            room.setPrice(reqUpdateRoomDTO.getPrice());
            room.setCapacity(reqUpdateRoomDTO.getCapacity());
            room.setAllowSmoking(reqUpdateRoomDTO.getAllowSmoking());
            room.setAllowPets(reqUpdateRoomDTO.getAllowPets());
            room.setCancellationPolicy(reqUpdateRoomDTO.getCancellationPolicy());
            room.setDescription(reqUpdateRoomDTO.getDescription());
            return this.roomRepository.save(room);

        }
        else {
            throw new ExceptMessage("This room is not exist");
        }

    }

}
