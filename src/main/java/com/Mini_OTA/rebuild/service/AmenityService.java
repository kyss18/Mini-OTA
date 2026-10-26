package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqCreateAmenityDTO;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqUpdateAmenityDTO;
import com.Mini_OTA.rebuild.repository.AmenityRepository;
import org.springframework.stereotype.Service;

import java.security.Provider;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class AmenityService {
    private final AmenityRepository amenityRepository;

    public AmenityService(AmenityRepository amenityRepository) {
        this.amenityRepository = amenityRepository;
    }
    public List<Amenities> get_all(){
        return this.amenityRepository.findAll();
    }
    public Amenities create(ReqCreateAmenityDTO reqCreateAmenityDTO) throws ExceptMessage {
        String nameDTO=reqCreateAmenityDTO.getName();
        String iconDTO=reqCreateAmenityDTO.getIcon();
        Boolean check_exist=this.amenityRepository.existsByNameAndIcon(nameDTO,iconDTO);
        if (check_exist){
            throw new ExceptMessage("Amenity already exists");
        }
        Amenities amenities=new Amenities();
        amenities.setName(nameDTO);
        amenities.setIcon(iconDTO);
        return this.amenityRepository.save(amenities);
    }

    public List<Amenities> create(List<ReqCreateAmenityDTO> reqCreateAmenityDTO) throws ExceptMessage {
        List<Amenities> listAmenities=new ArrayList<>();
        reqCreateAmenityDTO.forEach(amenity -> {
            String nameDTO=amenity.getName();
            String iconDTO=amenity.getIcon();
            Boolean check_exist=this.amenityRepository.existsByNameAndIcon(nameDTO,iconDTO);
            if (!check_exist){
                Amenities amenities=new Amenities();
                amenities.setName(nameDTO);
                amenities.setIcon(iconDTO);
                Amenities amenities1=this.amenityRepository.save(amenities);
                listAmenities.add(amenities1);
            }
        });
        return listAmenities;
    }
    // Trả về các loại phòng vừa bị gỡ tiện nghi này.
    public List<RoomType> delete(Long id) throws ExceptMessage {
        Amenities amenities = this.amenityRepository
                .findDetail(id)
                .orElseThrow(() -> new ExceptMessage("Amenity not exist"));
        List<RoomType> isDeleteded=new ArrayList<>();
        List<RoomType> listRoomType=amenities.getRoomTypes();
        listRoomType.forEach(roomType -> {
            roomType.getAmenities().remove(amenities);
            isDeleteded.add(roomType);
        });
        this.amenityRepository.delete(amenities);
            return isDeleteded;

        //this.amenityRepository.deleteById(id);
    }
    public Amenities update(ReqUpdateAmenityDTO reqUpdateAmenityDTO) throws ExceptMessage{
        Optional<Amenities> optionalAmenities=this.amenityRepository.findById(reqUpdateAmenityDTO.getId());
        if (optionalAmenities.isEmpty()){
            throw new ExceptMessage("Amenity not exist");
        }

        String nameDTO=reqUpdateAmenityDTO.getName();
        String iconDTO=reqUpdateAmenityDTO.getIcon();
        Boolean check_exist=this.amenityRepository.existsByNameAndIcon(nameDTO,iconDTO);
        if (check_exist){
            throw new ExceptMessage("Amenity already exists");
        }

        Amenities amenities=optionalAmenities.get();
        amenities.setName(nameDTO);
        amenities.setIcon(iconDTO);
        return this.amenityRepository.save(amenities);
    }
}
