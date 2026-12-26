package com.Mini_OTA.rebuild.services.Inventory;

import com.Mini_OTA.rebuild.domain.ExceptionMessageArrayList;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.response.Inventory.ResInventoryDTO;
import com.Mini_OTA.rebuild.repository.RoomCalendarRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import com.Mini_OTA.rebuild.service.InventoryService;
import com.Mini_OTA.rebuild.util.CurrentUserHotel;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {
    private static final LocalDate D = LocalDate.of(2026, 12, 20);

    @Mock
    private RoomTypeRepository roomTypeRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private RoomCalendarRepository roomCalendarRepository;
    @Mock
    private CurrentUserHotel currentUserHotel;
    @InjectMocks
    private InventoryService inventoryService;

    private void hotelHas(List<Object[]> rooms, List<Object[]> held) {
        when(currentUserHotel.currentUserHotelId()).thenReturn(1L);
        when(roomTypeRepository.findByHotelIdOrderByIdAsc(1L)).thenReturn(List.of(type(12L, "Deluxe"), type(15L, "Suite")));
        when(roomRepository.countByRoomTypeAndStatus(1L)).thenReturn(rooms);
        when(roomCalendarRepository.countHeldNightsByHotel(eq(1L), any(), any(), any())).thenReturn(held);
    }

    private static RoomType type(Long id, String name) {
        RoomType type = new RoomType();
        type.setId(id);
        type.setName(name);
        return type;
    }

    private static void assertDay(ResInventoryDTO.Day day, LocalDate date, long total, long held, long maintenance, long available) {
        assertEquals(date, day.getDate());
        assertEquals(List.of(total, held, maintenance, available),
                List.of(day.getTotal(), day.getHeld(), day.getMaintenance(), day.getAvailable()));
    }

    private void assertRejected(LocalDate from, LocalDate to, String message) {
        ExceptionMessageArrayList ex = assertThrows(ExceptionMessageArrayList.class, () -> inventoryService.getMine(from, to));
        assertEquals(List.of(message), ex.getErrors());
        verifyNoInteractions(roomRepository, roomCalendarRepository);
    }

    @Test
    void countsEveryNight_heldMaintenanceRoomCountsAsHeld() {
        hotelHas(List.of(new Object[]{12L, RoomStatus.AVAILABLE, 8L}, new Object[]{12L, RoomStatus.MAINTENANCE, 2L}),
                List.of(new Object[]{12L, D, RoomStatus.AVAILABLE, 5L}, new Object[]{12L, D, RoomStatus.MAINTENANCE, 1L},
                        new Object[]{12L, D.plusDays(1), RoomStatus.AVAILABLE, 8L}));

        List<ResInventoryDTO> result = inventoryService.getMine(D, D.plusDays(2));

        ResInventoryDTO deluxe = result.get(0);
        assertEquals(12L, deluxe.getRoomTypeId());
        assertEquals("Deluxe", deluxe.getName());
        assertEquals(3, deluxe.getDays().size());
        assertDay(deluxe.getDays().get(0), D, 10, 6, 1, 3);
        assertDay(deluxe.getDays().get(1), D.plusDays(1), 10, 8, 2, 0);
        assertDay(deluxe.getDays().get(2), D.plusDays(2), 10, 0, 2, 8);
    }

    @Test
    void roomTypeWithoutRooms_isListedWithZeros() {
        hotelHas(List.of(), List.of());

        List<ResInventoryDTO> result = inventoryService.getMine(D, D);

        assertEquals(List.of(12L, 15L), result.stream().map(ResInventoryDTO::getRoomTypeId).toList());
        assertDay(result.get(1).getDays().get(0), D, 0, 0, 0, 0);
    }

    @Test
    void sixtyTwoDays_isAllowed() {
        hotelHas(List.of(), List.of());

        assertEquals(62, inventoryService.getMine(D, D.plusDays(61)).get(0).getDays().size());
    }

    @Test
    void sixtyThreeDays_isRejected() {
        assertRejected(D, D.plusDays(62), "Date range must not exceed 62 days");
    }

    @Test
    void toBeforeFrom_isRejected() {
        assertRejected(D, D.minusDays(1), "to must not be before from");
    }

    @Test
    void missingDate_isRejected() {
        assertRejected(null, D, "from and to are required");
        assertRejected(D, null, "from and to are required");
    }
}
