package com.Mini_OTA.rebuild.controller.DiscountController;

import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqCreateDiscountDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqUpdateDiscountDTO;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountDTO;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountPaginate;
import com.Mini_OTA.rebuild.service.DiscountService;
import com.Mini_OTA.rebuild.util.annotate.ApiMessage;
import com.turkraft.springfilter.boot.Filter;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

// docs/modules/Discount/DISCOUNT_API.md mục 3. Route cũ POST /room/{id}/discounts
// và DELETE /discounts (gỡ discount khỏi phòng) đã bỏ — gán phòng giờ nằm
// trong roomIds. Phạm vi theo hotel + validation ở DiscountService.
@RestController
@RequestMapping("/api/v1")
public class DiscountController {
    private final DiscountService discountService;

    public DiscountController(DiscountService discountService) {
        this.discountService = discountService;
    }

    @GetMapping("/discounts")
    @PreAuthorize("hasAuthority('DISCOUNT_READ')")
    @ApiMessage("Get all discounts")
    public ResponseEntity<ResDiscountPaginate> getAll(@Filter Specification<Discounts> specification,
                                                      Pageable pageable,
                                                      @RequestParam(value = "hotelId", required = false) Long hotelId) {
        return ResponseEntity.ok(this.discountService.fetch_all(specification, pageable, hotelId));
    }

    @GetMapping("/discounts/{id}")
    @PreAuthorize("hasAuthority('DISCOUNT_READ')")
    @ApiMessage("Get a discount")
    public ResponseEntity<ResDiscountDTO> getid(@PathVariable("id") Long id) {
        return ResponseEntity.ok(this.discountService.fetch_id(id));
    }

    @PostMapping("/discounts")
    @PreAuthorize("hasAuthority('DISCOUNT_CREATE')")
    @ApiMessage("Create a discount")
    public ResponseEntity<ResDiscountDTO> create(@RequestBody ReqCreateDiscountDTO reqdiscount) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.discountService.create(reqdiscount));
    }

    @PutMapping("/discounts/{id}")
    @PreAuthorize("hasAuthority('DISCOUNT_UPDATE')")
    @ApiMessage("Update a discount")
    public ResponseEntity<ResDiscountDTO> update(@PathVariable("id") Long id,
                                                 @RequestBody ReqUpdateDiscountDTO reqdiscount) {
        return ResponseEntity.ok(this.discountService.update(id, reqdiscount));
    }

    @DeleteMapping("/discounts/{id}")
    @PreAuthorize("hasAuthority('DISCOUNT_DELETE')")
    @ApiMessage("Delete a discount")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        this.discountService.delete(id);
        return ResponseEntity.ok().build();
    }
}
