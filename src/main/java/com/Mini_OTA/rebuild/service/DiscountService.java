package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqCreateDiscountDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqUpdateDiscountDTO;
import com.Mini_OTA.rebuild.repository.DiscountRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class DiscountService {
    private final DiscountRepository discountRepository;

    public DiscountService(DiscountRepository discountRepository) {
        this.discountRepository = discountRepository;
    }

    public Discounts create(ReqCreateDiscountDTO reqdiscount) {
        Discounts discounts = new Discounts();
        discounts.setDiscountPercent(reqdiscount.getDiscountPercent());
        discounts.setStartDate(reqdiscount.getStartDate());
        discounts.setEndDate(reqdiscount.getEndDate());
        return this.discountRepository.save(discounts);
    }

    public Discounts update(ReqUpdateDiscountDTO reqdiscount) throws ExceptMessage {
        Optional<Discounts> optionalDiscounts = this.discountRepository.findById(reqdiscount.getId());
        if (optionalDiscounts.isPresent()) {
            Discounts discounts = optionalDiscounts.get();
            discounts.setDiscountPercent(reqdiscount.getDiscountPercent());
            discounts.setStartDate(reqdiscount.getStartDate());
            discounts.setEndDate(reqdiscount.getEndDate());
            return this.discountRepository.save(discounts);
        }
        throw new ExceptMessage("Id isn't exist");
    }
    public void delete(Long id) throws ExceptMessage{
        Optional<Discounts> optionalDiscounts=this.discountRepository.findDetail(id);
        if (optionalDiscounts.isPresent()){
            Discounts discounts=optionalDiscounts.get();
            discounts.getDetails().forEach(i->{
                i.getRoom().setDiscountDetail(null);
            });
            this.discountRepository.deleteById(id);
        }
        else {
            throw new ExceptMessage("This discount is not exist");
        }
    }
    public Discounts fetch_id(Long id) throws ExceptMessage{
        Optional<Discounts> optionalDiscounts=this.discountRepository.findById(id);
        if (optionalDiscounts.isPresent()){
            return optionalDiscounts.get();
        }
        else {
            throw new ExceptMessage("This discount is not exist");
        }
    }
    public List<Discounts> fetch_all(){
        return this.discountRepository.findAll();
    }
}
