package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqCreateBookingDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResBookingDTO;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.BookingRoomRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.SePayWebhookResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Test cases đối chiếu trực tiếp với docs/modules/Booking/ReverseRemake.md
// (Requirement 2: "Booking Date Validation Test Cases" +
// "Room Booking Availability Test Cases"). Dùng LocalDate.now() thay vì
// hardcode "today = 2026-09-14" như trong spec để test không hỏng theo
// thời gian.
@ExtendWith(MockitoExtension.class)
public class BookingTest {
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BookingRoomRepository bookingRoomRepository;
    @Mock
    private AuthorizeUtil authorizeUtil;
    @InjectMocks
    private BookingService bookingService;

    private static final LocalDate TODAY = LocalDate.now();

    private Hotel hotelWithId(Long id) {
        Hotel hotel = new Hotel();
        hotel.setId(id);
        return hotel;
    }

    private Room roomWithId(Long id, Hotel hotel, BigDecimal price) {
        Room room = new Room();
        room.setId(id);
        room.setName("Room " + id);
        room.setHotel(hotel);
        room.setPrice(price);
        return room;
    }

    private ReqCreateBookingDTO req(List<Long> roomIds, LocalDate checkIn, LocalDate checkOut) {
        ReqCreateBookingDTO dto = new ReqCreateBookingDTO();
        dto.setRoomIds(roomIds);
        dto.setCheckIn(checkIn);
        dto.setCheckOut(checkOut);
        return dto;
    }

    // ---- Requirement 2: Booking Date Validation (cases 4, 5, 6) ----

    static Stream<Arguments> invalidDateCases() {
        LocalDate today = LocalDate.now();
        return Stream.of(
                Arguments.of("check-in is in the past", today.minusDays(1), today.plusDays(6)),
                Arguments.of("check-in and check-out are the same", today.plusDays(6), today.plusDays(6)),
                Arguments.of("check-out is before check-in", today.plusDays(6), today.plusDays(1))
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidDateCases")
    void rejects_invalid_date_ranges(String label, LocalDate checkIn, LocalDate checkOut) {
        ReqCreateBookingDTO dto = req(List.of(1L), checkIn, checkOut);

        assertThrows(NotFound.class, () -> bookingService.create(dto));

        verify(roomRepository, never()).findAllById(any());
    }

    @Test
    void check_in_today_passes_date_validation() {
        // Case 2 — checkIn == today -> ngày hợp lệ, đi tiếp bước sau. Chặn
        // lại ở bước "room not found" (room repo trả rỗng) để chứng minh
        // bước ngày đã PASS mà không cần dựng toàn bộ happy path.
        ReqCreateBookingDTO dto = req(List.of(1L), TODAY, TODAY.plusDays(1));
        when(roomRepository.findAllById(anyList())).thenReturn(List.of());

        assertThrows(NotFound.class, () -> bookingService.create(dto));

        verify(roomRepository).findAllById(anyList());
    }

    // ---- Requirement 2: all requested rooms must exist ----

    @Test
    void throws_when_a_requested_room_does_not_exist() {
        Room room1 = roomWithId(1L, hotelWithId(1L), new BigDecimal("100"));
        ReqCreateBookingDTO dto = req(List.of(1L, 2L), TODAY.plusDays(5), TODAY.plusDays(8));
        when(roomRepository.findAllById(anyList())).thenReturn(List.of(room1));

        NotFound ex = assertThrows(NotFound.class, () -> bookingService.create(dto));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.contains("2")));

        verify(bookingRoomRepository, never()).findOverlappingActiveByRoomIds(any(), any(), any());
    }

    // ---- Requirement 2: all requested rooms must be in the same hotel ----

    @Test
    void throws_when_rooms_belong_to_different_hotels() {
        Room room1 = roomWithId(1L, hotelWithId(1L), new BigDecimal("100"));
        Room room2 = roomWithId(2L, hotelWithId(2L), new BigDecimal("150"));
        ReqCreateBookingDTO dto = req(List.of(1L, 2L), TODAY.plusDays(5), TODAY.plusDays(8));
        when(roomRepository.findAllById(anyList())).thenReturn(List.of(room1, room2));

        assertThrows(NotFound.class, () -> bookingService.create(dto));

        verify(bookingRoomRepository, never()).findOverlappingActiveByRoomIds(any(), any(), any());
    }

    // ---- Requirement 2: room availability (overlap with Pending/Completed bookings) ----

    @Test
    void rejects_entire_booking_when_one_of_several_rooms_conflicts() {
        // Case 11 in the spec: rooms [1,2,3], only room 2 conflicts ->
        // the whole booking is rejected, nothing partially saved.
        Hotel hotel = hotelWithId(1L);
        Room room1 = roomWithId(1L, hotel, new BigDecimal("100"));
        Room room2 = roomWithId(2L, hotel, new BigDecimal("120"));
        Room room3 = roomWithId(3L, hotel, new BigDecimal("90"));
        ReqCreateBookingDTO dto = req(List.of(1L, 2L, 3L), TODAY.plusDays(6), TODAY.plusDays(11));
        when(roomRepository.findAllById(anyList())).thenReturn(List.of(room1, room2, room3));

        BookingRoom conflictingRoom2 = new BookingRoom();
        conflictingRoom2.setRoom(room2);
        when(bookingRoomRepository.findOverlappingActiveByRoomIds(any(), any(), any()))
                .thenReturn(List.of(conflictingRoom2));

        assertThrows(Confict.class, () -> bookingService.create(dto));

        verify(bookingRepository, never()).save(any());
    }

    @Test
    void creates_a_multi_room_booking_when_all_rooms_are_free() {
        // Case 12 in the spec: rooms [1,2,3], all free (or only cancelled
        // overlaps, filtered out by findOverlappingActiveByRoomIds itself)
        // -> one Booking with three BookingRoom records.
        Hotel hotel = hotelWithId(1L);
        Room room1 = roomWithId(1L, hotel, new BigDecimal("150.00"));
        Room room2 = roomWithId(2L, hotel, new BigDecimal("180.00"));
        Room room3 = roomWithId(3L, hotel, new BigDecimal("150.00"));
        ReqCreateBookingDTO dto = req(List.of(1L, 2L, 3L), TODAY.plusDays(6), TODAY.plusDays(11));
        dto.setGuestFullName("Guest");
        dto.setGuestEmail("guest@example.com");
        dto.setGuestPhone("0123456789");

        when(roomRepository.findAllById(anyList())).thenReturn(List.of(room1, room2, room3));
        when(bookingRoomRepository.findOverlappingActiveByRoomIds(any(), any(), any())).thenReturn(List.of());
        when(bookingRepository.save(any())).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setId(100L);
            return booking;
        });

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            ResBookingDTO res = bookingService.create(dto);

            assertEquals(100L, res.getBookingId());
            assertEquals(new BigDecimal("480.00"), res.getTotalAmount());
            assertEquals(3, res.getRooms().size());
            assertEquals("Room 2", res.getRooms().get(1).getRoomName());
            assertEquals(new BigDecimal("180.00"), res.getRooms().get(1).getPricePerNight());
        }
    }

    // ===== CronJobCancelBooking (docs/modules/scheduler/CronJobCancelBooking.md) =====

    private Booking bookingWith(PaymentStatus status, LocalDateTime expirationTime) {
        Booking booking = new Booking();
        booking.setId(1L);
        booking.setPaymentStatus(status);
        booking.setExpirationTime(expirationTime);
        booking.setCheckIn(TODAY.plusDays(1));
        booking.setCheckOut(TODAY.plusDays(3));
        booking.setAmount(new BigDecimal("100.00"));
        return booking;
    }

    @Test
    void ensurePayable_expiredPending_cancelsAndThrowsConflict() {
        Booking booking = bookingWith(PaymentStatus.Pending, LocalDateTime.now().minusMinutes(1));

        assertThrows(Confict.class, () -> bookingService.ensurePayable(booking));
        assertEquals(PaymentStatus.Cancelled, booking.getPaymentStatus());
        verify(bookingRepository).save(booking);
    }

    @Test
    void ensurePayable_expiredWithStripeIntent_throwsConflictButLeavesCancelToCron() {
        // Đã có PaymentIntent — khách có thể đang trả dở, cron hỏi Stripe rồi
        // mới huỷ (docs/modules/scheduler/Cronbookingremake.md).
        Booking booking = bookingWith(PaymentStatus.Pending, LocalDateTime.now().minusMinutes(1));
        booking.setStripePaymentId("pi_123");

        assertThrows(Confict.class, () -> bookingService.ensurePayable(booking));
        assertEquals(PaymentStatus.Pending, booking.getPaymentStatus());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void ensurePayable_cancelled_throwsConflict() {
        Booking booking = bookingWith(PaymentStatus.Cancelled, LocalDateTime.now().plusMinutes(10));

        assertThrows(Confict.class, () -> bookingService.ensurePayable(booking));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void ensurePayable_completed_throwsConflict() {
        Booking booking = bookingWith(PaymentStatus.Completed, LocalDateTime.now().plusMinutes(10));

        assertThrows(Confict.class, () -> bookingService.ensurePayable(booking));
    }

    @Test
    void ensurePayable_validPending_passes() {
        Booking booking = bookingWith(PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));

        assertDoesNotThrow(() -> bookingService.ensurePayable(booking));
        assertEquals(PaymentStatus.Pending, booking.getPaymentStatus());
    }

    @Test
    void cancelExpired_pending_becomesCancelled() {
        Booking booking = bookingWith(PaymentStatus.Pending, LocalDateTime.now().minusMinutes(1));

        bookingService.cancelExpired(booking);

        assertEquals(PaymentStatus.Cancelled, booking.getPaymentStatus());
        verify(bookingRepository).save(booking);
    }

    @Test
    void cancelExpired_completed_untouched() {
        Booking booking = bookingWith(PaymentStatus.Completed, LocalDateTime.now().minusMinutes(1));

        bookingService.cancelExpired(booking);

        assertEquals(PaymentStatus.Completed, booking.getPaymentStatus());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void markPaidIfAmountMatches_cancelled_returnsRefundPending() {
        Booking booking = bookingWith(PaymentStatus.Cancelled, LocalDateTime.now().minusMinutes(1));
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        SePayWebhookResult result = bookingService.markPaidIfAmountMatches(1L, new BigDecimal("200.00"));

        assertEquals(SePayWebhookResult.REFUND_PENDING, result);
        assertEquals(PaymentStatus.REFUND_PENDING, booking.getPaymentStatus());
        verify(bookingRepository).save(booking);
    }
}
