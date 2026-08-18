package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.request.Discount.Detail.ReqDisCountRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqCreateDiscountDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqUpdateDiscountDTO;
import com.Mini_OTA.rebuild.repository.DiscountRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class DiscountService {
    private final DiscountRepository discountRepository;
    private final RoomRepository roomRepository;

    public DiscountService(DiscountRepository discountRepository, RoomRepository roomRepository) {
        this.discountRepository = discountRepository;
        this.roomRepository = roomRepository;
    }

    public Discounts create(ReqCreateDiscountDTO reqdiscount) throws ExceptMessage {
        DiscountUnit discountUnit=reqdiscount.getDiscountUnit();
        BigDecimal discountValue=reqdiscount.getDiscountValue();
        if (discountUnit.equals(DiscountUnit.PERCENT)&&
                (discountValue.compareTo(BigDecimal.ZERO) <= 0
                        || discountValue.compareTo(BigDecimal.valueOf(100)) >= 0)){
                    throw new ExceptMessage("Discount value must be between 0 and 100");
        }
        if (discountUnit.equals(DiscountUnit.FIXED_AMOUNT)){
            if (discountValue.compareTo(BigDecimal.ZERO) <= 0){
                throw new ExceptMessage("Discount value must be greater than 0");
            }
        }
        Discounts discount=new Discounts();
        discount.setDiscountValue(reqdiscount.getDiscountValue());
        discount.setUnit(reqdiscount.getDiscountUnit());
        discount.setStartDate(reqdiscount.getStartDate());
        discount.setEndDate(reqdiscount.getEndDate());
        if (!reqdiscount.getRoomIds().isEmpty()){
            List<Room> roomList=this.roomRepository.findAllById(reqdiscount.getRoomIds());
            roomList.forEach(room -> {
                room.getDiscounts().add(discount);
            });

        }
        return this.discountRepository.save(discount);
    }

    public Discounts update(ReqUpdateDiscountDTO reqdiscount) throws ExceptMessage {
        Optional<Discounts> optionalDiscounts=this.discountRepository.findById(reqdiscount.getId());
        if (optionalDiscounts.isPresent()){
            Discounts discount=optionalDiscounts.get();
            discount.setDiscountValue(null);
            discount.setStartDate(reqdiscount.getStartDate());
            discount.setEndDate(reqdiscount.getEndDate());
            return this.discountRepository.save(discount);
        }
        else {
            throw new ExceptMessage("This discount is not exist");
        }
    }
    public void delete(Long id) throws ExceptMessage{
        Optional<Discounts> optionalDiscounts=this.discountRepository.findDetail(id);
        if (optionalDiscounts.isPresent()){
            Discounts discount=optionalDiscounts.get();
            List<Room> roomList=discount.getRooms();
            roomList.forEach(room -> {
                room.getDiscounts().remove(discount);
            });
            this.discountRepository.deleteById(id);
        }
        else {
            throw new ExceptMessage("This discount is not exist");
        }

    }
    public void delete_arr_room(ReqDisCountRoomDTO reqDisCountRoomDTO) throws ExceptionMessageArrayList {
        List<Discounts> discounts=this.discountRepository.findAllById(reqDisCountRoomDTO.getDiscountId());
        Optional<Room> optionalRoom=this.roomRepository.findById(reqDisCountRoomDTO.getRoomId());
        List<String> error=new ArrayList<>();
        if (reqDisCountRoomDTO.getDiscountId().size()==1&& discounts.isEmpty()){
            error.add("This discount is not exist");
        }
        if (optionalRoom.isEmpty()){
            error.add("This room is not exist");
        }
        if (!error.isEmpty()){
            throw new ExceptionMessageArrayList(error);
        }
        Room room=optionalRoom.get();
        discounts.forEach(discount -> {
            room.getDiscounts().remove(discount);
        });
        this.roomRepository.save(room);

    }
    public Discounts fetch_id(Long id) throws ExceptMessage{
       return null;
    }
    public List<Discounts> fetch_all(){
        return this.discountRepository.findAll();
    }

}
