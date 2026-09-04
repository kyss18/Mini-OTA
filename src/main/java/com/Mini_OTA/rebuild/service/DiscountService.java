package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.*;

import com.Mini_OTA.rebuild.domain.request.Discount.Detail.ReqDiscountDetailDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqCreateDiscountDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqDeleteDiscountRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqUpdateDiscountDTO;
import com.Mini_OTA.rebuild.repository.DisCountDetailRepository;
import com.Mini_OTA.rebuild.repository.DiscountRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import jakarta.transaction.Transactional;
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
    private final UserRepository userRepository;
    private final DisCountDetailRepository disCountDetailRepository;

    public DiscountService(DiscountRepository discountRepository, RoomRepository roomRepository, UserRepository userRepository, DisCountDetailRepository disCountDetailRepository) {
        this.discountRepository = discountRepository;
        this.roomRepository = roomRepository;
        this.userRepository = userRepository;

        this.disCountDetailRepository = disCountDetailRepository;
    }

    public Discounts create(ReqCreateDiscountDTO reqdiscount) throws ExceptMessage {
        DiscountUnit discountUnit=reqdiscount.getDiscountUnit();
        BigDecimal discountValue=reqdiscount.getDiscountValue();
        User user =this.userRepository.getReferenceById(JwtUtils.getIdUserLogin());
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
        discount.setUser(user);
        return this.discountRepository.save(discount);
    }

    public Discounts update(ReqUpdateDiscountDTO reqdiscount) throws ExceptMessage,Forbidden {
        //querry User
        Long idUser=JwtUtils.getIdUserLogin();
        Optional<Discounts> optionalDiscounts=this.discountRepository.findById(reqdiscount.getId());
        if (optionalDiscounts.isPresent()){
            Discounts discount=optionalDiscounts.get();
            Long idUser_discount=discount.getUser().getId();
            if (idUser!=idUser_discount){
                throw new Forbidden("You are not allowed to update this discount");
            }
            discount.setDiscountValue(reqdiscount.getDiscountValue());
            discount.setUnit(reqdiscount.getDiscountUnit());

            return this.discountRepository.save(discount);
        }
        else {
            throw new ExceptMessage("This discount is not exist");
        }
    }
    public void delete(Long id) throws ExceptMessage,Forbidden{
        Long idUser=JwtUtils.getIdUserLogin();
        Optional<Discounts> optionalDiscounts=this.discountRepository.findById(id);
        if (optionalDiscounts.isPresent()){
            Discounts discount=optionalDiscounts.get();
            Long idUser_discount=discount.getUser().getId();
            if (idUser!=idUser_discount){
                throw new Forbidden("You are not allowed to delete this discount");
            }
            this.discountRepository.deleteById(id);
        }
        else {
            throw new ExceptMessage("This discount is not exist");
        }

    }
    @Transactional
    public void delete_arr_room(ReqDeleteDiscountRoomDTO reqDisCountRoomDTO) throws Forbidden,NotFound{
        List<Discounts> discounts=this.discountRepository.findAllByIds(reqDisCountRoomDTO.getDiscountId());
        List<Long> discount_id_DTO=discounts.stream().map(Discounts::getId).toList();
        Optional<Room> optionalRoom=this.roomRepository.findById(reqDisCountRoomDTO.getRoomId());
        List<String> error=new ArrayList<>();
        if (reqDisCountRoomDTO.getDiscountId().size()==1&& discounts.isEmpty()){
            error.add("This discount is not exist");
        }
        if (!discount_id_DTO.containsAll(reqDisCountRoomDTO.getDiscountId())){
            error.add("Some discounts are not found");
        }
        if (optionalRoom.isEmpty()){
            error.add("This room is not exist");
        }
        if (!error.isEmpty()){
            throw new NotFound(error);
        }
        Room room=optionalRoom.get();
//        discounts.forEach(discount -> {
//            room.getDiscounts().remove(discount);
//        });
        Long idUser=JwtUtils.getIdUserLogin();
        // "user này có thuộc hotel của room không" giờ tra qua User.hotel
        // (1 user chỉ thuộc đúng 1 hotel), không còn Hotel.user.
        User caller_room = this.userRepository.getReferenceById(idUser);
        if (caller_room.getHotel() == null || !caller_room.getHotel().getId().equals(room.getHotel().getId())){
            throw new Forbidden("You are not allowed to delete this discount in this room");
        }
        for (Discounts discount_Owner:discounts){
            Long idUser_discount=discount_Owner.getUser().getId();
            if (idUser!=idUser_discount){
                throw new Forbidden("You are not allowed to delete this discount");
            }
        }

        this.disCountDetailRepository.deleteByRoomIdAndDiscountIds(

                room.getId(),

                discount_id_DTO

        );

    }
    public Discounts fetch_id(Long id) throws ExceptMessage{
       return this.discountRepository.findById(id).orElseThrow(()->new ExceptMessage("This discount is not exist"));
    }
    public List<Discounts> fetch_all(){
        return this.discountRepository.findAll();
    }

    public Boolean overlap( DiscountDetail newDiscount,
                            DiscountDetail oldDiscount) {

        return !newDiscount.getStartDate().isAfter(oldDiscount.getEndDate())

                    && !newDiscount.getEndDate().isBefore(oldDiscount.getStartDate());
    }

    public Room add_discount_in_room(List<ReqDiscountDetailDTO> listReqDiscountDetailDTO,Long roomId) throws Confict, NotFound, ExceptMessage,Forbidden {
        List<String> error=new ArrayList<>();
        Optional<Room> optionalRoom=this.roomRepository.findById(roomId);
        if (optionalRoom.isEmpty()){
            error.add("This room is not exist");
        }
        if (error.size()>0){
            throw new NotFound(error);
        }
        Room room=optionalRoom.get();
        //check room for this user
        Long idUser=JwtUtils.getIdUserLogin();
        User caller = this.userRepository.getReferenceById(idUser);
        if (caller.getHotel() == null || !caller.getHotel().getId().equals(room.getHotel().getId())){
            throw new Forbidden("You are not allowed to add discount in this room");
        }
        List<Long> discount_id_DTO=new ArrayList<>();
        listReqDiscountDetailDTO.forEach(reqDiscountDetailDTO -> {
            discount_id_DTO.add(reqDiscountDetailDTO.getDiscountId());
        });
        List<Discounts> discounts=this.discountRepository.findAllByIdsAndOwnerId(discount_id_DTO,idUser);
        List<Long> discount_id= discounts.stream().map(Discounts::getId).toList();
        if (!discount_id.containsAll(discount_id_DTO)&& listReqDiscountDetailDTO.size()==1){
            error.add("This discount is not exist on this Owner");
        }
        if(!discount_id.containsAll(discount_id_DTO)){
            error.add("Some discounts are not found on this Owner");
        }
        boolean check_owner=true;
        discounts.forEach(discount -> {

        });
        if (!error.isEmpty()){
            throw new NotFound(error);
        }
        List <DiscountDetail> discountDetailslist=new ArrayList<>();
        for (ReqDiscountDetailDTO reqDiscountDetailDTO:listReqDiscountDetailDTO){
            Discounts discounts_filter=discounts.stream().filter(discount -> discount.getId()
                    .equals(reqDiscountDetailDTO
                            .getDiscountId())).findFirst()
                    .orElseThrow(()->new ExceptMessage("This discount is not exist"));

            DiscountDetail discountDetail=new DiscountDetail();
            discountDetail.setRoom(room);
            discountDetail.setStartDate(reqDiscountDetailDTO.getStartDate());
            discountDetail.setEndDate(reqDiscountDetailDTO.getEndDate());
            discountDetail.setDiscounts(discounts_filter);
            discountDetailslist.add(discountDetail);
        }

        //need to convert n^2 to nlogn
        //check overlap with each other
        for (int i=0;i<discountDetailslist.size()-1;i++){
            DiscountDetail d1 = discountDetailslist.get(i);
            BigDecimal discountValuei=discountDetailslist.get(i).getDiscounts().getDiscountValue();
            DiscountUnit discountUniti=discountDetailslist.get(i).getDiscounts().getUnit();
            for (int j=i+1;j<discountDetailslist.size();j++){
                DiscountDetail d2 = discountDetailslist.get(j);
                BigDecimal discountValuej=discountDetailslist.get(j).getDiscounts().getDiscountValue();
                DiscountUnit discountUnitj=discountDetailslist.get(j).getDiscounts().getUnit();
                if (discountValuei.equals(discountValuej)&&discountUniti.equals(discountUnitj)){
                    if(overlap(discountDetailslist.get(i),discountDetailslist.get(j))){
                        error.add(
                                "Discount " + d2.getDiscounts().getId()
                                        + " (" + d2.getStartDate() + " to " + d2.getEndDate() + ")"
                                        + " overlaps with discount " + d1.getDiscounts().getId()
                                        + " (" + d1.getStartDate() + " to " + d1.getEndDate() + ")"
                        );                  }
                }
            }
        }
        if (!error.isEmpty()){
            throw new Confict(error);
        }
        //check price price_room-discount_price>0




        //check overlap with room discount
        //Room,discount,discount_id_DTO
        List<DiscountDetail> discountDetailList_room=room.getDiscountDetails();
        for (int i=0;i<discountDetailslist.size();i++){
            DiscountDetail d1 = discountDetailslist.get(i);
            BigDecimal discountValuei=discountDetailslist.get(i).getDiscounts().getDiscountValue();
            DiscountUnit discountUniti=discountDetailslist.get(i).getDiscounts().getUnit();
            for (int j=0;j<discountDetailList_room.size();j++){
                DiscountDetail d2 = discountDetailList_room.get(j);
                BigDecimal discountValuej=d2.getDiscounts().getDiscountValue();
                DiscountUnit discountUnitj=d2.getDiscounts().getUnit();
                if (discountValuei.equals(discountValuej)&&discountUniti.equals(discountUnitj)){
                    if(overlap(d1,d2)){
                        error.add(
                                "Discount " + d2.getDiscounts().getId()
                                        + " (" + d2.getStartDate() + " to " + d2.getEndDate() + ")"
                                        + " overlaps with discount " + d1.getDiscounts().getId()
                                        + " (" + d1.getStartDate() + " to " + d1.getEndDate() + ")"
                        );                  }

                }
            }
        }
        if (!error.isEmpty()){
            throw new Confict(error);
        }
        discountDetailList_room.addAll(discountDetailslist);
        this.disCountDetailRepository.saveAll(discountDetailslist);

        room.setDiscountDetails(discountDetailList_room);



    return this.roomRepository.save(room);

    }
}
