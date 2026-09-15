package com.Mini_OTA.rebuild.services.Room;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.BookingRoom;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDTo;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResUnavailableRange;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// Real DB + real JPQL — the Mockito-based RoomFetchIdUnavailableBookingLocalTest
// stubs findOverlappingByRoom, so it never exercises the actual
// "checkIn < :maxDate AND checkOut > :minDate" overlap predicate. This test
// does, against real Room/Booking rows in a rolled-back transaction.
@SpringBootTest
@Transactional
public class RoomFetchIdUnavailableBookingIntegrationTest {
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private RoomService roomService;

    // The booking window RoomService.fetch_id will compute for this run.
    private final LocalDate minDate = LocalDateTime.now().plusHours(36).toLocalDate();
    private final LocalDate maxDate = LocalDate.now().plusMonths(2);

    private Room newRoom() {
        Room room = new Room();
        room.setName("IT Room " + UUID.randomUUID());
        room.setPrice(new BigDecimal("1000000"));
        room.setCapacity(2);
        room.setThumbnail("https://example.com/it-room.jpg");
        room.setDescription("integration test room");
        room.setAllowSmoking(false);
        room.setAllowPets(false);
        room.setCancellationPolicy(true);
        // hotel left null — fetch_id never dereferences room.getHotel(); Room.hotel
        // is nullable in the schema (Database.md).
        return roomRepository.save(room);
    }

    private Booking newBooking(Room room, LocalDate checkIn, LocalDate checkOut) {
        Booking booking = new Booking();
        booking.setCheckIn(checkIn);
        booking.setCheckOut(checkOut);
        booking.setAmount(new BigDecimal("1000000"));
        booking.setBookingDate(LocalDateTime.now());
        booking.setExpirationTime(LocalDateTime.now().plusHours(1));
        booking.setPaymentStatus(PaymentStatus.Pending);

        BookingRoom bookingRoom = new BookingRoom();
        bookingRoom.setBooking(booking);
        bookingRoom.setRoom(room);
        bookingRoom.setPricePerNight(room.getPrice());
        booking.setBookingRooms(List.of(bookingRoom));

        return bookingRepository.save(booking);
    }

    @Test
    void overlapping_bookings_are_filtered_and_clamped_to_the_window() throws Exception {
        Room room = newRoom();

        // (a) fully before the window -> excluded
        newBooking(room, minDate.minusDays(10), minDate.minusDays(5));
        // (b) straddles minDate -> clamped start = minDate
        newBooking(room, minDate.minusDays(2), minDate.plusDays(1));
        // (c) fully inside -> unchanged
        newBooking(room, minDate.plusDays(5), minDate.plusDays(8));
        // (d) straddles maxDate -> clamped end = maxDate
        newBooking(room, maxDate.minusDays(3), maxDate.plusDays(10));

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            ResRoomDTo dto = roomService.fetch_id(room.getId());

            assertEquals(minDate, dto.getMinDate());
            assertEquals(maxDate, dto.getMaxDate());
            assertFalse(dto.getWishlisted());

            List<ResUnavailableRange> ranges = dto.getUnavailableRanges();
            assertEquals(3, ranges.size(), "booking fully before the window must be excluded");

            // ordered by checkIn
            assertEquals(minDate, ranges.get(0).getStartDate());
            assertEquals(minDate.plusDays(1), ranges.get(0).getEndDate());
            assertEquals(minDate.plusDays(5), ranges.get(1).getStartDate());
            assertEquals(minDate.plusDays(8), ranges.get(1).getEndDate());
            assertEquals(maxDate.minusDays(3), ranges.get(2).getStartDate());
            assertEquals(maxDate, ranges.get(2).getEndDate());
        }
    }

    @Test
    void booking_on_a_different_room_is_not_returned() throws Exception {
        Room room = newRoom();
        Room otherRoom = newRoom();
        newBooking(otherRoom, minDate.plusDays(2), minDate.plusDays(4));

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            ResRoomDTo dto = roomService.fetch_id(room.getId());

            assertTrue(dto.getUnavailableRanges().isEmpty());
        }
    }

    @Test
    void booking_fully_after_maxDate_is_excluded() throws Exception {
        Room room = newRoom();
        newBooking(room, maxDate.plusDays(1), maxDate.plusDays(3));

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            ResRoomDTo dto = roomService.fetch_id(room.getId());

            assertTrue(dto.getUnavailableRanges().isEmpty());
        }
    }
}
