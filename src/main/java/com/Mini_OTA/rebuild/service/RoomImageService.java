package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomImage;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqCreateImageDTO;
import com.Mini_OTA.rebuild.repository.RoomImagesRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import jakarta.transaction.Transactional;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Service
public class RoomImageService {
    private final FileService fileService;
    private final RoomImagesRepository roomImagesRepository;
    private final RoomRepository roomRepository;
    public RoomImageService(FileService fileService, RoomImagesRepository roomImagesRepository, RoomRepository roomRepository) {
        this.fileService = fileService;
        this.roomImagesRepository = roomImagesRepository;
        this.roomRepository = roomRepository;
    }
    public RoomImage upload_room_image(ReqCreateImageDTO reqCreateImageDTO)throws Exception{
        Optional<Room> optionalRoom=this.roomRepository.findById(reqCreateImageDTO.getRoomId());
        if (optionalRoom.isEmpty()){
            throw new ExceptMessage("Room not found");
        }
        RoomImage roomImage=new RoomImage();
        roomImage.setRoom(optionalRoom.get());
        roomImage.setImage(reqCreateImageDTO.getImage());




            return this.roomImagesRepository.save(roomImage);

    }
    @Transactional
    public void delete_room_image(Long roomId,Long imageId) throws Exception{
        Optional<Room> optionalRoom=this.roomRepository.findById(roomId);
        Room room=optionalRoom.orElse(null);
        if (room==null){
            throw new ExceptMessage("Room not found");
        }
        RoomImage roomImage =this.roomImagesRepository.findById(imageId).orElseThrow(
                ()->new ExceptMessage("Room Image not exist"));
        this.roomImagesRepository.delete(roomImage);
        //this.fileService.delete_room_image(room.getHotel().getId(),roomId,imageId);

    }
    @Transactional
    public void delete_room_image(Long imageId) throws Exception{
        RoomImage roomImage =this.roomImagesRepository.findById(imageId).orElseThrow(
                ()->new ExceptMessage("Room Image not exist"));
        this.roomImagesRepository.delete(roomImage);
        //this.fileService.delete_room_image(room.getHotel().getId(),roomId,imageId);

    }

    public ResponseEntity<Resource> get_RoomImg(Long roomId,Long imageId) throws ExceptMessage{
        Optional<Room> optionalRoom=this.roomRepository.findById(roomId);
        Room room=optionalRoom.orElse(null);
        if (room==null){
            throw new ExceptMessage("Room not found");
        }
        RoomImage roomImage =this.roomImagesRepository.findById(imageId).orElseThrow(
                ()->new ExceptMessage("Room not exist")  );
        System.out.println(room.getHotel().getId());
        return this.fileService.get_roomImg(room.getHotel().getId(),roomId,imageId);
    }
    public ResponseEntity<Resource> get_RoomImg_id(Long imageId) throws ExceptMessage{
        Optional<RoomImage> optionalRoomImage=this.roomImagesRepository.findById(imageId);
        if (optionalRoomImage.isPresent()){
            RoomImage roomImage=optionalRoomImage.get();
            Long hotelId=roomImage.getRoom().getHotel().getId();
            Long roomId=roomImage.getRoom().getId();
            return this.fileService.get_roomImg(hotelId,roomId,imageId);
        }
        else {
            throw new ExceptMessage("This room is not exist");
        }
    }
}
