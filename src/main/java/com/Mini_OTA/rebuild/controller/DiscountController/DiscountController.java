package com.Mini_OTA.rebuild.controller.DiscountController;

import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.domain.request.Discount.Detail.ReqDisCountRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqCreateDiscountDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqUpdateDiscountDTO;
import com.Mini_OTA.rebuild.service.DiscountService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.apache.coyote.Response;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class DiscountController {
    private final DiscountService discountService;
    public DiscountController(DiscountService discountService) {
        this.discountService = discountService;
    }
    @PostMapping("/discounts")
    @ResponseBody
    @ApiMessage("Create a discount")
    public ResponseEntity<Discounts> create(@Valid @RequestBody ReqCreateDiscountDTO reqdiscount) throws ExceptMessage{
        return ResponseEntity.status(HttpStatus.CREATED).body(this.discountService.create(reqdiscount));
    }
    @DeleteMapping("/discounts/{id}")
    @ResponseBody
    @ApiMessage("Delete a discount")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) throws ExceptMessage {
        this.discountService.delete(id);
        return ResponseEntity.ok().build();
    }
    @PutMapping("/discounts")
    @ResponseBody
    @ApiMessage("Update a discount")
    public ResponseEntity<Discounts> update(@Valid @RequestBody ReqUpdateDiscountDTO reqdiscount) throws ExceptMessage{
        return ResponseEntity.ok(this.discountService.update(reqdiscount));
    }
    @GetMapping("/discounts")
    @ResponseBody
    @ApiMessage("Get all discounts")
    public ResponseEntity<List<Discounts>> getAll(){
        return ResponseEntity.ok(this.discountService.fetch_all());
    }
    @GetMapping("/discounts/{id}")
    @ResponseBody
    @ApiMessage("Get a discounts")
    public ResponseEntity<Discounts> getid(@PathVariable("id") Long id) throws ExceptMessage{
        return ResponseEntity.ok(this.discountService.fetch_id(id));
    }
    @DeleteMapping("/discounts")
    @ResponseBody
    @ApiMessage("Remove discounts")
    public ResponseEntity<Void> delete_Discounts_room(@Valid @RequestBody ReqDisCountRoomDTO reqDisCountRoomDTO) throws ExceptionMessageArrayList {
        this.discountService.delete_arr_room(reqDisCountRoomDTO);
        return ResponseEntity.ok().build();
    }


}
