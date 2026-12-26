package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.response.Inventory.ResInventoryDTO;
import com.Mini_OTA.rebuild.repository.RoomCalendarRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import com.Mini_OTA.rebuild.util.CurrentUserHotel;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class InventoryService {
    private static final int MAX_DAYS = 62;

    private final RoomTypeRepository roomTypeRepository;
    private final RoomRepository roomRepository;
    private final RoomCalendarRepository roomCalendarRepository;
    private final CurrentUserHotel currentUserHotel;

    public InventoryService(RoomTypeRepository roomTypeRepository, RoomRepository roomRepository,
                            RoomCalendarRepository roomCalendarRepository, CurrentUserHotel currentUserHotel) {
        this.roomTypeRepository = roomTypeRepository;
        this.roomRepository = roomRepository;
        this.roomCalendarRepository = roomCalendarRepository;
        this.currentUserHotel = currentUserHotel;
    }

    private record Night(Long roomTypeId, LocalDate date) {
    }

    private record RoomCount(long total, long maintenance) {
        static final RoomCount ZERO = new RoomCount(0, 0);

        RoomCount add(RoomStatus status, long count) {
            return new RoomCount(total + count, status == RoomStatus.MAINTENANCE ? maintenance + count : maintenance);
        }
    }

    @Transactional(readOnly = true)
    public List<ResInventoryDTO> getMine(LocalDate from, LocalDate to) {
        validateDates(from, to);
        Long hotelId = this.currentUserHotel.currentUserHotelId();

        Map<Long, RoomCount> rooms = new HashMap<>();
        for (Object[] row : this.roomRepository.countByRoomTypeAndStatus(hotelId)) {
            rooms.merge((Long) row[0], RoomCount.ZERO.add((RoomStatus) row[1], ((Number) row[2]).longValue()), InventoryService::sum);
        }
        Map<Night, RoomCount> heldRooms = new HashMap<>();
        for (Object[] row : this.roomCalendarRepository.countHeldNightsByHotel(hotelId, from, to, LocalDateTime.now())) {
            heldRooms.merge(new Night((Long) row[0], (LocalDate) row[1]),
                    RoomCount.ZERO.add((RoomStatus) row[2], ((Number) row[3]).longValue()), InventoryService::sum);
        }

        List<ResInventoryDTO> result = new ArrayList<>();
        for (RoomType roomType : this.roomTypeRepository.findByHotelIdOrderByIdAsc(hotelId)) {
            RoomCount all = rooms.getOrDefault(roomType.getId(), RoomCount.ZERO);
            List<ResInventoryDTO.Day> days = new ArrayList<>();
            for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
                RoomCount held = heldRooms.getOrDefault(new Night(roomType.getId(), date), RoomCount.ZERO);
                long maintenance = all.maintenance() - held.maintenance();
                days.add(new ResInventoryDTO.Day(date, all.total(), held.total(), maintenance,
                        all.total() - held.total() - maintenance));
            }
            result.add(new ResInventoryDTO(roomType.getId(), roomType.getName(), days));
        }
        return result;
    }

    private static RoomCount sum(RoomCount a, RoomCount b) {
        return new RoomCount(a.total() + b.total(), a.maintenance() + b.maintenance());
    }

    private static void validateDates(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new ExceptionMessageArrayList(List.of("from and to are required"));
        }
        if (to.isBefore(from)) {
            throw new ExceptionMessageArrayList(List.of("to must not be before from"));
        }
        if (ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            throw new ExceptionMessageArrayList(List.of("Date range must not exceed " + MAX_DAYS + " days"));
        }
    }
}
