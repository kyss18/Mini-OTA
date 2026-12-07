package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqCreateBookingDTO;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.SePayWebhookResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

// docs/modules/Booking/RoomCalendarTest.md — G (CON), real MySQL. Each worker =
// 1 thread + its own committed transaction (BookingService directly, no JWT ->
// guest flow), like BookingIdempotencyIntegrationTest.
class RoomCalendarConcurrencyIntegrationTest extends RoomCalendarFixture {

    private ReqCreateBookingDTO req(LocalDate in, LocalDate out, Room... rooms) {
        ReqCreateBookingDTO dto = new ReqCreateBookingDTO();
        dto.setRoomIds(Arrays.stream(rooms).map(Room::getId).toList());
        dto.setCheckIn(in);
        dto.setCheckOut(out);
        dto.setGuestFullName("RCal Guest");
        dto.setGuestEmail("rcal-guest@example.com");
        dto.setGuestPhone("0123456789");
        return dto;
    }

    // Runs the tasks together; each result is the return value or the thrown exception.
    private List<Object> race(List<Callable<Object>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Object>> futures = new ArrayList<>();
            for (Callable<Object> task : tasks) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return task.call();
                }));
            }
            start.countDown();
            List<Object> results = new ArrayList<>();
            for (Future<Object> future : futures) {
                try {
                    results.add(future.get(60, TimeUnit.SECONDS));
                } catch (ExecutionException e) {
                    results.add(e.getCause());
                }
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    private static long created(List<Object> results) {
        return results.stream().filter(r -> r instanceof BookingService.CreateResult cr && cr.created()).count();
    }

    private static long replayed(List<Object> results) {
        return results.stream().filter(r -> r instanceof BookingService.CreateResult cr && !cr.created()).count();
    }

    private static long conflicts(List<Object> results) {
        return results.stream().filter(r -> r instanceof Confict).count();
    }

    @Test
    @DisplayName("CON-01 10 threads, same room, same nights -> exactly 1x201, 9x409, one set of rows")
    void con01_tenThreadsSameNights() throws Exception {
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String key = newKey();
            tasks.add(() -> bookingService.create(key, req(D, D.plusDays(3), a)));
        }

        List<Object> results = race(tasks);

        assertEquals(1, created(results), "results: " + results);
        assertEquals(9, conflicts(results), "results: " + results);
        List<Cal> rows = calOfRooms(a);
        assertEquals(range(D, D.plusDays(3)), nights(rows));
        assertEquals(1, rows.stream().map(Cal::bookingRoomId).distinct().count(), rows.toString());
        assertEquals(1, bookingCountForRoom(a));
    }

    @Test
    @DisplayName("CON-02 2 threads, same room, different nights -> both 201")
    void con02_sameRoomDifferentNights() throws Exception {
        String k1 = newKey();
        String k2 = newKey();

        List<Object> results = race(List.of(
                () -> bookingService.create(k1, req(D, D.plusDays(2), a)),
                () -> bookingService.create(k2, req(D.plusDays(2), D.plusDays(4), a))));

        assertEquals(2, created(results), "results: " + results);
        assertEquals(range(D, D.plusDays(4)), nights(calOfRooms(a)));
    }

    // Not in RoomCalendarTest.md: different rooms never compete for the same
    // room lock or calendar row, so concurrent bookings must all succeed.
    @Test
    @DisplayName("CON-EXTRA-01 (not in spec) 3 threads, different rooms, same nights -> all 201, no deadlock")
    void conExtra01_differentRoomsConcurrently() throws Exception {
        for (int round = 0; round < 5; round++) {
            LocalDate in = D.plusDays(round * 3L);
            List<Callable<Object>> tasks = new ArrayList<>();
            for (Room room : List.of(a, b, c)) {
                String key = newKey();
                tasks.add(() -> bookingService.create(key, req(in, in.plusDays(2), room)));
            }

            List<Object> results = race(tasks);

            assertEquals(3, created(results), "round " + round + " results: " + results);
        }
    }

    @Test
    @DisplayName("CON-03 A [a,b], B [b,a], same nights -> no 500, 1x201 + 1x409")
    void con03_reversedRoomOrder() throws Exception {
        for (int round = 0; round < 5; round++) {
            LocalDate in = D.plusDays(round * 3L);
            String k1 = newKey();
            String k2 = newKey();

            List<Object> results = race(List.of(
                    () -> bookingService.create(k1, req(in, in.plusDays(2), a, b)),
                    () -> bookingService.create(k2, req(in, in.plusDays(2), b, a))));

            assertEquals(1, created(results), "round " + round + " results: " + results);
            assertEquals(1, conflicts(results), "round " + round + " results: " + results);
        }
    }

    @Test
    @DisplayName("CON-04 5 threads, same Idempotency-Key -> 1x201 + 4x200, one booking, one set of rows")
    void con04_sameKey() throws Exception {
        String key = newKey();
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            tasks.add(() -> bookingService.create(key, req(D, D.plusDays(3), a)));
        }

        List<Object> results = race(tasks);

        assertEquals(1, created(results), "results: " + results);
        assertEquals(4, replayed(results), "results: " + results);
        assertEquals(1, bookingCountForRoom(a));
        assertEquals(range(D, D.plusDays(3)), nights(calOfRooms(a)));
    }

    @Test
    @DisplayName("CON-05 B books (reclaim) while A's SePay money arrives -> exactly one of (A Completed, B 409) / (B 201, A REFUND_PENDING)")
    void con05_reclaimVsLatePayment() throws Exception {
        int paidWins = 0;
        int reclaimWins = 0;
        for (int round = 0; round < 12; round++) {
            LocalDate in = D.plusDays(round * 3L);
            LocalDate out = in.plusDays(2);
            Long first = book(in, out, a);
            BigDecimal amount = payableOf(first);
            expire(first);
            String key = newKey();
            // Stagger one side a little more every round (payment on even rounds,
            // booking on odd rounds) so both orders are exercised.
            long paymentDelayMs = round % 2 == 0 ? round * 4L : 0;
            long bookingDelayMs = round % 2 == 1 ? round * 4L : 0;

            List<Object> results = race(List.of(
                    () -> {
                        Thread.sleep(bookingDelayMs);
                        return bookingService.create(key, req(in, out, a));
                    },
                    () -> {
                        Thread.sleep(paymentDelayMs);
                        return bookingService.markPaidIfAmountMatches(first, amount);
                    }));

            Object bResult = results.get(0);
            Object aResult = results.get(1);
            PaymentStatus aStatus = statusOf(first);
            boolean bCreated = bResult instanceof BookingService.CreateResult cr && cr.created();
            String ctx = "round " + round + " B=" + bResult + " A=" + aResult + " A status=" + aStatus
                    + " rows=" + calOfRooms(a);

            assertFalse(bResult instanceof Throwable && !(bResult instanceof Confict), "B must be 201 or 409: " + ctx);
            assertFalse(aResult instanceof Throwable, "the SePay webhook must not fail: " + ctx);
            if (aStatus == PaymentStatus.Completed) {
                assertFalse(bCreated, "both hold the room: " + ctx);
                assertEquals(SePayWebhookResult.MARKED_PAID, aResult, ctx);
                List<Cal> rows = calOfBooking(first);
                assertEquals(range(in, out), nights(rows), ctx);
                rows.forEach(r -> assertNull(r.expiresAt(), ctx));
                paidWins++;
            } else {
                assertEquals(PaymentStatus.REFUND_PENDING, aStatus, ctx);
                assertEquals(SePayWebhookResult.REFUND_PENDING, aResult, ctx);
                assertTrue(bCreated, ctx);
                assertTrue(calOfBooking(first).isEmpty(), ctx);
                Long second = ((BookingService.CreateResult) bResult).booking().getBookingId();
                assertEquals(range(in, out), nights(calOfBooking(second)), ctx);
                reclaimWins++;
            }
            // Never two holders of the same night.
            Set<String> seen = new HashSet<>();
            for (Cal row : calOfRooms(a)) {
                assertTrue(seen.add(row.night().toString()), "night held twice: " + ctx);
            }
        }
        System.out.println("CON-05 outcomes: payment first = " + paidWins + ", reclaim first = " + reclaimWins);
    }
}
