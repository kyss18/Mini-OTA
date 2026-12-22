package com.Mini_OTA.rebuild.service.crud;

import com.Mini_OTA.rebuild.domain.request.RoomType.ReqRoomTypeDTO;
import com.Mini_OTA.rebuild.domain.response.RoomType.ResRoomTypeDTO;
import com.Mini_OTA.rebuild.service.base.CrudService;

import java.time.LocalDate;
import java.util.List;

/**
 * What RoomTypeController sees of RoomTypeService: the generic CRUD (scoped to the
 * caller's hotel) plus the non-CRUD reads.
 * {@code findAll(Pageable)} is blocked (would list every hotel's room types).
 */
public interface RoomTypeCrud extends CrudService<Long, ReqRoomTypeDTO, ReqRoomTypeDTO, ResRoomTypeDTO, ResRoomTypeDTO> {
    /** Room types of the caller's hotel. */
    List<ResRoomTypeDTO> getMine();

    /** Public: room types of a hotel, with availability when both dates are given. */
    List<ResRoomTypeDTO> getByHotel(Long hotelId, LocalDate checkIn, LocalDate checkOut);

    /** Public: one room type, with availability when both dates are given. */
    ResRoomTypeDTO getDetail(Long id, LocalDate checkIn, LocalDate checkOut);
}
