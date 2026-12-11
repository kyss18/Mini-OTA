package com.Mini_OTA.rebuild.services.Room;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqBulkRoomDTO;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqRoomDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDTO;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.service.MediaService;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.util.CurrentUserHotel;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// RemakeRelationShipTest.md mục 4 — RoomService (API manager) với Mockito.
@ExtendWith(MockitoExtension.class)
class RoomServiceManagerLocalTest {
    private static final long HOTEL_A = 1L;
    private static final long HOTEL_B = 2L;

    @Mock private RoomRepository roomRepository;
    @Mock private HotelRepository hotelRepository;
    @Mock private RoomTypeRepository roomTypeRepository;
    @Mock private ViewRepository viewRepository;
    @Mock private UserRepository userRepository;
    @Mock private WishlistRepository wishlistRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private BookingRoomRepository bookingRoomRepository;
    @Mock private MediaService mediaService;
    @Mock private CurrentUserHotel currentUserHotel;
    @InjectMocks private RoomService roomService;

    private Hotel hotelA;
    private RoomType deluxeA, suiteA;

    @BeforeEach
    void setUp() {
        hotelA = hotel(HOTEL_A);
        deluxeA = type(10L, "Deluxe", hotelA);
        suiteA = type(11L, "Suite", hotelA);
        lenient().when(currentUserHotel.currentUserHotelId()).thenReturn(HOTEL_A);
        lenient().when(roomTypeRepository.findByIdAndHotelId(10L, HOTEL_A)).thenReturn(Optional.of(deluxeA));
        lenient().when(roomTypeRepository.findByIdAndHotelId(11L, HOTEL_A)).thenReturn(Optional.of(suiteA));
        lenient().when(roomRepository.save(any(Room.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(roomRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
    }

    private static Hotel hotel(long id) {
        Hotel h = new Hotel();
        h.setId(id);
        return h;
    }

    private static RoomType type(long id, String name, Hotel hotel) {
        RoomType t = new RoomType();
        t.setId(id);
        t.setName(name);
        t.setHotel(hotel);
        return t;
    }

    private static ReqRoomDTO req(String number, Long typeId) {
        ReqRoomDTO r = new ReqRoomDTO();
        r.setRoomNumber(number);
        r.setRoomTypeId(typeId);
        r.setPrice(new BigDecimal("1000000"));
        return r;
    }

    private Room existingRoom(long id, String number) {
        Room r = new Room();
        r.setId(id);
        r.setRoomNumber(number);
        r.setRoomType(deluxeA);
        r.setHotel(hotelA);
        r.setPrice(new BigDecimal("1000000"));
        return r;
    }

    private void assertAveragePriceUntouched() {
        verify(roomRepository, never()).avgPriceByHotel(any());
    }

    // averagePrice = AVG(Room.price) của hotel, tính lại đúng 1 lần.
    private void assertAveragePriceRecalculatedOnce() {
        verify(roomRepository, times(1)).avgPriceByHotel(HOTEL_A);
    }

    // ---------------- create ----------------

    @Test
    void create_roomHotelEqualsRoomTypeHotel() {
        ResRoomDTO dto = roomService.create(req("101", 10L));

        ArgumentCaptor<Room> saved = ArgumentCaptor.forClass(Room.class);
        verify(roomRepository).save(saved.capture());
        Room room = saved.getValue();
        assertSame(deluxeA, room.getRoomType());
        assertSame(room.getRoomType().getHotel(), room.getHotel(), "invariant: room.hotel == roomType.hotel");
        assertEquals(RoomStatus.AVAILABLE, room.getStatus());
        assertEquals("101", dto.getRoomNumber());
        assertEquals(10L, dto.getRoomType().getId());
        assertEquals("Deluxe", dto.getRoomType().getName());
    }

    @Test
    void create_shouldReturn404_whenRoomTypeBelongsToAnotherHotel_andSaveNothing() {
        when(roomTypeRepository.findByIdAndHotelId(20L, HOTEL_A)).thenReturn(Optional.empty());
        assertThrows(NotFound.class, () -> roomService.create(req("101", 20L)));
        verify(roomRepository, never()).save(any());
    }

    @Test
    void create_shouldReturn409_whenRoomNumberDuplicateInSameHotel() {
        when(roomRepository.existsByHotelIdAndRoomNumber(HOTEL_A, "101")).thenReturn(true);
        assertThrows(Confict.class, () -> roomService.create(req("101", 10L)));
        verify(roomRepository, never()).save(any());
    }

    @Test
    void create_sameNumberInAnotherHotel_isOk() {
        // existsByHotelIdAndRoomNumber chỉ được hỏi theo hotel của manager.
        lenient().when(roomRepository.existsByHotelIdAndRoomNumber(HOTEL_B, "101")).thenReturn(true);
        assertDoesNotThrow(() -> roomService.create(req("101", 10L)));
        verify(roomRepository).existsByHotelIdAndRoomNumber(HOTEL_A, "101");
    }

    @Test
    void create_hotelIdInJsonBodyIsIgnored() throws Exception {
        ReqRoomDTO fromJson = new ObjectMapper()
                .configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .readValue("{\"roomNumber\":\"101\",\"roomTypeId\":10,\"hotelId\":" + HOTEL_B + "}", ReqRoomDTO.class);
        roomService.create(fromJson);
        ArgumentCaptor<Room> saved = ArgumentCaptor.forClass(Room.class);
        verify(roomRepository).save(saved.capture());
        assertEquals(HOTEL_A, saved.getValue().getHotel().getId());
        verify(roomTypeRepository).findByIdAndHotelId(10L, HOTEL_A);
    }

    @Test
    void create_shouldReturn400_whenViewIdUnknown_andSaveNothing() {
        View sea = new View();
        sea.setId(1L);
        when(viewRepository.findAllById(List.of(1L, 99L))).thenReturn(List.of(sea));
        ReqRoomDTO r = req("101", 10L);
        r.setViewIds(List.of(1L, 99L));
        ExceptionMessageArrayList ex = assertThrows(ExceptionMessageArrayList.class, () -> roomService.create(r));
        assertTrue(ex.getErrors().get(0).contains("99"));
        verify(roomRepository, never()).save(any());
    }

    @Test
    void create_setsPriceAndImages_andRecalculatesAveragePrice() {
        ReqRoomDTO r = req("101", 10L);
        r.setPrice(new BigDecimal("40000"));
        r.setImages(List.of(" a.jpg ", "b.jpg", "a.jpg", "  "));
        ResRoomDTO dto = roomService.create(r);
        ArgumentCaptor<Room> saved = ArgumentCaptor.forClass(Room.class);
        verify(roomRepository).save(saved.capture());
        assertEquals(0, new BigDecimal("40000").compareTo(saved.getValue().getPrice()));
        assertEquals(List.of("a.jpg", "b.jpg"), saved.getValue().getImages().stream().map(RoomImage::getImage).toList());
        assertTrue(saved.getValue().getImages().stream().allMatch(i -> i.getRoom() == saved.getValue()));
        assertEquals(List.of("a.jpg", "b.jpg"), dto.getImages());
        assertEquals(0, new BigDecimal("40000").compareTo(dto.getPrice()));
        assertAveragePriceRecalculatedOnce();
    }

    // ---------------- update ----------------

    @Test
    void update_changingToAnotherRoomTypeOfSameHotel_keepsHotel() {
        Room room = existingRoom(5L, "101");
        when(roomRepository.findByIdAndHotelId(5L, HOTEL_A)).thenReturn(Optional.of(room));
        roomService.update(5L, req("101", 11L));
        assertSame(suiteA, room.getRoomType());
        assertSame(hotelA, room.getHotel());
        // Giá không đổi (1000000 vs 1000000) -> không tính lại.
        assertAveragePriceUntouched();
    }

    @Test
    void update_priceChange_recalculatesAveragePriceOnce() {
        Room room = existingRoom(5L, "101");
        when(roomRepository.findByIdAndHotelId(5L, HOTEL_A)).thenReturn(Optional.of(room));
        ReqRoomDTO r = req("101", 10L);
        r.setPrice(new BigDecimal("40000"));
        roomService.update(5L, r);
        assertEquals(0, new BigDecimal("40000").compareTo(room.getPrice()));
        assertAveragePriceRecalculatedOnce();
    }

    // compareTo: 1000000 và 1000000.00 là cùng 1 giá.
    @Test
    void update_samePriceDifferentScale_doesNotRecalculate() {
        Room room = existingRoom(5L, "101");
        when(roomRepository.findByIdAndHotelId(5L, HOTEL_A)).thenReturn(Optional.of(room));
        ReqRoomDTO r = req("101", 10L);
        r.setPrice(new BigDecimal("1000000.00"));
        roomService.update(5L, r);
        assertAveragePriceUntouched();
    }

    @Test
    void update_replacesImages() {
        Room room = existingRoom(5L, "101");
        RoomImage old = new RoomImage();
        old.setImage("old.jpg");
        old.setRoom(room);
        room.getImages().add(old);
        when(roomRepository.findByIdAndHotelId(5L, HOTEL_A)).thenReturn(Optional.of(room));
        ReqRoomDTO r = req("101", 10L);
        r.setImages(List.of("new.jpg"));
        roomService.update(5L, r);
        assertEquals(List.of("new.jpg"), room.getImages().stream().map(RoomImage::getImage).toList());
    }

    @Test
    void update_changingToAnotherHotelsRoomType_returns404() {
        Room room = existingRoom(5L, "101");
        when(roomRepository.findByIdAndHotelId(5L, HOTEL_A)).thenReturn(Optional.of(room));
        when(roomTypeRepository.findByIdAndHotelId(20L, HOTEL_A)).thenReturn(Optional.empty());
        assertThrows(NotFound.class, () -> roomService.update(5L, req("101", 20L)));
        assertSame(deluxeA, room.getRoomType());
        verify(roomRepository, never()).save(any());
    }

    @Test
    void update_roomOfAnotherHotel_returns404() {
        when(roomRepository.findByIdAndHotelId(5L, HOTEL_A)).thenReturn(Optional.empty());
        assertThrows(NotFound.class, () -> roomService.update(5L, req("101", 10L)));
    }

    @Test
    void update_rechecksUniquenessExcludingItself() {
        Room room = existingRoom(5L, "101");
        when(roomRepository.findByIdAndHotelId(5L, HOTEL_A)).thenReturn(Optional.of(room));
        when(roomRepository.existsByHotelIdAndRoomNumberAndIdNot(HOTEL_A, "102", 5L)).thenReturn(true);
        assertThrows(Confict.class, () -> roomService.update(5L, req("102", 10L)));
        assertEquals("101", room.getRoomNumber());
    }

    // ---------------- bulk ----------------

    @Test
    void bulk_oneDuplicateNumber_returns409_andSavesNothing() {
        when(roomRepository.findExistingRoomNumbers(eq(HOTEL_A), anyCollection())).thenReturn(List.of("202"));
        ReqBulkRoomDTO r = new ReqBulkRoomDTO();
        r.setRoomTypeId(10L);
        r.setRoomNumbers(List.of("201", "202", "203"));
        Confict ex = assertThrows(Confict.class, () -> roomService.createBulk(r));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.contains("202")));
        verify(roomRepository, never()).saveAll(any());
        verify(roomRepository, never()).save(any());
    }

    @Test
    void bulk_duplicateWithinList_returns400() {
        ReqBulkRoomDTO r = new ReqBulkRoomDTO();
        r.setRoomTypeId(10L);
        r.setRoomNumbers(List.of("201", "a1", "A1"));
        assertThrows(ExceptionMessageArrayList.class, () -> roomService.createBulk(r));
        verify(roomRepository, never()).saveAll(any());
    }

    @Test
    void bulk_createsAllWithHotelOfRoomType_andRecalculatesAveragePriceOnce() {
        ReqBulkRoomDTO r = new ReqBulkRoomDTO();
        r.setRoomTypeId(10L);
        r.setFloor(2);
        r.setPrice(new BigDecimal("40000"));
        r.setImages(List.of("a.jpg"));
        r.setRoomNumbers(List.of("201", "202"));
        List<ResRoomDTO> res = roomService.createBulk(r);
        assertEquals(2, res.size());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Room>> saved = ArgumentCaptor.forClass(List.class);
        verify(roomRepository).saveAll(saved.capture());
        for (Room room : saved.getValue()) {
            assertSame(hotelA, room.getHotel());
            assertSame(deluxeA, room.getRoomType());
            assertEquals(2, room.getFloor());
            assertEquals(0, new BigDecimal("40000").compareTo(room.getPrice()));
            assertEquals(List.of("a.jpg"), room.getImages().stream().map(RoomImage::getImage).toList());
        }
        assertAveragePriceRecalculatedOnce();
    }

    // ---------------- delete ----------------

    @Test
    void delete_withUpcomingBooking_returns409() {
        Room room = existingRoom(5L, "101");
        when(roomRepository.findByIdAndHotelId(5L, HOTEL_A)).thenReturn(Optional.of(room));
        when(roomRepository.countUpcomingBookings(eq(5L), any(), any())).thenReturn(1L);
        assertThrows(Confict.class, () -> roomService.delete(5L, false));
        verify(roomRepository, never()).delete(any(Room.class));
    }

    @Test
    void delete_withoutBookings_deletes_andRecalculatesAveragePrice() {
        Room room = existingRoom(5L, "101");
        when(roomRepository.findByIdAndHotelId(5L, HOTEL_A)).thenReturn(Optional.of(room));
        when(mediaService.findOwnerBlockers(any(), eq(5L))).thenReturn(List.of());
        roomService.delete(5L, false);
        verify(roomRepository).delete(room);
        assertAveragePriceRecalculatedOnce();
    }
}
