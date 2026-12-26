package com.Mini_OTA.rebuild.service.crud;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqCreateAmenityDTO;
import com.Mini_OTA.rebuild.domain.request.Amenity.ReqUpdateAmenityDTO;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqHotelAmenitiesDTO;
import com.Mini_OTA.rebuild.domain.response.Amenity.ResAmenityDTO;
import com.Mini_OTA.rebuild.service.base.CrudService;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;

import java.util.List;
import java.util.Map;

public interface AmenityCrud extends CrudService<Long, ReqCreateAmenityDTO, ReqUpdateAmenityDTO, Amenities, Amenities> {
    List<Amenities> get_all(AmenityScope scope);

    List<Amenities> create(List<ReqCreateAmenityDTO> requests);

    Map<String, List<Long>> deleteAndDetach(Long id);

    List<ResAmenityDTO> setHotelAmenities(ReqHotelAmenitiesDTO req);
}
