package com.Mini_OTA.rebuild.services.Room;

import com.Mini_OTA.rebuild.domain.NotFound;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDetailDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomPaginate;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.WishlistRepository;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class RoomGetAllFromHotelLocalTest {
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private HotelRepository hotelRepository;
    @Mock
    private WishlistRepository wishlistRepository;
    @InjectMocks
    private RoomService roomService;

    private Room roomWithId(Long id) {
        Room room = new Room();
        room.setId(id);
        return room;
    }

    @Test
    void hotel_not_found_throws_NotFound() {
        Pageable pageable = PageRequest.of(0, 10);
        when(hotelRepository.existsById(99L)).thenReturn(false);

        assertThrows(NotFound.class, () -> roomService.get_rooms_from_hotel(99L, pageable));

        verify(roomRepository, never()).findRoomsByHotelId(any(), any());
    }

    @Test
    void anonymous_caller_gets_wishlisted_false_for_every_room() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Room> page = new PageImpl<>(List.of(roomWithId(10L), roomWithId(20L)), pageable, 2);
        when(hotelRepository.existsById(1L)).thenReturn(true);
        when(roomRepository.findRoomsByHotelId(eq(1L), any())).thenReturn(page);

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            ResRoomPaginate res = roomService.get_rooms_from_hotel(1L, pageable);

            assertEquals(2, res.getResult().size());
            assertFalse(res.getResult().get(0).getWishlisted());
            assertFalse(res.getResult().get(1).getWishlisted());
            verify(wishlistRepository, never()).findRoomIdsByUserId(any());
        }
    }

    @Test
    void authenticated_caller_gets_wishlisted_flag_per_room_and_meta() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Room> page = new PageImpl<>(List.of(roomWithId(10L), roomWithId(20L)), pageable, 2);
        when(hotelRepository.existsById(1L)).thenReturn(true);
        when(roomRepository.findRoomsByHotelId(eq(1L), any())).thenReturn(page);

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.of("e@e"));
            jwtMock.when(JwtUtils::getIdUserLogin).thenReturn(1L);
            when(wishlistRepository.findRoomIdsByUserId(1L)).thenReturn(List.of(10L));

            ResRoomPaginate res = roomService.get_rooms_from_hotel(1L, pageable);

            List<ResRoomDetailDTO> rooms = res.getResult();
            assertEquals(10L, rooms.get(0).getId());
            assertTrue(rooms.get(0).getWishlisted());
            assertEquals(20L, rooms.get(1).getId());
            assertFalse(rooms.get(1).getWishlisted());

            assertEquals(1, res.getMeta().getCurrent());
            assertEquals(10, res.getMeta().getPageSize());
            assertEquals(2L, res.getMeta().getTotal());
            assertEquals(1, res.getMeta().getTotalPages());
        }
    }

    @Test
    void hotel_with_no_rooms_returns_empty_result() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Room> page = new PageImpl<>(List.of(), pageable, 0);
        when(hotelRepository.existsById(1L)).thenReturn(true);
        when(roomRepository.findRoomsByHotelId(eq(1L), any())).thenReturn(page);

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            ResRoomPaginate res = roomService.get_rooms_from_hotel(1L, pageable);

            assertTrue(res.getResult().isEmpty());
            assertEquals(0L, res.getMeta().getTotal());
            assertEquals(0, res.getMeta().getTotalPages());
        }
    }
}
