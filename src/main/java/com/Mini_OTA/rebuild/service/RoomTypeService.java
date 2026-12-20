package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqCreateRoomType;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUpdateRoomTypeDTO;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class RoomTypeService {
    private final RoomTypeRepository roomTypeRepository;

    public RoomTypeService(RoomTypeRepository roomTypeRepository) {
        this.roomTypeRepository = roomTypeRepository;
    }
    public RoomType fetch_id(Long id) throws ExceptMessage{
        Optional<RoomType> optionalRoomType=this.roomTypeRepository.findById(id);
        if (optionalRoomType.isPresent()){
            return optionalRoomType.get();
        }
        else {
            throw new ExceptMessage("This room type is not exist");
        }
    }
    public RoomType create(ReqCreateRoomType roomType){
        RoomType roomType1=new RoomType();
        roomType1.setRoomTypeName(roomType.getRoomTypeName());
        return this.roomTypeRepository.save(roomType1);
    }
    public void delete(Long id) throws ExceptMessage{
        Optional<RoomType> optionalRoomType=this.roomTypeRepository.findById(id);
        if (optionalRoomType.isPresent()){
            this.roomTypeRepository.deleteById(id);
        }
        else {
            throw new ExceptMessage("This room type is not exist");
        }
    }
    public RoomType update(ReqUpdateRoomTypeDTO reqUpdateRoomTypeDTO) throws ExceptMessage{
        Optional<RoomType> optionalRoomType=this.roomTypeRepository.findById(reqUpdateRoomTypeDTO.getRoomTypeId());
        if (optionalRoomType.isPresent()){
            RoomType roomType=optionalRoomType.get();
            if (roomType.getRoomTypeName()!=reqUpdateRoomTypeDTO.getRoomTypeName()) {
                roomType.setRoomTypeName(reqUpdateRoomTypeDTO.getRoomTypeName());
                return this.roomTypeRepository.save(roomType);
            }
            else {
                throw new ExceptMessage("This room type is already exist");
            }
        }
        else {
            throw new ExceptMessage("This room type is not exist");
        }
    }
}
