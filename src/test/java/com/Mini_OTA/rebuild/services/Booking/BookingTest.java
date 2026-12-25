package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqCreateBookingDTO;
import com.Mini_OTA.rebuild.domain.response.Booking.ResBookingDTO;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.BookingRoomRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.service.RoomCalendarService;
import com.Mini_OTA.rebuild.util.AuthorizeUtil;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.SePayWebhookResult;
import org.junit.jupiter.api.BeforeEach;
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

import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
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
    @Mock
    private TransactionTemplate transactionTemplate;
    @Mock
    private RoomCalendarService roomCalendarService;
    @InjectMocks
    private BookingService bookingService;

    private static final String KEY = "idem-key-1";

    // TransactionTemplate thật cần DB — ở unit test chỉ chạy thẳng callback.
    @BeforeEach
    void runTransactionCallbackInline() {
        lenient().when(transactionTemplate.execute(any())).thenAnswer(invocation ->
                invocation.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
        // cancelExpired chạy trong executeWithoutResult (cùng transaction với release lịch phòng).
        lenient().doAnswer(invocation -> {
            invocation.<java.util.function.Consumer<org.springframework.transaction.TransactionStatus>>getArgument(0).accept(null);
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
    }

    private RoomCalendar calendarRow(Long roomId, LocalDate night) {
        RoomCalendar row = new RoomCalendar();
        row.setId(new RoomCalendarId(roomId, night));
        return row;
    }

    private static final LocalDate TODAY = LocalDate.now();

    private Hotel hotelWithId(Long id) {
        Hotel hotel = new Hotel();
        hotel.setId(id);
        return hotel;
    }

    private Room roomWithId(Long id, Hotel hotel, BigDecimal price) {
        Room room = new Room();
        room.setId(id);
        room.setRoomNumber(String.valueOf(id));
        room.setHotel(hotel);
        // Giá/đêm nằm ở RoomType; tên hiển thị = "<loại phòng> - <số phòng>".
        RoomType type = new RoomType();
        type.setId(100L + id);
        type.setName("Room");
        type.setPrice(price);
        type.setHotel(hotel);
        room.setRoomType(type);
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

        assertThrows(NotFound.class, () -> bookingService.create(KEY, dto));

        verify(roomRepository, never()).findAllByIdForUpdate(any());
    }

    @Test
    void check_in_today_passes_date_validation() {
        // Case 2 — checkIn == today -> ngày hợp lệ, đi tiếp bước sau. Chặn
        // lại ở bước "room not found" (room repo trả rỗng) để chứng minh
        // bước ngày đã PASS mà không cần dựng toàn bộ happy path.
        ReqCreateBookingDTO dto = req(List.of(1L), TODAY, TODAY.plusDays(1));
        when(roomRepository.findAllByIdForUpdate(anyList())).thenReturn(List.of());

        assertThrows(NotFound.class, () -> bookingService.create(KEY, dto));

        verify(roomRepository).findAllByIdForUpdate(anyList());
    }

    // ---- Requirement 2: all requested rooms must exist ----

    @Test
    void throws_when_a_requested_room_does_not_exist() {
        Room room1 = roomWithId(1L, hotelWithId(1L), new BigDecimal("100"));
        ReqCreateBookingDTO dto = req(List.of(1L, 2L), TODAY.plusDays(5), TODAY.plusDays(8));
        when(roomRepository.findAllByIdForUpdate(anyList())).thenReturn(List.of(room1));

        NotFound ex = assertThrows(NotFound.class, () -> bookingService.create(KEY, dto));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.contains("2")));

        verify(roomCalendarService, never()).findActive(any(), any(), any(), any());
    }

    // ---- Requirement 2: all requested rooms must be in the same hotel ----

    @Test
    void throws_when_rooms_belong_to_different_hotels() {
        Room room1 = roomWithId(1L, hotelWithId(1L), new BigDecimal("100"));
        Room room2 = roomWithId(2L, hotelWithId(2L), new BigDecimal("150"));
        ReqCreateBookingDTO dto = req(List.of(1L, 2L), TODAY.plusDays(5), TODAY.plusDays(8));
        when(roomRepository.findAllByIdForUpdate(anyList())).thenReturn(List.of(room1, room2));

        assertThrows(NotFound.class, () -> bookingService.create(KEY, dto));

        verify(roomCalendarService, never()).findActive(any(), any(), any(), any());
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
        when(roomRepository.findAllByIdForUpdate(anyList())).thenReturn(List.of(room1, room2, room3));

        // Room 2 có 2 đêm bị giữ trong lịch -> 1 lỗi cho phòng 2 (không lặp theo đêm).
        when(roomCalendarService.findActive(any(), any(), any(), any()))
                .thenReturn(List.of(calendarRow(2L, TODAY.plusDays(7)), calendarRow(2L, TODAY.plusDays(8))));

        Confict ex = assertThrows(Confict.class, () -> bookingService.create(KEY, dto));
        assertEquals(List.of("Room 2 is not available for the selected dates"), ex.getErrors());

        verify(bookingRepository, never()).saveAndFlush(any());
        verify(roomCalendarService, never()).hold(any());
    }

    @Test
    void creates_a_multi_room_booking_when_all_rooms_are_free() {
        // Case 12 in the spec: rooms [1,2,3], all free (or only cancelled
        // overlaps, which never have room_calendar rows)
        // -> one Booking with three BookingRoom records.
        Hotel hotel = hotelWithId(1L);
        Room room1 = roomWithId(1L, hotel, new BigDecimal("150.00"));
        Room room2 = roomWithId(2L, hotel, new BigDecimal("180.00"));
        Room room3 = roomWithId(3L, hotel, new BigDecimal("150.00"));
        ReqCreateBookingDTO dto = req(List.of(1L, 2L, 3L), TODAY.plusDays(6), TODAY.plusDays(11));
        dto.setGuestFullName("Guest");
        dto.setGuestEmail("guest@example.com");
        dto.setGuestPhone("0123456789");

        when(roomRepository.findAllByIdForUpdate(anyList())).thenReturn(List.of(room1, room2, room3));
        when(roomCalendarService.findActive(any(), any(), any(), any())).thenReturn(List.of());
        when(bookingRepository.saveAndFlush(any())).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setId(100L);
            return booking;
        });

        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin).thenReturn(Optional.empty());

            ResBookingDTO res = bookingService.create(KEY, dto).booking();

            assertEquals(100L, res.getBookingId());
            // (150 + 180 + 150) x 5 đêm — giống số tiền charge ở StripePayment.
            assertEquals(new BigDecimal("2400.00"), res.getTotalAmount());
            assertEquals(3, res.getRooms().size());
            assertEquals("Room - 2", res.getRooms().get(1).getRoomName());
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
        // cancelExpired khoá lại booking (FOR UPDATE) và kiểm tra trạng thái hiện tại.
        when(bookingRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(booking));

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
        when(bookingRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(booking));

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
        when(bookingRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(booking));

        SePayWebhookResult result = bookingService.markPaidIfAmountMatches(1L, new BigDecimal("200.00"));

        assertEquals(SePayWebhookResult.REFUND_PENDING, result);
        assertEquals(PaymentStatus.REFUND_PENDING, booking.getPaymentStatus());
        verify(bookingRepository).save(booking);
    }

    // ===== Idempotency-Key (docs/modules/Booking/Idempotency.md) =====

    private Booking existingBooking(User owner, String guestEmail, PaymentStatus status, LocalDateTime expiration) {
        Room room1 = roomWithId(1L, hotelWithId(1L), new BigDecimal("100"));
        Booking booking = new Booking();
        booking.setId(50L);
        booking.setIdempotencyKey(KEY);
        booking.setUser(owner);
        booking.setGuestEmail(guestEmail);
        booking.setCheckIn(TODAY.plusDays(5));
        booking.setCheckOut(TODAY.plusDays(7));
        booking.setAmount(new BigDecimal("200"));
        booking.setPaymentStatus(status);
        booking.setExpirationTime(expiration);
        BookingRoom bookingRoom = new BookingRoom();
        bookingRoom.setBooking(booking);
        bookingRoom.setRoom(room1);
        bookingRoom.setPricePerNight(room1.getRoomType().getPrice());
        booking.setBookingRooms(new java.util.ArrayList<>(List.of(bookingRoom)));
        when(bookingRepository.findByIdempotencyKey(KEY)).thenReturn(Optional.of(booking));
        return booking;
    }

    private User userWithId(Long id) {
        User user = new User();
        user.setId(id);
        user.setEmail("u" + id + "@x.com");
        return user;
    }

    private ReqCreateBookingDTO sameRequest() {
        ReqCreateBookingDTO dto = req(List.of(1L), TODAY.plusDays(5), TODAY.plusDays(7));
        dto.setGuestFullName("Guest");
        dto.setGuestEmail("guest@example.com");
        dto.setGuestPhone("0123456789");
        return dto;
    }

    private <T> T asUser(User user, java.util.function.Supplier<T> call) {
        try (MockedStatic<JwtUtils> jwtMock = Mockito.mockStatic(JwtUtils.class)) {
            jwtMock.when(JwtUtils::getCurrentUserLogin)
                    .thenReturn(user == null ? Optional.empty() : Optional.of(user.getEmail()));
            if (user != null) {
                when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
            }
            return call.get();
        }
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.NullAndEmptySource
    @org.junit.jupiter.params.provider.ValueSource(strings = {"   "})
    void missing_idempotency_key_is_400(String key) {
        assertThrows(ExceptionMessageArrayList.class, () -> bookingService.create(key, sameRequest()));
        verify(roomRepository, never()).findAllByIdForUpdate(any());
    }

    @Test
    void too_long_idempotency_key_is_400() {
        assertThrows(ExceptionMessageArrayList.class, () -> bookingService.create("k".repeat(101), sameRequest()));
    }

    @Test
    void new_key_creates_booking_with_key_201() {
        Room room1 = roomWithId(1L, hotelWithId(1L), new BigDecimal("100"));
        when(roomRepository.findAllByIdForUpdate(anyList())).thenReturn(List.of(room1));
        when(bookingRepository.saveAndFlush(any())).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setId(100L);
            return booking;
        });

        BookingService.CreateResult result = asUser(null, () -> bookingService.create(KEY, sameRequest()));

        assertTrue(result.created());
        org.mockito.ArgumentCaptor<Booking> saved = org.mockito.ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).saveAndFlush(saved.capture());
        assertEquals(KEY, saved.getValue().getIdempotencyKey());
        assertNotNull(result.booking().getGuestAccessToken());
    }

    @Test
    void same_user_same_request_not_expired_returns_old_booking_200() {
        User owner = userWithId(7L);
        existingBooking(owner, null, PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));

        BookingService.CreateResult result = asUser(owner, () -> bookingService.create(KEY, sameRequest()));

        assertFalse(result.created());
        assertEquals(50L, result.booking().getBookingId());
        assertNull(result.booking().getGuestAccessToken());
        verify(roomRepository, never()).findAllByIdForUpdate(any());
        verify(bookingRepository, never()).saveAndFlush(any());
    }

    @Test
    void replay_ignores_room_id_order_and_duplicates() {
        User owner = userWithId(7L);
        existingBooking(owner, null, PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));
        ReqCreateBookingDTO dto = req(List.of(1L, 1L), TODAY.plusDays(5), TODAY.plusDays(7));

        assertFalse(asUser(owner, () -> bookingService.create(KEY, dto)).created());
    }

    @Test
    void paid_booking_past_expiration_still_replays_200() {
        User owner = userWithId(7L);
        existingBooking(owner, null, PaymentStatus.Completed, LocalDateTime.now().minusHours(1));

        assertFalse(asUser(owner, () -> bookingService.create(KEY, sameRequest())).created());
    }

    @Test
    void different_user_is_403() {
        existingBooking(userWithId(7L), null, PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));

        assertThrows(Forbidden.class, () -> asUser(userWithId(8L), () -> bookingService.create(KEY, sameRequest())));
    }

    @Test
    void guest_replaying_user_booking_is_403() {
        existingBooking(userWithId(7L), null, PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));

        assertThrows(Forbidden.class, () -> asUser(null, () -> bookingService.create(KEY, sameRequest())));
    }

    @Test
    void user_replaying_guest_booking_is_403() {
        existingBooking(null, "guest@example.com", PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));

        assertThrows(Forbidden.class, () -> asUser(userWithId(7L), () -> bookingService.create(KEY, sameRequest())));
    }

    @Test
    void guest_with_different_email_is_403() {
        existingBooking(null, "other@example.com", PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));

        assertThrows(Forbidden.class, () -> asUser(null, () -> bookingService.create(KEY, sameRequest())));
    }

    @Test
    void guest_replay_issues_fresh_access_token_200() {
        Booking booking = existingBooking(null, "Guest@Example.com", PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));
        booking.setGuestAccessTokenHash("old-hash");
        when(bookingRepository.save(booking)).thenReturn(booking);

        BookingService.CreateResult result = asUser(null, () -> bookingService.create(KEY, sameRequest()));

        assertFalse(result.created());
        String token = result.booking().getGuestAccessToken();
        assertNotNull(token);
        assertEquals(com.Mini_OTA.rebuild.util.HashUtils.sha256Hex(token), booking.getGuestAccessTokenHash());
    }

    @Test
    void same_user_different_rooms_is_422() {
        User owner = userWithId(7L);
        existingBooking(owner, null, PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));
        ReqCreateBookingDTO dto = req(List.of(1L, 2L), TODAY.plusDays(5), TODAY.plusDays(7));

        assertThrows(UnprocessableEntity.class, () -> asUser(owner, () -> bookingService.create(KEY, dto)));
    }

    @Test
    void same_user_different_dates_is_422() {
        User owner = userWithId(7L);
        existingBooking(owner, null, PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));
        ReqCreateBookingDTO dto = req(List.of(1L), TODAY.plusDays(5), TODAY.plusDays(8));

        assertThrows(UnprocessableEntity.class, () -> asUser(owner, () -> bookingService.create(KEY, dto)));
    }

    @Test
    void same_request_expired_pending_is_410() {
        User owner = userWithId(7L);
        existingBooking(owner, null, PaymentStatus.Pending, LocalDateTime.now().minusMinutes(1));

        assertThrows(Gone.class, () -> asUser(owner, () -> bookingService.create(KEY, sameRequest())));
    }

    @Test
    void same_request_cancelled_is_410() {
        User owner = userWithId(7L);
        existingBooking(owner, null, PaymentStatus.Cancelled, LocalDateTime.now().plusMinutes(10));

        assertThrows(Gone.class, () -> asUser(owner, () -> bookingService.create(KEY, sameRequest())));
    }

    // Request cùng key commit trong lúc request này chờ khoá room -> replay,
    // KHÔNG check overlap (sẽ đụng chính booking đó -> 409 sai).
    @Test
    void key_committed_while_waiting_for_room_lock_replays_200() {
        User owner = userWithId(7L);
        Booking winner = existingBooking(owner, null, PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));
        when(bookingRepository.findByIdempotencyKey(KEY))
                .thenReturn(Optional.empty(), Optional.of(winner), Optional.of(winner));
        when(roomRepository.findAllByIdForUpdate(anyList()))
                .thenReturn(List.of(roomWithId(1L, hotelWithId(1L), new BigDecimal("100"))));

        BookingService.CreateResult result = asUser(owner, () -> bookingService.create(KEY, sameRequest()));

        assertFalse(result.created());
        verify(roomCalendarService, never()).findActive(any(), any(), any(), any());
        verify(bookingRepository, never()).saveAndFlush(any());
    }

    // UNIQUE idempotency_key bị request song song (khác phòng) chiếm trước ->
    // đọc lại theo key -> verify -> ở đây khác phòng nên 422.
    @Test
    void unique_violation_refetches_and_verifies() {
        User owner = userWithId(7L);
        Booking winner = existingBooking(owner, null, PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));
        when(bookingRepository.findByIdempotencyKey(KEY))
                .thenReturn(Optional.empty(), Optional.empty(), Optional.of(winner));
        Hotel hotel = hotelWithId(1L);
        when(roomRepository.findAllByIdForUpdate(anyList()))
                .thenReturn(List.of(roomWithId(1L, hotel, new BigDecimal("100")), roomWithId(2L, hotel, new BigDecimal("100"))));
        when(bookingRepository.saveAndFlush(any()))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("Duplicate entry for idempotency_key"));
        ReqCreateBookingDTO dto = req(List.of(1L, 2L), TODAY.plusDays(5), TODAY.plusDays(7));

        assertThrows(UnprocessableEntity.class, () -> asUser(owner, () -> bookingService.create(KEY, dto)));
    }

    // RoomCalendar.md mục 3.4: lỗi ràng buộc không liên quan key (vd. đụng PK
    // room_calendar) -> 409, không 500.
    @Test
    void other_integrity_violation_is_409() {
        when(roomRepository.findAllByIdForUpdate(anyList()))
                .thenReturn(List.of(roomWithId(1L, hotelWithId(1L), new BigDecimal("100"))));
        when(bookingRepository.saveAndFlush(any()))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("other constraint"));

        Confict ex = assertThrows(Confict.class,
                () -> asUser(null, () -> bookingService.create(KEY, sameRequest())));
        assertEquals(List.of("Room is not available for the selected dates"), ex.getErrors());
    }

    @Test
    void overlap_query_receives_current_time_to_ignore_expired_pending() {
        when(roomRepository.findAllByIdForUpdate(anyList()))
                .thenReturn(List.of(roomWithId(1L, hotelWithId(1L), new BigDecimal("100"))));
        when(bookingRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        LocalDateTime before = LocalDateTime.now();

        asUser(null, () -> bookingService.create(KEY, sameRequest()));

        org.mockito.ArgumentCaptor<LocalDateTime> now = org.mockito.ArgumentCaptor.forClass(LocalDateTime.class);
        org.mockito.ArgumentCaptor<LocalDateTime> reclaimNow = org.mockito.ArgumentCaptor.forClass(LocalDateTime.class);
        org.mockito.InOrder order = Mockito.inOrder(roomCalendarService, bookingRepository);
        order.verify(roomCalendarService).reclaimExpired(any(), any(), any(), reclaimNow.capture());
        order.verify(roomCalendarService).findActive(any(), any(), any(), now.capture());
        order.verify(bookingRepository).saveAndFlush(any());
        order.verify(roomCalendarService).hold(any());
        assertFalse(now.getValue().isBefore(before));
        assertEquals(reclaimNow.getValue(), now.getValue());
    }

    // ===== Lock failure retry (BookingService.createWithLockRetry, RoomCalendar fix round 1) =====

    private org.mockito.stubbing.Answer<Object> runCallback() {
        return invocation -> invocation.<TransactionCallback<?>>getArgument(0).doInTransaction(null);
    }

    private static org.springframework.dao.CannotAcquireLockException deadlock() {
        return new org.springframework.dao.CannotAcquireLockException("Deadlock found when trying to get lock");
    }

    @Test
    void LOCK_01_firstAttemptDeadlocks_retrySucceeds_201() {
        org.mockito.Mockito.doThrow(deadlock()).doAnswer(runCallback()).when(transactionTemplate).execute(any());
        when(roomRepository.findAllByIdForUpdate(anyList()))
                .thenReturn(List.of(roomWithId(1L, hotelWithId(1L), new BigDecimal("100"))));
        when(bookingRepository.saveAndFlush(any())).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setId(100L);
            return booking;
        });

        BookingService.CreateResult result = asUser(null, () -> bookingService.create(KEY, sameRequest()));

        assertTrue(result.created());
        assertEquals(100L, result.booking().getBookingId());
        verify(transactionTemplate, org.mockito.Mockito.times(2)).execute(any());
        verify(bookingRepository, org.mockito.Mockito.times(1)).saveAndFlush(any());
    }

    @Test
    void LOCK_02_bothAttemptsDeadlock_409() {
        org.mockito.Mockito.doThrow(deadlock()).doThrow(deadlock()).when(transactionTemplate).execute(any());

        Confict ex = assertThrows(Confict.class, () -> asUser(null, () -> bookingService.create(KEY, sameRequest())));

        assertEquals(List.of("Room is being booked by another request, please try again"), ex.getErrors());
        verify(transactionTemplate, org.mockito.Mockito.times(2)).execute(any());
        verify(bookingRepository, never()).saveAndFlush(any());
    }

    @Test
    void LOCK_03_firstAttemptDeadlocks_keyNowExists_replays200() {
        User owner = userWithId(7L);
        Booking winner = existingBooking(owner, null, PaymentStatus.Pending, LocalDateTime.now().plusMinutes(10));
        // 1st: initial check (no booking yet); 2nd: re-check after the lock failure; 3rd: replay read.
        when(bookingRepository.findByIdempotencyKey(KEY))
                .thenReturn(Optional.empty(), Optional.of(winner), Optional.of(winner));
        // 1st execute = createLocked (deadlock); 2nd execute = replay transaction (no createLocked retry).
        org.mockito.Mockito.doThrow(deadlock()).doAnswer(runCallback()).when(transactionTemplate).execute(any());

        BookingService.CreateResult result = asUser(owner, () -> bookingService.create(KEY, sameRequest()));

        assertFalse(result.created());
        assertEquals(50L, result.booking().getBookingId());
        verify(transactionTemplate, org.mockito.Mockito.times(2)).execute(any());
        verify(roomRepository, never()).findAllByIdForUpdate(any());
        verify(bookingRepository, never()).saveAndFlush(any());
    }
}
