package com.Mini_OTA.rebuild.services.Room;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.ExceptMessage;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDetailDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResUnavailableRange;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Mockito thuần — stub luôn findOverlappingByRoom nên test này chỉ kiểm tra
// phần tính window + clamp trong bộ nhớ của RoomService.fetch_id. Phần JPQL
// overlap thật nằm ở RoomFetchIdUnavailableBookingIntegrationTest.
@ExtendWith(MockitoExtension.class)
public class RoomFetchIdUnavailableBookingLocalTest {
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private WishlistRepository wishlistRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private RoomTypeRepository roomTypeRepository;
    @InjectMocks
    private RoomService roomService;

    private Room roomWithId(Long id) {
        // roomType NOT NULL trong DB — fetch_id map luôn loại phòng của phòng.
        RoomType type = new RoomType();
        type.setId(100L + id);
        type.setName("Deluxe");
        Room room = new Room();
        room.setId(id);
        room.setRoomNumber("10" + id);
        room.setRoomType(type);
        return room;
    }

    private Booking booking(LocalDate checkIn, LocalDate checkOut) {
        Booking booking = new Booking();
        booking.setCheckIn(checkIn);
        booking.setCheckOut(checkOut);
        return booking;
    }

    @Test
    void computes_window_now_plus_36h_and_now_plus_2_months_with_no_bookings() throws Exception {
        when(roomRepository.findDetail(1L)).thenReturn(Optional.of(roomWithId(1L)));
        when(bookingRepository.findOverlappingByRoom(eq(1L), any(), any(), any())).thenReturn(List.of());

        LocalDate expectedMin = LocalDateTime.now().plusHours(36).toLocalDate();
        LocalDate expectedMax = LocalDate.now().plusMonths(2);

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            ResRoomDetailDTO dto = roomService.fetch_id(1L);

            assertEquals(expectedMin, dto.getMinDate());
            assertEquals(expectedMax, dto.getMaxDate());
            assertTrue(dto.getUnavailableRanges().isEmpty());
            verify(wishlistRepository, never()).existsByRoomAndUser(any(), any());
        }
    }

    @Test
    void clamps_each_booking_to_the_window() throws Exception {
        LocalDate minDate = LocalDateTime.now().plusHours(36).toLocalDate();
        LocalDate maxDate = LocalDate.now().plusMonths(2);

        Booking straddlesMin = booking(minDate.minusDays(3), minDate.plusDays(1));
        Booking inside = booking(minDate.plusDays(5), minDate.plusDays(8));
        Booking straddlesMax = booking(maxDate.minusDays(2), maxDate.plusDays(10));

        when(roomRepository.findDetail(1L)).thenReturn(Optional.of(roomWithId(1L)));
        when(bookingRepository.findOverlappingByRoom(eq(1L), any(), any(), any()))
                .thenReturn(List.of(straddlesMin, inside, straddlesMax));

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            List<ResUnavailableRange> ranges = roomService.fetch_id(1L).getUnavailableRanges();

            assertEquals(3, ranges.size());
            assertEquals(minDate, ranges.get(0).getStartDate());
            assertEquals(minDate.plusDays(1), ranges.get(0).getEndDate());
            assertEquals(minDate.plusDays(5), ranges.get(1).getStartDate());
            assertEquals(minDate.plusDays(8), ranges.get(1).getEndDate());
            assertEquals(maxDate.minusDays(2), ranges.get(2).getStartDate());
            assertEquals(maxDate, ranges.get(2).getEndDate());

            verify(bookingRepository, times(1)).findOverlappingByRoom(eq(1L), any(), any(), any());
        }
    }

    @Test
    void room_not_found_throws_and_never_queries_bookings() {
        when(roomRepository.findDetail(99L)).thenReturn(Optional.empty());

        assertThrows(ExceptMessage.class, () -> roomService.fetch_id(99L));

        verify(bookingRepository, never()).findOverlappingByRoom(any(), any(), any(), any());
    }
}
