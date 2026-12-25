package com.Mini_OTA.rebuild.services.Room;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.RoomType.ReqRoomTypeDTO;
import com.Mini_OTA.rebuild.domain.response.RoomType.ResRoomTypeDTO;
import com.Mini_OTA.rebuild.repository.AmenityRepository;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import com.Mini_OTA.rebuild.service.MediaService;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.service.RoomTypeService;
import com.Mini_OTA.rebuild.util.CurrentUserHotel;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// RemakeRelationShipTest.md mục 3 — RoomTypeService với Mockito.
@ExtendWith(MockitoExtension.class)
class RoomTypeServiceLocalTest {
    private static final long HOTEL_A = 1L;

    @Mock private RoomTypeRepository roomTypeRepository;
    @Mock private RoomRepository roomRepository;
    @Mock private AmenityRepository amenityRepository;
    @Mock private HotelRepository hotelRepository;
    @Mock private RoomService roomService;
    @Mock private MediaService mediaService;
    @Mock private CurrentUserHotel currentUserHotel;
    @InjectMocks private RoomTypeService roomTypeService;

    private Hotel hotelA;

    @BeforeEach
    void setUp() {
        hotelA = new Hotel();
        hotelA.setId(HOTEL_A);
        lenient().when(currentUserHotel.currentUserHotelId()).thenReturn(HOTEL_A);
        lenient().when(hotelRepository.getReferenceById(HOTEL_A)).thenReturn(hotelA);
        lenient().when(roomTypeRepository.save(any(RoomType.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(roomService.toRoomTypeDTOs(anyList(), any(), any())).thenReturn(List.of(new ResRoomTypeDTO()));
    }

    private static ReqRoomTypeDTO req(String name, List<Long> amenityIds) {
        ReqRoomTypeDTO r = new ReqRoomTypeDTO();
        r.setName(name);
        r.setPrice(new BigDecimal("1000000"));
        r.setCapacity(2);
        r.setAmenityIds(amenityIds);
        return r;
    }

    private static Amenities amenity(long id, AmenityScope scope) {
        Amenities a = new Amenities();
        a.setId(id);
        a.setName("a" + id);
        a.setScope(scope);
        return a;
    }

    private RoomType existing(long id) {
        RoomType t = new RoomType();
        t.setId(id);
        t.setName("Deluxe");
        t.setPrice(new BigDecimal("1000000"));
        t.setCapacity(2);
        t.setHotel(hotelA);
        return t;
    }

    // ---------------- create ----------------

    @Test
    void create_shouldTakeHotelFromLoggedInManager_neverFromRequest() {
        roomTypeService.create(req("Deluxe", List.of()));

        ArgumentCaptor<RoomType> saved = ArgumentCaptor.forClass(RoomType.class);
        verify(roomTypeRepository).save(saved.capture());
        assertSame(hotelA, saved.getValue().getHotel());
        verify(currentUserHotel).currentUserHotelId();
        verify(hotelRepository).getReferenceById(HOTEL_A);
    }

    @Test
    void create_shouldReturn409_whenNameDuplicateInSameHotel() {
        when(roomTypeRepository.existsByHotelIdAndNameIgnoreCase(HOTEL_A, "Deluxe")).thenReturn(true);
        assertThrows(Confict.class, () -> roomTypeService.create(req("Deluxe", List.of())));
        verify(roomTypeRepository, never()).save(any());
        verify(roomService, never()).recalculateAveragePrice(any());
    }

    @Test
    void create_shouldReturn400_whenAmenityHasHotelScope() {
        when(amenityRepository.findByIdInAndScope(List.of(3L, 7L), AmenityScope.ROOM))
                .thenReturn(List.of(amenity(3L, AmenityScope.ROOM)));
        ExceptionMessageArrayList ex = assertThrows(ExceptionMessageArrayList.class,
                () -> roomTypeService.create(req("Deluxe", List.of(3L, 7L))));
        assertTrue(ex.getErrors().get(0).contains("[7]"), ex.getErrors().toString());
        verify(roomTypeRepository, never()).save(any());
    }

    @Test
    void create_shouldReturn400_whenAmenityDoesNotExist() {
        when(amenityRepository.findByIdInAndScope(List.of(99L), AmenityScope.ROOM)).thenReturn(List.of());
        assertThrows(ExceptionMessageArrayList.class, () -> roomTypeService.create(req("Deluxe", List.of(99L))));
        verify(roomTypeRepository, never()).save(any());
    }

    @Test
    void create_shouldAttachRoomScopedAmenities() {
        Amenities wifi = amenity(3L, AmenityScope.ROOM);
        when(amenityRepository.findByIdInAndScope(List.of(3L), AmenityScope.ROOM)).thenReturn(List.of(wifi));
        roomTypeService.create(req("Deluxe", List.of(3L, 3L)));
        ArgumentCaptor<RoomType> saved = ArgumentCaptor.forClass(RoomType.class);
        verify(roomTypeRepository).save(saved.capture());
        assertEquals(1, saved.getValue().getAmenities().size());
        assertTrue(saved.getValue().getAmenities().contains(wifi));
    }

    @Test
    void create_storesPrice_andRecalculatesAveragePriceOnce() {
        roomTypeService.create(req("Deluxe", List.of()));
        ArgumentCaptor<RoomType> saved = ArgumentCaptor.forClass(RoomType.class);
        verify(roomTypeRepository).save(saved.capture());
        assertEquals(new BigDecimal("1000000"), saved.getValue().getPrice());
        verify(roomService).recalculateAveragePrice(HOTEL_A);
    }

    // ---------------- update ----------------

    @Test
    void update_shouldReturn404_whenRoomTypeBelongsToAnotherHotel() {
        // managerB (hotel 2) sửa loại phòng 10 của hotel A -> repository lọc theo hotel 2 -> rỗng.
        when(currentUserHotel.currentUserHotelId()).thenReturn(2L);
        when(roomTypeRepository.findByIdAndHotelId(10L, 2L)).thenReturn(Optional.empty());
        assertThrows(NotFound.class, () -> roomTypeService.update(10L, req("X", List.of())));
        verify(roomTypeRepository, never()).save(any());
    }

    @Test
    void update_shouldReturn409_whenNameTakenByAnotherTypeOfSameHotel() {
        when(roomTypeRepository.findByIdAndHotelId(10L, HOTEL_A)).thenReturn(Optional.of(existing(10L)));
        when(roomTypeRepository.existsByHotelIdAndNameIgnoreCaseAndIdNot(HOTEL_A, "Suite", 10L)).thenReturn(true);
        assertThrows(Confict.class, () -> roomTypeService.update(10L, req("Suite", List.of())));
        verify(roomTypeRepository, never()).save(any());
    }

    @Test
    void update_shouldReturn400_whenAmenityWrongScope() {
        when(roomTypeRepository.findByIdAndHotelId(10L, HOTEL_A)).thenReturn(Optional.of(existing(10L)));
        when(amenityRepository.findByIdInAndScope(List.of(5L), AmenityScope.ROOM)).thenReturn(List.of());
        assertThrows(ExceptionMessageArrayList.class, () -> roomTypeService.update(10L, req("Deluxe", List.of(5L))));
        verify(roomTypeRepository, never()).save(any());
    }

    @Test
    void update_samePrice_keepsHotel_andDoesNotRecalculateAveragePrice() {
        RoomType t = existing(10L);
        when(roomTypeRepository.findByIdAndHotelId(10L, HOTEL_A)).thenReturn(Optional.of(t));
        roomTypeService.update(10L, req("Deluxe Renamed", List.of()));
        assertSame(hotelA, t.getHotel());
        assertEquals("Deluxe Renamed", t.getName());
        verify(roomTypeRepository).save(any());
        verify(roomService, never()).recalculateAveragePrice(any());
    }

    // compareTo: 1000000 và 1000000.00 là cùng 1 giá.
    @Test
    void update_samePriceDifferentScale_doesNotRecalculate() {
        when(roomTypeRepository.findByIdAndHotelId(10L, HOTEL_A)).thenReturn(Optional.of(existing(10L)));
        ReqRoomTypeDTO r = req("Deluxe", List.of());
        r.setPrice(new BigDecimal("1000000.00"));
        roomTypeService.update(10L, r);
        verify(roomService, never()).recalculateAveragePrice(any());
    }

    // null = loại phòng cũ chưa có giá: nhập giá lần đầu cũng phải tính lại.
    @Test
    void update_priceChangedOrFirstPrice_recalculatesAveragePrice() {
        RoomType t = existing(10L);
        t.setPrice(null);
        when(roomTypeRepository.findByIdAndHotelId(10L, HOTEL_A)).thenReturn(Optional.of(t));
        roomTypeService.update(10L, req("Deluxe", List.of()));
        ReqRoomTypeDTO r = req("Deluxe", List.of());
        r.setPrice(new BigDecimal("2000000"));
        roomTypeService.update(10L, r);
        assertEquals(new BigDecimal("2000000"), t.getPrice());
        verify(roomService, times(2)).recalculateAveragePrice(HOTEL_A);
    }

    // ---------------- delete ----------------

    @Test
    void delete_shouldReturn409_whenRoomTypeHasRooms() {
        when(roomTypeRepository.findByIdAndHotelId(10L, HOTEL_A)).thenReturn(Optional.of(existing(10L)));
        when(roomRepository.countByRoomTypeId(10L)).thenReturn(2L);
        assertThrows(Confict.class, () -> roomTypeService.delete(10L));
        verify(roomTypeRepository, never()).delete(any(RoomType.class));
        verify(roomService, never()).recalculateAveragePrice(any());
    }

    @Test
    void delete_shouldReturn409_whenRoomTypeHasBookings() {
        when(roomTypeRepository.findByIdAndHotelId(10L, HOTEL_A)).thenReturn(Optional.of(existing(10L)));
        when(roomTypeRepository.countBookingsByRoomTypeId(10L)).thenReturn(1L);
        assertThrows(Confict.class, () -> roomTypeService.delete(10L));
        verify(roomTypeRepository, never()).delete(any(RoomType.class));
    }

    @Test
    void delete_emptyRoomType_isDeleted_andRecalculatesAveragePrice() {
        RoomType t = existing(10L);
        when(roomTypeRepository.findByIdAndHotelId(10L, HOTEL_A)).thenReturn(Optional.of(t));
        roomTypeService.delete(10L);
        verify(roomTypeRepository).delete(t);
        verify(mediaService).deleteAllOfOwner(MediaOwnerType.ROOM_TYPE, 10L);
        verify(roomService).recalculateAveragePrice(HOTEL_A);
    }

    @Test
    void delete_shouldReturn404_forAnotherHotelsRoomType() {
        when(roomTypeRepository.findByIdAndHotelId(10L, HOTEL_A)).thenReturn(Optional.empty());
        assertThrows(NotFound.class, () -> roomTypeService.delete(10L));
        verify(roomTypeRepository, never()).delete(any(RoomType.class));
    }

    // ---------------- public ----------------

    @Test
    void getByHotel_shouldReturn400_whenCheckOutNotAfterCheckIn() {
        LocalDate d = LocalDate.now().plusDays(3);
        assertThrows(ExceptionMessageArrayList.class, () -> roomTypeService.getByHotel(HOTEL_A, d, d));
        assertThrows(ExceptionMessageArrayList.class, () -> roomTypeService.getByHotel(HOTEL_A, d, d.minusDays(1)));
        assertThrows(ExceptionMessageArrayList.class, () -> roomTypeService.getByHotel(HOTEL_A, d, null));
        verifyNoInteractions(roomTypeRepository);
    }

    @Test
    void getByHotel_shouldPassDatesThrough_forAvailability() {
        LocalDate in = LocalDate.now().plusDays(3);
        when(hotelRepository.existsById(HOTEL_A)).thenReturn(true);
        List<RoomType> types = List.of(existing(10L));
        when(roomTypeRepository.findByHotelIdOrderByIdAsc(HOTEL_A)).thenReturn(types);
        roomTypeService.getByHotel(HOTEL_A, in, in.plusDays(2));
        verify(roomService).toRoomTypeDTOs(types, in, in.plusDays(2));
    }
}
