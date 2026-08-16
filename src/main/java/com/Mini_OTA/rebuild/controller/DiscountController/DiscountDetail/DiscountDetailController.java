package com.Mini_OTA.rebuild.controller.DiscountController.DiscountDetail;

import com.Mini_OTA.rebuild.domain.DiscountDetail;
import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.domain.request.Discount.Detail.ReqDisCountRoomDTO;
import com.Mini_OTA.rebuild.service.DiscountDetailService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class DiscountDetailController {
    private final DiscountDetailService discountDetailService;
    public DiscountDetailController(DiscountDetailService discountDetailService) {
        this.discountDetailService = discountDetailService;
    }
    @PostMapping("/discount-detail")
    @ResponseBody
    @ApiMessage("Create a discount detail in room")
    public ResponseEntity<DiscountDetail> adddiscountdetail(@Valid @RequestBody ReqDisCountRoomDTO reqDisCountRoomDTO)
    throws ExceptionMessageArrayList {
        return ResponseEntity.ok (this.discountDetailService.addDiscount(reqDisCountRoomDTO));
    }
    @DeleteMapping("/discount-detail")
    @ResponseBody
    @ApiMessage("Delete a discount detail in room")
    public ResponseEntity<Void> deletediscountdetail(@Valid @RequestBody ReqDisCountRoomDTO reqDisCountRoomDTO)
            throws ExceptionMessageArrayList {
        this.discountDetailService.deleteDiscountDetail(reqDisCountRoomDTO.getDiscountId(), reqDisCountRoomDTO.getRoomId());
        return ResponseEntity.ok().build();
    }

}
