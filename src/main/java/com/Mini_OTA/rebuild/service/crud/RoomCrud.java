package com.Mini_OTA.rebuild.service.crud;

import com.Mini_OTA.rebuild.domain.request.Rooms.ReqBulkRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqRoomStatusDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUnavailableRangesDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDetailDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomPaginate;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomUnavailableRange;
import com.Mini_OTA.rebuild.service.base.CrudService;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * What RoomController sees of RoomService. {@code findById} is the PUBLIC room detail.
 * Blocked: {@code delete(Long)} (use {@link #delete(Long, boolean)}) and
 * {@code findAll(Pageable)} (would list every hotel's rooms).
 */
public interface RoomCrud extends CrudService<Long, ReqRoomDTO, ReqRoomDTO, ResRoomDTO, ResRoomDetailDTO> {
    List<ResRoomDTO> createBulk(ReqBulkRoomDTO req);

    ResRoomDTO updateStatus(Long id, ReqRoomStatusDTO req);

    /** Manager delete: booking/hotspot checks; {@code cascade} also removes external hotspots. */
    void delete(Long id, boolean cascade);

    List<ResRoomDTO> getMine(Long roomTypeId);

    ResRoomDTO getMineById(Long id);

    List<ResRoomDTO> show_available_room();

    ResRoomPaginate get_rooms_from_hotel(Long idHotel, Pageable pageable);

    List<ResRoomUnavailableRange> get_unavailable_ranges(ReqUnavailableRangesDTO req);
}
