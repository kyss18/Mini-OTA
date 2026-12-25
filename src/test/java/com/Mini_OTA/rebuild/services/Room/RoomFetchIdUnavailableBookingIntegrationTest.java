package com.Mini_OTA.rebuild.services.Room;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.BookingRoom;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomDetailDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResUnavailableRange;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.service.RoomCalendarService;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// Real DB + real JPQL — the Mockito-based RoomFetchIdUnavailableBookingLocalTest
// stubs RoomCalendarService.findActive. This test seeds real Room/Booking rows
// and their room_calendar rows (RoomCalendarService.hold, as BookingService does;
// docs/modules/Booking/RoomCalendar.md) in a rolled-back transaction, and checks
// the window [minDate, maxDate) and the merging of consecutive nights.
// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
@Transactional
public class RoomFetchIdUnavailableBookingIntegrationTest {
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private RoomService roomService;
    @Autowired
    private HotelRepository hotelRepository;
    @Autowired
    private RoomTypeRepository roomTypeRepository;
    @Autowired
    private RoomCalendarService roomCalendarService;

    // Elasticsearch is not used here; mocked so the context starts without :9200.
    @MockitoBean
    private com.Mini_OTA.rebuild.search.repository.HotelSearchRepository hotelSearchRepository;
    @MockitoBean(name = "checkElasticsearch")
    private CommandLineRunner checkElasticsearch;

    // The booking window RoomService.fetch_id will compute for this run.
    private final LocalDate minDate = LocalDateTime.now().plusHours(36).toLocalDate();
    private final LocalDate maxDate = LocalDate.now().plusMonths(2);

    // Room cần hotel + roomType (NOT NULL); giá/đêm nằm ở RoomType.
    private Room newRoom() {
        Hotel hotel = new Hotel();
        hotel.setName("IT Hotel " + UUID.randomUUID());
        hotel = hotelRepository.save(hotel);

        RoomType type = new RoomType();
        type.setName("IT Type " + UUID.randomUUID());
        type.setPrice(new BigDecimal("1000000"));
        type.setCapacity(2);
        type.setThumbnail("https://example.com/it-room.jpg");
        type.setDescription("integration test room type");
        type.setCancellationPolicy(true);
        type.setHotel(hotel);
        type = roomTypeRepository.save(type);

        Room room = new Room();
        room.setRoomNumber("IT" + UUID.randomUUID().toString().substring(0, 8));
        room.setHotel(hotel);
        room.setRoomType(type);
        return roomRepository.save(room);
    }

    private Booking newBooking(Room room, LocalDate checkIn, LocalDate checkOut) {
        return newBooking(room, checkIn, checkOut, PaymentStatus.Pending, LocalDateTime.now().plusHours(1));
    }

    // Booking + its calendar rows: only statuses that hold the room get rows
    // (Pending -> expires_at = expirationTime, PROCESSING / Completed -> NULL).
    private Booking newBooking(Room room, LocalDate checkIn, LocalDate checkOut,
                               PaymentStatus status, LocalDateTime expirationTime) {
        Booking booking = new Booking();
        booking.setCheckIn(checkIn);
        booking.setCheckOut(checkOut);
        booking.setAmount(new BigDecimal("1000000"));
        booking.setBookingDate(LocalDateTime.now());
        booking.setExpirationTime(expirationTime);
        booking.setPaymentStatus(status);

        BookingRoom bookingRoom = new BookingRoom();
        bookingRoom.setBooking(booking);
        bookingRoom.setRoom(room);
        bookingRoom.setPricePerNight(room.getRoomType().getPrice());
        booking.setBookingRooms(List.of(bookingRoom));

        Booking saved = bookingRepository.saveAndFlush(booking);
        if (status == PaymentStatus.Pending || status == PaymentStatus.PROCESSING || status == PaymentStatus.Completed) {
            roomCalendarService.hold(saved);
        }
        return saved;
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

            ResRoomDetailDTO dto = roomService.findById(room.getId());

            assertEquals(minDate, dto.getMinDate());
            assertEquals(maxDate, dto.getMaxDate());
            assertFalse(dto.getWishlisted());

            List<ResUnavailableRange> ranges = dto.getUnavailableRanges();
            assertEquals(3, ranges.size(), "booking fully before the window must be excluded");

            // ordered by start date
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

            ResRoomDetailDTO dto = roomService.findById(room.getId());

            assertTrue(dto.getUnavailableRanges().isEmpty());
        }
    }

    @Test
    void booking_fully_after_maxDate_is_excluded() throws Exception {
        Room room = newRoom();
        newBooking(room, maxDate.plusDays(1), maxDate.plusDays(3));

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            ResRoomDetailDTO dto = roomService.findById(room.getId());

            assertTrue(dto.getUnavailableRanges().isEmpty());
        }
    }

    // ---- Chỉ booking còn giữ phòng mới chặn ngày (cancelbooking.md) ----

    @Test
    void only_bookings_still_holding_the_room_block_dates() throws Exception {
        Room room = newRoom();
        LocalDateTime future = LocalDateTime.now().plusHours(1);
        LocalDateTime past = LocalDateTime.now().minusMinutes(1);
        // Không chặn: đã huỷ, Pending hết hạn, đã hoàn / chờ hoàn tiền.
        newBooking(room, minDate.plusDays(1), minDate.plusDays(2), PaymentStatus.Cancelled, future);
        newBooking(room, minDate.plusDays(3), minDate.plusDays(4), PaymentStatus.Pending, past);
        newBooking(room, minDate.plusDays(5), minDate.plusDays(6), PaymentStatus.REFUND_PENDING, future);
        newBooking(room, minDate.plusDays(7), minDate.plusDays(8), PaymentStatus.REFUNDED, future);
        // Chặn: Pending còn hạn, PROCESSING, Completed (kể cả đã quá hạn thanh toán).
        newBooking(room, minDate.plusDays(10), minDate.plusDays(11), PaymentStatus.Pending, future);
        newBooking(room, minDate.plusDays(12), minDate.plusDays(13), PaymentStatus.PROCESSING, past);
        newBooking(room, minDate.plusDays(14), minDate.plusDays(15), PaymentStatus.Completed, past);

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            List<ResUnavailableRange> ranges = roomService.findById(room.getId()).getUnavailableRanges();

            assertEquals(3, ranges.size(), "only active bookings block dates: " + ranges);
            assertEquals(minDate.plusDays(10), ranges.get(0).getStartDate());
            assertEquals(minDate.plusDays(12), ranges.get(1).getStartDate());
            assertEquals(minDate.plusDays(14), ranges.get(2).getStartDate());
        }
    }

    @Test
    void cancelling_a_booking_frees_its_dates() throws Exception {
        Room room = newRoom();
        Booking booking = newBooking(room, minDate.plusDays(2), minDate.plusDays(4));

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());
            assertEquals(1, roomService.findById(room.getId()).getUnavailableRanges().size());

            // Every cancel path releases the calendar (RoomCalendar.md mục 4).
            booking.setPaymentStatus(PaymentStatus.Cancelled);
            bookingRepository.save(booking);
            roomCalendarService.release(booking);

            assertTrue(roomService.findById(room.getId()).getUnavailableRanges().isEmpty());
        }
    }

    // Hai booking liền nhau (2->4, 4->6) gộp thành 1 khoảng (RoomCalendar.md mục 5).
    @Test
    void adjacent_bookings_are_merged_into_one_range() throws Exception {
        Room room = newRoom();
        newBooking(room, minDate.plusDays(2), minDate.plusDays(4));
        newBooking(room, minDate.plusDays(4), minDate.plusDays(6), PaymentStatus.Completed, LocalDateTime.now().minusHours(1));

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            List<ResUnavailableRange> ranges = roomService.findById(room.getId()).getUnavailableRanges();

            assertEquals(1, ranges.size(), ranges.toString());
            assertEquals(minDate.plusDays(2), ranges.get(0).getStartDate());
            assertEquals(minDate.plusDays(6), ranges.get(0).getEndDate());
        }
    }
}
