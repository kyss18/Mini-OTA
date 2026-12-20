package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.component.RoomCalendarBackfill;
import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// docs/modules/Booking/RoomCalendarTest.md — H (MIG), real MySQL.
// Legacy bookings are inserted without calendar rows (as before the table
// existed), then RoomCalendarBackfill.run() is called directly. The backfill
// scans the whole database (INSERT IGNORE, idempotent); assertions only look
// at this fixture's rooms.
class RoomCalendarBackfillIntegrationTest extends RoomCalendarFixture {

    @Autowired
    private RoomCalendarBackfill roomCalendarBackfill;

    private Long bookingRoomIdOf(Booking booking) {
        return booking.getBookingRooms().get(0).getId();
    }

    @Test
    @DisplayName("MIG-01 Completed / PROCESSING -> rows with expires_at = NULL")
    void mig01_firmStatuses() {
        Booking completed = insertLegacyBooking(D, D.plusDays(2), PaymentStatus.Completed, LocalDateTime.now().minusDays(1), a);
        Booking processing = insertLegacyBooking(D, D.plusDays(3), PaymentStatus.PROCESSING, LocalDateTime.now().minusDays(1), b);
        assertTrue(calOfRooms(a, b).isEmpty());

        roomCalendarBackfill.run();

        List<Cal> rowsA = calOfBooking(completed.getId());
        assertEquals(range(D, D.plusDays(2)), nights(rowsA));
        rowsA.forEach(r -> {
            assertNull(r.expiresAt(), r.toString());
            assertEquals(bookingRoomIdOf(completed), r.bookingRoomId());
        });
        List<Cal> rowsB = calOfBooking(processing.getId());
        assertEquals(range(D, D.plusDays(3)), nights(rowsB));
        rowsB.forEach(r -> assertNull(r.expiresAt(), r.toString()));
    }

    @Test
    @DisplayName("MIG-02 Pending not expired -> expires_at = expirationTime (with and without booking_room_nights)")
    void mig02_pendingNotExpired() throws Exception {
        // Legacy booking without booking_room_nights: nights generated from check_in..check_out-1.
        Booking legacy = insertLegacyBooking(D, D.plusDays(2), PaymentStatus.Pending, LocalDateTime.now().plusHours(1), a);
        // Booking with booking_room_nights (created through the API), calendar rows removed.
        Long withNights = book(D, D.plusDays(3), b);
        jdbc.update("DELETE FROM room_calendar WHERE room_id = ?", b.getId());

        roomCalendarBackfill.run();

        LocalDateTime legacyExpiration = expirationOf(legacy.getId());
        List<Cal> legacyRows = calOfBooking(legacy.getId());
        assertEquals(range(D, D.plusDays(2)), nights(legacyRows));
        legacyRows.forEach(r -> assertEquals(legacyExpiration, r.expiresAt(), r.toString()));

        LocalDateTime expiration = expirationOf(withNights);
        List<Cal> rows = calOfBooking(withNights);
        assertEquals(range(D, D.plusDays(3)), nights(rows));
        rows.forEach(r -> assertEquals(expiration, r.expiresAt(), r.toString()));
    }

    @Test
    @DisplayName("MIG-03 Cancelled / REFUND_* / expired Pending -> no rows")
    void mig03_nonHoldingStatuses() {
        insertLegacyBooking(D, D.plusDays(2), PaymentStatus.Cancelled, LocalDateTime.now().plusHours(1), a);
        insertLegacyBooking(D.plusDays(2), D.plusDays(4), PaymentStatus.REFUND_PENDING, LocalDateTime.now().plusHours(1), a);
        insertLegacyBooking(D.plusDays(4), D.plusDays(6), PaymentStatus.REFUNDED, LocalDateTime.now().plusHours(1), a);
        insertLegacyBooking(D.plusDays(6), D.plusDays(8), PaymentStatus.Pending, LocalDateTime.now().minusMinutes(1), a);

        roomCalendarBackfill.run();

        assertTrue(calOfRooms(a).isEmpty(), calOfRooms(a).toString());
    }

    @Test
    @DisplayName("MIG-04 run twice -> no error, no duplicates")
    void mig04_idempotent() {
        insertLegacyBooking(D, D.plusDays(2), PaymentStatus.Completed, LocalDateTime.now(), a);
        insertLegacyBooking(D, D.plusDays(3), PaymentStatus.Pending, LocalDateTime.now().plusHours(1), b);

        roomCalendarBackfill.run();
        List<Cal> first = calOfRooms(a, b);
        assertDoesNotThrow(() -> roomCalendarBackfill.run());
        List<Cal> second = calOfRooms(a, b);

        assertEquals(5, first.size(), first.toString());
        assertEquals(first, second);
    }

    @Test
    @DisplayName("MIG-05 legacy double booking of the same (room, night) -> no error, one row kept")
    void mig05_legacyOverlap() {
        Booking one = insertLegacyBooking(D, D.plusDays(2), PaymentStatus.Completed, LocalDateTime.now(), a);
        Booking two = insertLegacyBooking(D.plusDays(1), D.plusDays(3), PaymentStatus.Completed, LocalDateTime.now(), a);

        assertDoesNotThrow(() -> roomCalendarBackfill.run());

        List<Cal> rows = calOfRooms(a);
        assertEquals(range(D, D.plusDays(3)), nights(rows), "one row per night: " + rows);
        assertEquals(1, rows.stream().filter(r -> r.night().equals(D.plusDays(1))).count());
        assertTrue(rows.stream().allMatch(r -> r.bookingRoomId() == bookingRoomIdOf(one) || r.bookingRoomId() == bookingRoomIdOf(two)));
        assertDoesNotThrow(() -> roomCalendarBackfill.run());
        assertEquals(rows, calOfRooms(a));
    }
}
