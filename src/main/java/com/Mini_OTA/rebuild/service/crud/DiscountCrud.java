package com.Mini_OTA.rebuild.service.crud;

import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqCreateDiscountDTO;
import com.Mini_OTA.rebuild.domain.request.Discount.ReqUpdateDiscountDTO;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountDTO;
import com.Mini_OTA.rebuild.domain.response.Discount.ResDiscountPaginate;
import com.Mini_OTA.rebuild.service.base.CrudService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

/**
 * What DiscountController sees of DiscountService. {@code findAll(Pageable)} is blocked
 * (owner/staff must be scoped to their hotel: use {@link #fetch_all}).
 */
public interface DiscountCrud extends CrudService<Long, ReqCreateDiscountDTO, ReqUpdateDiscountDTO, ResDiscountDTO, ResDiscountDTO> {
    ResDiscountPaginate fetch_all(Specification<Discounts> spec, Pageable pageable, Long hotelIdFilter);
}
