package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.BookingRoom;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomCalendar;
import com.Mini_OTA.rebuild.domain.RoomCalendarId;
import com.Mini_OTA.rebuild.domain.request.Rooms.ReqUnavailableRangesDTO;
import com.Mini_OTA.rebuild.domain.response.Rooms.ResRoomUnavailableRange;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.RoomCalendarRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.service.CaptureTransactionService;
import com.Mini_OTA.rebuild.service.RoomCalendarService;
import com.Mini_OTA.rebuild.service.RoomService;
import com.Mini_OTA.rebuild.util.constant.CaptureStatus;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.SePayWebhookResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// docs/modules/Booking/RoomCalendarTest.md — unit (Mockito) side of CAL / LIFE /
// LATE / READ: RoomCalendarService against a mocked repository, and the callers
// (BookingService SePay, CaptureTransactionService, RoomService) against a
// mocked RoomCalendarService. The DB side is in RoomCalendar*IntegrationTest.
class RoomCalendarLocalTest {
    private static final LocalDate D = LocalDate.now().plusDays(20);

    static Room room(long id) {
        Room room = new Room();
        room.setId(id);
        return room;
    }

    static Booking booking(PaymentStatus status, LocalDate in, LocalDate out, Room... rooms) {
        Booking booking = new Booking();
        booking.setId(7L);
        booking.setPaymentStatus(status);
        booking.setCheckIn(in);
        booking.setCheckOut(out);
        booking.setAmount(new BigDecimal("100.00"));
        booking.setPayableAmount(new BigDecimal("100.00"));
        booking.setExpirationTime(LocalDateTime.now().plusMinutes(15));
        List<BookingRoom> brs = new ArrayList<>();
        long brId = 70;
        for (Room room : rooms) {
            BookingRoom br = new BookingRoom();
            br.setId(brId++);
            br.setBooking(booking);
            br.setRoom(room);
            brs.add(br);
        }
        booking.setBookingRooms(brs);
        return booking;
    }

    static RoomCalendar row(long roomId, LocalDate night) {
        RoomCalendar row = new RoomCalendar();
        row.setId(new RoomCalendarId(roomId, night));
        return row;
    }

    // ------------------------------------------------------------------ RoomCalendarService

    @Nested
    @ExtendWith(MockitoExtension.class)
    class Service {
        @Mock
        RoomCalendarRepository repository;
        @Mock
        RoomRepository roomRepository;
        @InjectMocks
        RoomCalendarService service;

        @SuppressWarnings("unchecked")
        private List<RoomCalendar> captureHold() {
            ArgumentCaptor<List<RoomCalendar>> captor = ArgumentCaptor.forClass(List.class);
            verify(repository).saveAllAndFlush(captor.capture());
            return captor.getValue();
        }

        @Test
        @DisplayName("CAL-01/02 hold: one row per room x night, sorted (room_id, night_date), Pending -> expires_at = expirationTime")
        void hold_pending_rowsPerRoomNight() {
            Booking booking = booking(PaymentStatus.Pending, D, D.plusDays(3), room(9), room(4));

            service.hold(booking);

            List<RoomCalendar> rows = captureHold();
            assertEquals(6, rows.size());
            List<String> keys = rows.stream().map(r -> r.getId().getRoomId() + "@" + r.getId().getNightDate()).toList();
            assertEquals(List.of("4@" + D, "4@" + D.plusDays(1), "4@" + D.plusDays(2),
                    "9@" + D, "9@" + D.plusDays(1), "9@" + D.plusDays(2)), keys);
            for (RoomCalendar r : rows) {
                assertEquals(booking.getExpirationTime(), r.getExpiresAt());
                assertEquals(r.getId().getRoomId(), r.getBookingRoom().getRoom().getId());
                assertTrue(r.isNew(), "must be persisted, never merged over another booking's row");
            }
        }

        @Test
        @DisplayName("CAL-04 hold: Completed (payable <= 0) -> expires_at = NULL")
        void hold_completed_firm() {
            service.hold(booking(PaymentStatus.Completed, D, D.plusDays(2), room(1)));

            captureHold().forEach(r -> assertNull(r.getExpiresAt()));
        }

        @Test
        @DisplayName("CAL-05 hold: no row for the checkOut day")
        void hold_noCheckOutRow() {
            service.hold(booking(PaymentStatus.Pending, D, D.plusDays(1), room(1)));

            List<RoomCalendar> rows = captureHold();
            assertEquals(1, rows.size());
            assertEquals(D, rows.get(0).getId().getNightDate());
        }

        @Test
        @DisplayName("LIFE-03 confirm: true when every room x night was updated")
        void confirm_allRows_true() {
            // Rooms given unsorted: they are locked in id order (same as createLocked).
            Booking booking = booking(PaymentStatus.Pending, D, D.plusDays(3), room(2), room(1));
            when(repository.confirmByBookingRoomIds(List.of(70L, 71L))).thenReturn(6);

            assertTrue(service.confirm(booking));
            InOrder order = Mockito.inOrder(roomRepository, repository);
            order.verify(roomRepository).findAllByIdForUpdate(List.of(1L, 2L));
            order.verify(repository).confirmByBookingRoomIds(List.of(70L, 71L));
        }

        @Test
        @DisplayName("LATE-02 confirm: false when some nights were reclaimed")
        void confirm_missingRows_false() {
            Booking booking = booking(PaymentStatus.Pending, D, D.plusDays(3), room(1), room(2));
            when(repository.confirmByBookingRoomIds(List.of(70L, 71L))).thenReturn(3);

            assertFalse(service.confirm(booking));
        }

        @Test
        @DisplayName("LIFE-02 reopen: expires_at = booking.expirationTime")
        void reopen_usesExpirationTime() {
            Booking booking = booking(PaymentStatus.Pending, D, D.plusDays(3), room(1));

            service.reopen(booking);

            InOrder order = Mockito.inOrder(roomRepository, repository);
            order.verify(roomRepository).findAllByIdForUpdate(List.of(1L));
            order.verify(repository).reopenByBookingRoomIds(List.of(70L), booking.getExpirationTime());
        }

        @Test
        @DisplayName("LIFE-06 release: lock the booking's rooms, then delete by booking_room ids")
        void release_deletesByBooking() {
            service.release(booking(PaymentStatus.Pending, D, D.plusDays(3), room(1)));

            InOrder order = Mockito.inOrder(roomRepository, repository);
            order.verify(roomRepository).findAllByIdForUpdate(List.of(1L));
            order.verify(repository).deleteByBookingRoomIds(List.of(70L));
        }

        @Test
        @DisplayName("RCL-01 reclaimExpired: SELECT expired ids in [checkIn, checkOut), delete each by PK; empty room list -> no query")
        void reclaimExpired_delegatesOrSkips() {
            LocalDateTime now = LocalDateTime.now();
            when(repository.findExpiredIds(List.of(1L), D, D.plusDays(2), now)).thenReturn(List.of(
                    new RoomCalendarId(1L, D), new RoomCalendarId(1L, D.plusDays(1))));
            when(repository.deleteExpiredById(1L, D, now)).thenReturn(1);
            // Row became active again between SELECT and DELETE (guard in the DELETE) -> not counted.
            when(repository.deleteExpiredById(1L, D.plusDays(1), now)).thenReturn(0);

            assertEquals(1, service.reclaimExpired(List.of(1L), D, D.plusDays(2), now));
            assertEquals(0, service.reclaimExpired(List.of(), D, D.plusDays(2), now));
            verify(repository, Mockito.times(1)).findExpiredIds(any(), any(), any(), any());
            verify(repository, Mockito.times(2)).deleteExpiredById(any(), any(), any());
        }

        @Test
        @DisplayName("READ-06 findActive: empty room list -> empty, no query")
        void findActive_emptyRooms() {
            assertTrue(service.findActive(List.of(), D, D.plusDays(1), LocalDateTime.now()).isEmpty());
            verifyNoInteractions(repository);
        }
    }

    // ------------------------------------------------------------------ BookingService (SePay)

    @Nested
    @ExtendWith(MockitoExtension.class)
    class SePay {
        @Mock
        BookingRepository bookingRepository;
        @Mock
        RoomRepository roomRepository;
        @Mock
        com.Mini_OTA.rebuild.repository.UserRepository userRepository;
        @Mock
        com.Mini_OTA.rebuild.repository.BookingRoomRepository bookingRoomRepository;
        @Mock
        com.Mini_OTA.rebuild.util.AuthorizeUtil authorizeUtil;
        @Mock
        TransactionTemplate transactionTemplate;
        @Mock
        RoomCalendarService roomCalendarService;
        @InjectMocks
        BookingService bookingService;

        private Booking pending() {
            Booking booking = booking(PaymentStatus.Pending, D, D.plusDays(2), room(1));
            when(transactionTemplate.execute(any())).thenAnswer(inv ->
                    inv.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
            when(bookingRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(booking));
            return booking;
        }

        @Test
        @DisplayName("LIFE-04 SePay right amount -> confirm, Completed, MARKED_PAID (in one transaction)")
        void rightAmount_confirmsAndCompletes() {
            Booking booking = pending();
            when(roomCalendarService.confirm(booking)).thenReturn(true);

            assertEquals(SePayWebhookResult.MARKED_PAID, bookingService.markPaidIfAmountMatches(7L, new BigDecimal("100.00")));

            assertEquals(PaymentStatus.Completed, booking.getPaymentStatus());
            verify(roomCalendarService, never()).release(any());
            verify(transactionTemplate).execute(any());
        }

        @Test
        @DisplayName("LIFE-05 SePay wrong amount -> calendar untouched, AMOUNT_MISMATCH")
        void wrongAmount_noCalendarChange() {
            Booking booking = pending();

            assertEquals(SePayWebhookResult.AMOUNT_MISMATCH, bookingService.markPaidIfAmountMatches(7L, new BigDecimal("99.00")));

            assertEquals(PaymentStatus.Pending, booking.getPaymentStatus());
            verifyNoInteractions(roomCalendarService);
        }

        @Test
        @DisplayName("LATE-01 SePay after the nights were reclaimed -> REFUND_PENDING + release")
        void reclaimed_refundPendingAndRelease() {
            Booking booking = pending();
            when(roomCalendarService.confirm(booking)).thenReturn(false);

            assertEquals(SePayWebhookResult.REFUND_PENDING, bookingService.markPaidIfAmountMatches(7L, new BigDecimal("100.00")));

            assertEquals(PaymentStatus.REFUND_PENDING, booking.getPaymentStatus());
            InOrder order = Mockito.inOrder(roomCalendarService, bookingRepository);
            order.verify(roomCalendarService).confirm(booking);
            order.verify(bookingRepository).save(booking);
            order.verify(roomCalendarService).release(booking);
        }

        @Test
        @DisplayName("LIFE-11 Cancelled + money -> REFUND_PENDING, calendar untouched")
        void cancelled_noCalendarCall() {
            Booking booking = pending();
            booking.setPaymentStatus(PaymentStatus.Cancelled);

            assertEquals(SePayWebhookResult.REFUND_PENDING, bookingService.markPaidIfAmountMatches(7L, new BigDecimal("100.00")));

            verifyNoInteractions(roomCalendarService);
        }

        @Test
        @DisplayName("LIFE-09 cancelExpired -> Cancelled + release in one transaction")
        void cancelExpired_releases() {
            Booking booking = booking(PaymentStatus.Pending, D, D.plusDays(2), room(1));
            when(bookingRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(booking));
            Mockito.doAnswer(inv -> {
                inv.<java.util.function.Consumer<org.springframework.transaction.TransactionStatus>>getArgument(0).accept(null);
                return null;
            }).when(transactionTemplate).executeWithoutResult(any());

            bookingService.cancelExpired(booking);

            assertEquals(PaymentStatus.Cancelled, booking.getPaymentStatus());
            verify(roomCalendarService).release(booking);
        }

        @Test
        @DisplayName("LIFE-09 cancelExpired: paid meanwhile (Completed under the lock) -> no cancel, no release")
        void cancelExpired_paidMeanwhile_noRelease() {
            Booking stale = booking(PaymentStatus.Pending, D, D.plusDays(2), room(1));
            Booking current = booking(PaymentStatus.Completed, D, D.plusDays(2), room(1));
            when(bookingRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(current));
            Mockito.doAnswer(inv -> {
                inv.<java.util.function.Consumer<org.springframework.transaction.TransactionStatus>>getArgument(0).accept(null);
                return null;
            }).when(transactionTemplate).executeWithoutResult(any());

            bookingService.cancelExpired(stale);

            assertEquals(PaymentStatus.Completed, current.getPaymentStatus());
            verify(bookingRepository, never()).save(any());
            verifyNoInteractions(roomCalendarService);
        }
    }

    // ------------------------------------------------------------------ CaptureTransactionService

    @Nested
    @ExtendWith(MockitoExtension.class)
    class Capture {
        private static final String PI = "pi_1";
        @Mock
        BookingRepository bookingRepository;
        @Mock
        RoomCalendarService roomCalendarService;
        @InjectMocks
        CaptureTransactionService captureTransactionService;

        private Booking locked(PaymentStatus status, CaptureStatus captureStatus) {
            Booking booking = booking(status, D, D.plusDays(2), room(1));
            booking.setStripePaymentId(PI);
            booking.setCaptureStatus(captureStatus);
            when(bookingRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(booking));
            return booking;
        }

        @Test
        @DisplayName("LIFE-01 markProcessing -> confirm")
        void markProcessing_confirms() {
            Booking booking = locked(PaymentStatus.Pending, CaptureStatus.NOT_STARTED);

            assertTrue(captureTransactionService.markProcessing(7L, PI));

            verify(roomCalendarService).confirm(booking);
        }

        @Test
        @DisplayName("LIFE-02 revertToPending -> reopen")
        void revertToPending_reopens() {
            Booking booking = locked(PaymentStatus.PROCESSING, CaptureStatus.NOT_STARTED);

            assertTrue(captureTransactionService.revertToPending(7L, PI));

            verify(roomCalendarService).reopen(booking);
        }

        @Test
        @DisplayName("LIFE-03 finalizePaid with every night -> Completed, no release")
        void finalizePaid_confirmed_completed() {
            Booking booking = locked(PaymentStatus.Pending, CaptureStatus.IN_PROGRESS);
            when(roomCalendarService.confirm(booking)).thenReturn(true);

            assertTrue(captureTransactionService.finalizePaid(7L, PI));

            assertEquals(PaymentStatus.Completed, booking.getPaymentStatus());
            verify(roomCalendarService, never()).release(any());
        }

        @Test
        @DisplayName("LATE-04 finalizePaid with reclaimed nights -> REFUND_PENDING, SUCCEEDED, release")
        void finalizePaid_reclaimed_refundPending() {
            Booking booking = locked(PaymentStatus.PROCESSING, CaptureStatus.IN_PROGRESS);
            when(roomCalendarService.confirm(booking)).thenReturn(false);

            assertTrue(captureTransactionService.finalizePaid(7L, PI));

            assertEquals(PaymentStatus.REFUND_PENDING, booking.getPaymentStatus());
            assertEquals(CaptureStatus.SUCCEEDED, booking.getCaptureStatus());
            verify(roomCalendarService).release(booking);
        }

        @Test
        @DisplayName("LIFE-12 finalizePaid when already Completed -> calendar untouched")
        void finalizePaid_completed_noCalendarCall() {
            locked(PaymentStatus.Completed, CaptureStatus.SUCCEEDED);

            assertFalse(captureTransactionService.finalizePaid(7L, PI));

            verifyNoInteractions(roomCalendarService);
        }

        @Test
        @DisplayName("LIFE-10 cancelIfEligible -> release")
        void cancelIfEligible_releases() {
            Booking booking = locked(PaymentStatus.Pending, CaptureStatus.NOT_STARTED);

            assertTrue(captureTransactionService.cancelIfEligible(7L, PI));

            verify(roomCalendarService).release(booking);
        }

        @Test
        @DisplayName("LIFE-11 finalizePaid on Cancelled -> REFUND_PENDING, calendar untouched")
        void finalizePaid_cancelled_noCalendarCall() {
            locked(PaymentStatus.Cancelled, CaptureStatus.NOT_STARTED);

            assertTrue(captureTransactionService.finalizePaid(7L, PI));

            verifyNoInteractions(roomCalendarService);
        }
    }

    // ------------------------------------------------------------------ RoomService (read API)

    @Nested
    @ExtendWith(MockitoExtension.class)
    class Read {
        @Mock
        RoomRepository roomRepository;
        @Mock
        RoomCalendarService roomCalendarService;
        @InjectMocks
        RoomService roomService;

        private ReqUnavailableRangesDTO req(Long... ids) {
            ReqUnavailableRangesDTO dto = new ReqUnavailableRangesDTO();
            dto.setRoomIds(List.of(ids));
            return dto;
        }

        @Test
        @DisplayName("READ-02/06 POST: consecutive nights merged per room, adjacent bookings joined, free room -> []")
        void post_mergesPerRoom() {
            LocalDate minDate = LocalDateTime.now().plusHours(36).toLocalDate();
            LocalDate maxDate = LocalDate.now().plusMonths(2);
            when(roomRepository.findAllById(anyList())).thenReturn(List.of(room(1), room(2)));
            LocalDate base = minDate.plusDays(8);
            // 8->10 and 10->12 on room 1 (unsorted on purpose) + a gap, room 2 free.
            when(roomCalendarService.findActive(anyList(), eq(minDate), eq(maxDate), any())).thenReturn(List.of(
                    row(1, base.plusDays(3)), row(1, base), row(1, base.plusDays(1)), row(1, base.plusDays(2)),
                    row(1, base.plusDays(6))));

            List<ResRoomUnavailableRange> result = roomService.get_unavailable_ranges(req(1L, 2L, 1L));

            assertEquals(2, result.size(), "one item per distinct roomId");
            for (ResRoomUnavailableRange item : result) {
                List<String> ranges = item.getUnavailableRanges().stream()
                        .map(r -> r.getStartDate() + ".." + r.getEndDate()).toList();
                if (item.getRoomId() == 1L) {
                    assertEquals(List.of(base + ".." + base.plusDays(4), base.plusDays(6) + ".." + base.plusDays(7)), ranges);
                } else {
                    assertEquals(List.of(), ranges);
                }
            }
        }

        @Test
        @DisplayName("READ-07 POST with a missing room -> NotFound, calendar not read")
        void post_missingRoom_notFound() {
            when(roomRepository.findAllById(anyList())).thenReturn(List.of(room(1)));

            assertThrows(com.Mini_OTA.rebuild.domain.NotFound.class, () -> roomService.get_unavailable_ranges(req(1L, 2L)));
            verifyNoInteractions(roomCalendarService);
        }
    }
}
