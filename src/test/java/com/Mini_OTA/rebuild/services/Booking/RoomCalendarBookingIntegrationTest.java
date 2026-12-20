package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.repository.DiscountRepository;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

// docs/modules/Booking/RoomCalendarTest.md — A (CAL), B (OVL), C (RCL).
// Through POST /api/v1/bookings (guest, no JWT) on the real MySQL.
class RoomCalendarBookingIntegrationTest extends RoomCalendarFixture {

    @Autowired
    private DiscountRepository discountRepository;

    private String notAvailable(Long roomId) {
        return "Room " + roomId + " is not available for the selected dates";
    }

    // =============================== A. Creating a booking writes the calendar

    @Test
    @DisplayName("CAL-01 one room, 3 nights -> 201, 3 rows with its booking_room_id and expires_at = expirationTime")
    void cal01_oneRoomThreeNights() throws Exception {
        Resp resp = postBooking(D, D.plusDays(3), a);

        assertEquals(201, resp.status(), resp.toString());
        Long id = resp.bookingId();
        List<Cal> rows = calOfBooking(id);
        assertEquals(3, rows.size(), rows.toString());
        Long brId = bookingRoomId(id, a);
        LocalDateTimeAssert.allEqual(expirationOf(id), rows);
        for (Cal row : rows) {
            assertEquals(a.getId(), row.roomId());
            assertEquals(brId, row.bookingRoomId());
        }
        assertEquals(range(D, D.plusDays(3)), nights(rows));
    }

    @Test
    @DisplayName("CAL-02 two rooms, 3 nights -> 6 rows")
    void cal02_twoRoomsThreeNights() throws Exception {
        Long id = book(D, D.plusDays(3), a, b);

        List<Cal> rows = calOfBooking(id);
        assertEquals(6, rows.size(), rows.toString());
        assertEquals(3, calOfBookingRoom(id, a).size());
        assertEquals(3, calOfBookingRoom(id, b).size());
    }

    @Test
    @DisplayName("CAL-03 roomIds [a,a,b] -> only rows of a and b, every night once")
    void cal03_duplicateRoomIds() throws Exception {
        Resp resp = postBooking(newKey(), bookingBody(D, D.plusDays(3), List.of(a.getId(), a.getId(), b.getId())));

        assertEquals(201, resp.status(), resp.toString());
        Long id = resp.bookingId();
        List<Cal> rows = calOfBooking(id);
        assertEquals(6, rows.size(), rows.toString());
        assertEquals(range(D, D.plusDays(3)), nights(calOfBookingRoom(id, a)));
        assertEquals(range(D, D.plusDays(3)), nights(calOfBookingRoom(id, b)));
        Set<Long> roomIds = new HashSet<>();
        rows.forEach(r -> roomIds.add(r.roomId()));
        assertEquals(Set.of(a.getId(), b.getId()), roomIds);
    }

    @Test
    @DisplayName("CAL-04 discount brings payable to 0 -> Completed, rows expires_at = NULL")
    void cal04_payableZero_completedFirmHold() throws Exception {
        Discounts d = new Discounts();
        d.setHotel(hotel);
        d.setName(PREFIX + tag + "_FREE");
        d.setDiscountUnit(DiscountUnit.FIXED_AMOUNT);
        d.setDiscountValue(new BigDecimal("2000000"));
        d.setStartDate(D.minusDays(1));
        d.setEndDate(D.plusDays(5));
        d.setActive(true);
        d.setRooms(new HashSet<>(List.of(a)));
        discountRepository.save(d);

        Resp resp = postBooking(D, D.plusDays(2), a);

        assertEquals(201, resp.status(), resp.toString());
        Long id = resp.bookingId();
        assertEquals(0, payableOf(id).signum(), "payable must be 0");
        assertEquals(PaymentStatus.Completed, statusOf(id));
        List<Cal> rows = calOfBooking(id);
        assertEquals(2, rows.size());
        rows.forEach(r -> assertNull(r.expiresAt(), "Completed booking holds firmly: " + r));
    }

    @Test
    @DisplayName("CAL-05 no row for the checkOut day")
    void cal05_noRowForCheckOut() throws Exception {
        Long id = book(D, D.plusDays(3), a);

        List<LocalDate> nights = nights(calOfBooking(id));
        assertFalse(nights.contains(D.plusDays(3)), nights.toString());
        assertEquals(D.plusDays(2), nights.get(nights.size() - 1));
    }

    @Test
    @DisplayName("CAL-06 errors keep their old codes and write no calendar row")
    void cal06_errorsWriteNothing() throws Exception {
        LocalDate today = LocalDate.now();
        // Wrong dates: check-in in the past / check-out not after check-in -> 404 (NotFound, as before).
        assertEquals(404, postBooking(today.minusDays(1), today.plusDays(2), a).status());
        assertEquals(404, postBooking(D, D, a).status());
        // Room does not exist -> 404.
        assertEquals(404, postBooking(newKey(), bookingBody(D, D.plusDays(2), List.of(a.getId(), 987654321L))).status());
        // Rooms of different hotels -> 404.
        assertEquals(404, postBooking(D, D.plusDays(2), a, x).status());
        // MAINTENANCE -> 409.
        c.setStatus(RoomStatus.MAINTENANCE);
        roomRepository.save(c);
        Resp maintenance = postBooking(D, D.plusDays(2), c);
        assertEquals(409, maintenance.status(), maintenance.toString());
        assertTrue(maintenance.error().contains("under maintenance"), maintenance.toString());
        // Guest without email -> 404 (NotFound, as before).
        Map<String, Object> noEmail = bookingBody(D, D.plusDays(2), a);
        noEmail.remove("guestEmail");
        assertEquals(404, postBooking(newKey(), noEmail).status());

        assertTrue(calOfRooms(a, b, c, x).isEmpty(), "no calendar row may be written: " + calOfRooms(a, b, c, x));
        assertEquals(0, bookingCountForRoom(a) + bookingCountForRoom(c) + bookingCountForRoom(x));
    }

    // =============================== B. Overlap

    @Test
    @DisplayName("OVL-01 A holds nights 1-3, B books 2-4 -> 409 'Room X is not available for the selected dates'")
    void ovl01_overlap409() throws Exception {
        book(D, D.plusDays(3), a);

        Resp resp = postBooking(D.plusDays(1), D.plusDays(4), a);

        assertEquals(409, resp.status(), resp.toString());
        assertEquals("\"" + notAvailable(a.getId()) + "\"", resp.error(), "one message per room, not per night");
    }

    @Test
    @DisplayName("OVL-02 A 1->3, B 3->5 -> 201")
    void ovl02_backToBackAfter() throws Exception {
        book(D, D.plusDays(2), a);

        assertEquals(201, postBooking(D.plusDays(2), D.plusDays(4), a).status());
    }

    @Test
    @DisplayName("OVL-03 A 3->5, B 1->3 -> 201")
    void ovl03_backToBackBefore() throws Exception {
        book(D.plusDays(2), D.plusDays(4), a);

        assertEquals(201, postBooking(D, D.plusDays(2), a).status());
    }

    @Test
    @DisplayName("OVL-04 B with 2 rooms, one overlaps -> 409, B writes 0 rows and no booking")
    void ovl04_partialOverlapRejectsAll() throws Exception {
        book(D, D.plusDays(3), a);

        Resp resp = postBooking(D, D.plusDays(3), a, b);

        assertEquals(409, resp.status(), resp.toString());
        assertTrue(resp.error().contains(notAvailable(a.getId())), resp.toString());
        assertFalse(resp.error().contains(notAvailable(b.getId())), resp.toString());
        assertTrue(calOfRooms(b).isEmpty(), "room b must stay free: " + calOfRooms(b));
        assertEquals(0, bookingCountForRoom(b), "booking B must not exist");
        assertEquals(1, bookingCountForRoom(a));
    }

    @Test
    @DisplayName("OVL-05 A PROCESSING -> 409")
    void ovl05_processingBlocks() throws Exception {
        Long id = book(D, D.plusDays(3), a);
        setStripeIntent(id, "pi_rcalit_" + tag);
        assertTrue(captureTransactionService.markProcessing(id, "pi_rcalit_" + tag));
        expire(id); // even with expirationTime in the past
        jdbc.update("UPDATE room_calendar SET expires_at = NULL WHERE booking_room_id = ?", bookingRoomId(id, a));

        assertEquals(409, postBooking(D.plusDays(1), D.plusDays(2), a).status());
    }

    @Test
    @DisplayName("OVL-06 A Completed -> 409")
    void ovl06_completedBlocks() throws Exception {
        Long id = book(D, D.plusDays(3), a);
        assertEquals(com.Mini_OTA.rebuild.util.constant.SePayWebhookResult.MARKED_PAID,
                bookingService.markPaidIfAmountMatches(id, payableOf(id)));

        assertEquals(409, postBooking(D.plusDays(1), D.plusDays(2), a).status());
    }

    @Test
    @DisplayName("OVL-07 A Cancelled -> 201")
    void ovl07_cancelledDoesNotBlock() throws Exception {
        Long id = book(D, D.plusDays(3), a);
        assertTrue(captureTransactionService.cancelIfEligible(id, null));

        assertEquals(201, postBooking(D, D.plusDays(3), a).status());
    }

    // =============================== C. Reclaiming expired rows

    @Test
    @DisplayName("RCL-01 A Pending expired, no intent; B overlaps -> 201, A's overlapping rows deleted, B's rows written, A still Pending")
    void rcl01_reclaimExpiredWithoutIntent() throws Exception {
        Long first = book(D, D.plusDays(3), a);
        expire(first);

        Resp resp = postBooking(D.plusDays(1), D.plusDays(4), a);

        assertEquals(201, resp.status(), resp.toString());
        Long second = resp.bookingId();
        assertEquals(List.of(D), nights(calOfBooking(first)), "only A's overlapping nights are reclaimed");
        assertEquals(range(D.plusDays(1), D.plusDays(4)), nights(calOfBooking(second)));
        assertEquals(PaymentStatus.Pending, statusOf(first));
    }

    @Test
    @DisplayName("RCL-02 A expired but has stripePaymentId -> 409, A's rows kept")
    void rcl02_expiredWithIntentIsNotReclaimed() throws Exception {
        Long first = book(D, D.plusDays(3), a);
        expire(first);
        setStripeIntent(first, "pi_rcalit_" + tag);

        assertEquals(409, postBooking(D.plusDays(1), D.plusDays(4), a).status());
        assertEquals(3, calOfBooking(first).size());
    }

    @Test
    @DisplayName("RCL-03 A not expired -> 409")
    void rcl03_notExpiredBlocks() throws Exception {
        Long first = book(D, D.plusDays(3), a);

        assertEquals(409, postBooking(D.plusDays(1), D.plusDays(4), a).status());
        assertEquals(3, calOfBooking(first).size());
    }

    @Test
    @DisplayName("RCL-04 A expired on rooms a and c; B books only a -> only A's rows of room a deleted")
    void rcl04_onlyRequestedRoomsReclaimed() throws Exception {
        Long first = book(D, D.plusDays(3), a, c);
        expire(first);

        assertEquals(201, postBooking(D, D.plusDays(3), a).status());

        assertTrue(calOfBookingRoom(first, a).isEmpty());
        assertEquals(range(D, D.plusDays(3)), nights(calOfBookingRoom(first, c)));
    }

    @Test
    @DisplayName("RCL-05 A expired nights 1-5; B books 2-3 -> only nights 2-3 of A deleted")
    void rcl05_onlyRequestedNightsReclaimed() throws Exception {
        Long first = book(D, D.plusDays(5), a);
        expire(first);

        assertEquals(201, postBooking(D.plusDays(1), D.plusDays(3), a).status());

        assertEquals(List.of(D, D.plusDays(3), D.plusDays(4)), nights(calOfBooking(first)));
    }

    // expires_at of every row = bookings.expiration_time (both read back from MySQL).
    static final class LocalDateTimeAssert {
        static void allEqual(java.time.LocalDateTime expected, List<Cal> rows) {
            assertNotNull(expected);
            for (Cal row : rows) {
                assertEquals(expected, row.expiresAt(), "expires_at must equal expirationTime: " + row);
            }
        }
    }
}
