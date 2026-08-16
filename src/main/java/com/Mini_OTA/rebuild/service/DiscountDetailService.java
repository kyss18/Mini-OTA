package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.DiscountDetail;
import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.request.Discount.Detail.ReqDisCountRoomDTO;
import com.Mini_OTA.rebuild.repository.DiscountDetailRepository;
import com.Mini_OTA.rebuild.repository.DiscountRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class DiscountDetailService {
    private final DiscountDetailRepository discountDetailRepository;
    private final RoomRepository roomRepository;
    private final DiscountRepository discountRepository;

    public DiscountDetailService(DiscountDetailRepository discountDetailRepository,
                                 RoomRepository roomRepository,
                                 DiscountRepository discountRepository) {
        this.discountDetailRepository = discountDetailRepository;
        this.roomRepository = roomRepository;
        this.discountRepository = discountRepository;

    }
    public DiscountDetail addDiscount(ReqDisCountRoomDTO reqDisCountRoomDTO) throws ExceptionMessageArrayList {
        List<String> error=new ArrayList<>();
        Optional<Room> optionalRoom=this.roomRepository.findById(reqDisCountRoomDTO.getRoomId());
        Optional<Discounts> optionalDiscounts=this.discountRepository.findById(reqDisCountRoomDTO.getDiscountId());
        if (optionalRoom.isEmpty()){
            error.add("Room not found");
        }
        if ((optionalDiscounts.isEmpty())){
            error.add("Discount not found");
        }
        if(!error.isEmpty()){
            throw new ExceptionMessageArrayList(error);
        }
        Room room=optionalRoom.get();
        Discounts discounts=optionalDiscounts.get();
        DiscountDetail discountDetail=new DiscountDetail();
        discountDetail.setRoom(room);
        discountDetail.setDiscounts(discounts);
        return this.discountDetailRepository.save(discountDetail);
    }
    public void deleteDiscountDetail(Long discountId,Long roomId) throws ExceptionMessageArrayList{
        Optional<Discounts> optionalDiscounts=this.discountRepository.findDetail(discountId);
        Optional<Room> optionalRoom=this.roomRepository.findById(roomId);
        List<String> error=new ArrayList<>();
        if (optionalDiscounts.isEmpty()){
            error.add("Discount not found");
        }
        if (optionalRoom.isEmpty()){
            error.add("Room not found");
        }
        if (!error.isEmpty()){
            throw new ExceptionMessageArrayList(error);
        }
        Discounts discounts=optionalDiscounts.get();
        discounts.getDetails().forEach(i->{
            if (i.getRoom().getId().equals(roomId)){
                i.getRoom().setDiscountDetail(null);
                this.discountDetailRepository.delete(i);
            }
        });



    }
}
