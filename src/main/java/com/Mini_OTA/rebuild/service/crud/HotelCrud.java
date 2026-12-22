package com.Mini_OTA.rebuild.service.crud;

import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqCreateHotelDTO;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqUpdateHotelDTO;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelDTo;
import com.Mini_OTA.rebuild.domain.response.Hotel.ResHotelPaginate;
import com.Mini_OTA.rebuild.service.base.CrudService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

/**
 * What HotelController sees of HotelService. {@code findAll(Pageable)} is blocked
 * (must hide the system hotel and scope owners/staff: use {@link #getAll}).
 */
public interface HotelCrud extends CrudService<Long, ReqCreateHotelDTO, ReqUpdateHotelDTO, Hotel, ResHotelDTo> {
    ResHotelPaginate getAll(Specification<Hotel> spec, Pageable pageable);

    List<ResHotelDTo> getNearby(double lat, double lng, double radiusKm, String query);
}
