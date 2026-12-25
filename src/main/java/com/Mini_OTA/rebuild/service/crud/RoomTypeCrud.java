package com.Mini_OTA.rebuild.service.crud;

import com.Mini_OTA.rebuild.domain.request.RoomType.ReqRoomTypeDTO;
import com.Mini_OTA.rebuild.domain.response.RoomType.ResRoomTypeDTO;
import com.Mini_OTA.rebuild.service.base.CrudService;

import java.time.LocalDate;
import java.util.List;

public interface RoomTypeCrud extends CrudService<Long, ReqRoomTypeDTO, ReqRoomTypeDTO, ResRoomTypeDTO, ResRoomTypeDTO> {
    List<ResRoomTypeDTO> getMine();

    List<ResRoomTypeDTO> getByHotel(Long hotelId, LocalDate checkIn, LocalDate checkOut);

    ResRoomTypeDTO getDetail(Long id, LocalDate checkIn, LocalDate checkOut);
}
