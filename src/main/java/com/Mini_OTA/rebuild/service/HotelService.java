package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.component.HotelStorage;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqCreateHotelDTO;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqUpdateHotelDTO;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelPaginate;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.ProvinceRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.WardRepository;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class HotelService {
    private final HotelRepository hotelRepository;
    private final WardRepository wardRepository;

    private final RoomRepository roomRepository;
    private final RoomService roomService;

    public HotelService(HotelRepository hotelRepository, ProvinceRepository provinceRepository,
                        HotelStorage hotelStorage, WardRepository wardRepository,
                        RoomRepository roomRepository, RoomService roomService) {
        this.hotelRepository = hotelRepository;
        this.wardRepository = wardRepository;

        this.roomRepository = roomRepository;
        this.roomService = roomService;

    }

    public Hotel create(ReqCreateHotelDTO hotelDto) throws ExceptMessage, IOException {
        Optional<Ward> ward=this.wardRepository.findById(hotelDto.getWardId());
        if (ward.isEmpty()){
            throw new ExceptMessage("Ward not found");
        }
        Province province=ward.get().getProvince();
        Hotel hotel=new Hotel();
        hotel.setName(hotelDto.getName());
        hotel.setAddress(hotelDto.getAddress()+", "+ward.get().getName()+", "+province.getName());
    hotel.setLatitude(hotelDto.getLatitude());
    hotel.setLongitude(hotelDto.getLongitude());
    hotel.setImage(hotelDto.getImage());
        hotel.setWard(ward.get());
        Hotel created= hotelRepository.save(hotel);

        //this.fileService.upload_HotelImg(multipartFile,created.getId());

        return created;
    }
//    public void update(Long id,MultipartFile multipartFile) throws ExceptMessage, IOException {
//        Optional<Hotel> hotel=this.hotelRepository.findById(id);
//        if (hotel.isEmpty()){
//            throw new ExceptMessage("Hotel not found");
//        }
////        this.fileService.delete_HotelImg(id);
////        this.fileService.upload_HotelImg(multipartFile,hotel.get().getId());
//    }
//    public ResponseEntity<Resource> getImg(Long id) throws ExceptMessage {
//        Optional<Hotel> hotel=this.hotelRepository.findById(id);
//        if (hotel.isEmpty()){
//            throw new ExceptMessage("Hotel not found");
//        }
//        return this.fileService.get_HotelImg(id);
//    }
    public ResHotelDTo getById(Long id) throws ExceptMessage{
        Optional<Hotel> hotel=this.hotelRepository.findById(id);
        if (hotel.isEmpty()){
            throw new ExceptMessage("Hotel not found");
        }
        ResHotelDTo resHotelDTo=new ResHotelDTo();
        resHotelDTo.setId(hotel.get().getId());
        resHotelDTo.setName(hotel.get().getName());
        resHotelDTo.setAddress(hotel.get().getAddress());
        resHotelDTo.setLatitude(hotel.get().getLatitude());
        resHotelDTo.setLongitude(hotel.get().getLongitude());
        resHotelDTo.setWard(hotel.get().getWard());
        resHotelDTo.setImage(hotel.get().getImage());
        resHotelDTo.setRooms(hotel.get().getRooms());
        return resHotelDTo;
    }
    public ResHotelPaginate getAll(Specification<Hotel> spec, Pageable pageable){
        int current = (pageable.getPageNumber()) + 1;
        int pageSize = pageable.getPageSize();
        Page<Hotel> page = this.hotelRepository.findAll(spec, pageable);
        ResHotelPaginate resUserPagniate=new ResHotelPaginate();
        Meta metaGet=new Meta();
        metaGet.setCurrent(current);
        metaGet.setPageSize(pageSize);
        metaGet.setTotal(page.getTotalElements());
        metaGet.setTotalPages(page.getTotalPages());
        List<ResHotelDTo> resUserList = new ArrayList<>();
        page.getContent().stream().forEach(t -> {
            ResHotelDTo resUser=new ResHotelDTo(
                    t.getId(),t.getName(),t.getAddress(),t.getImage(),t.getLatitude(),
                    t.getLongitude(),t.getWard(),t.getRooms()
            );

            resUserList.add(resUser);
        });
        resUserPagniate.setMeta(metaGet);
        resUserPagniate.setResult(resUserList);

        return resUserPagniate;

    }
    public void delete_hotel(Long id) throws IOException,ExceptMessage{
        //this.fileService.delete_HotelImg(id);
        Optional<Hotel> hotel=this.hotelRepository.findById(id);
        if (hotel.isEmpty()){
            throw new ExceptMessage("Hotel not exist");
        }
        this.hotelRepository.deleteById(id);
        //this.fileService.delete_hotel(id);
    }
    public Hotel update_hotel(ReqUpdateHotelDTO hotelDto) throws NotFound, IOException {
        Optional<Hotel> hotel=this.hotelRepository.findById(hotelDto.getId());
        Optional<Ward> ward=this.wardRepository.findById(hotelDto.getWardId());
        List<String> error=new ArrayList<>();
        if (hotel.isEmpty()){
            error.add("Hotel not exist");
        }
        if (ward.isEmpty()){
            error.add("Ward not exist");
        }
        if (!error.isEmpty()){
            throw new NotFound(error);
        }
        Hotel updated=hotel.get();
        if (hotelDto.getImage()!=null){
            updated.setImage(hotelDto.getImage());
        }
        updated.setName(hotelDto.getName());
        updated.setAddress(hotelDto.getAddress());
        updated.setLatitude(hotelDto.getLatitude());
        updated.setLongitude(hotelDto.getLongitude());
        updated.setWard(ward.get());
//        this.fileService.delete_HotelImg(hotel.get().getId());
//        this.fileService.upload_HotelImg(hotelDto.getThumbnail(),hotel.get().getId());
        return this.hotelRepository.save(updated);
    }
}
