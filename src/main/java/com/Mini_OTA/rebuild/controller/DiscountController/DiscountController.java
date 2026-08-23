package com.Mini_OTA.rebuild.controller.DiscountController;

import com.Mini_OTA.rebuild.domain.*;

import com.Mini_OTA.rebuild.domain.request.Discount.Detail.ReqDiscountDetailDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqCreateDiscountDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqDeleteDiscountRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqUpdateDiscountDTO;
import com.Mini_OTA.rebuild.service.DiscountService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.apache.coyote.Response;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.awt.*;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

@RestController
@RequestMapping("/api/v1")
public class DiscountController {
    private final DiscountService discountService;
    public DiscountController(DiscountService discountService) {
        this.discountService = discountService;
    }
    @PostMapping("/discounts")
    @PreAuthorize("hasAuthority('DISCOUNT_CREATE')")
    @ResponseBody
    @ApiMessage("Create a discount")
    public ResponseEntity<Discounts> create(@Valid @RequestBody ReqCreateDiscountDTO reqdiscount) throws ExceptMessage{
        return ResponseEntity.status(HttpStatus.CREATED).body(this.discountService.create(reqdiscount));
    }
    @DeleteMapping("/discounts/{id}")
    @PreAuthorize("hasAuthority('DISCOUNT_DELETE')")
    @ResponseBody
    @ApiMessage("Delete a discount")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) throws ExceptMessage {
        this.discountService.delete(id);
        return ResponseEntity.ok().build();
    }
    @PutMapping("/discounts")
    @PreAuthorize("hasAuthority('DISCOUNT_UPDATE')")
    @ResponseBody
    @ApiMessage("Update a discount")
    public ResponseEntity<Discounts> update(@Valid @RequestBody ReqUpdateDiscountDTO reqdiscount) throws ExceptMessage{
        return ResponseEntity.ok(this.discountService.update(reqdiscount));
    }
    @GetMapping("/discounts")
    @PreAuthorize("hasAuthority('DISCOUNT_READ')")
    @ResponseBody
    @ApiMessage("Get all discounts")
    public ResponseEntity<List<Discounts>> getAll(){
        return ResponseEntity.ok(this.discountService.fetch_all());
    }
    @GetMapping("/discounts/{id}")
    @PreAuthorize("hasAuthority('DISCOUNT_READ')")
    @ResponseBody
    @ApiMessage("Get a discounts")
    public ResponseEntity<Discounts> getid(@PathVariable("id") Long id) throws ExceptMessage{
        return ResponseEntity.ok(this.discountService.fetch_id(id));
    }
    @DeleteMapping("/discounts")
    @PreAuthorize("hasAuthority('DISCOUNT_DELETE')")
    @ResponseBody
    @ApiMessage("Remove discounts")
    public ResponseEntity<Void> delete_Discounts_room(@Valid @RequestBody ReqDeleteDiscountRoomDTO reqDeleteDiscountRoomDTO) throws ExceptionMessageArrayList {
        this.discountService.delete_arr_room(reqDeleteDiscountRoomDTO);
        return ResponseEntity.ok().build();
    }
    @PostMapping("/room/{id}/discounts")
    @PreAuthorize("hasAuthority('DISCOUNT_CREATE')")
    @ResponseBody
    @ApiMessage("Add discounts in a room")
    public Room add_discount_in_room(@Valid @RequestBody List<ReqDiscountDetailDTO> listreqDiscountDetailDTO,
            @PathVariable("id") Long roomId ) throws Confict, ExceptMessage {

        return this.discountService.add_discount_in_room(listreqDiscountDetailDTO,roomId);
    }

}
