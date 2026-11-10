package com.Mini_OTA.rebuild.services.Discount;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.BookingRoom;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.util.SePayBookingRef;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// DiscountTest.md section 6: SNAP-01..04, PAY-01..06 (+ a LEGACY fallback
// check for bookings without payableAmount, as defined by the implementer).
// Stripe is mocked via Mockito static on PaymentIntent.create; SePay has no
// outbound call (QR is a URL) and its webhook runs through MockMvc with a
// test API key.
@Tag("mysql")
@TestPropertySource(properties = "sepay.webhook-api-key=" + DiscountSnapshotPaymentIntegrationTest.SEPAY_KEY)
class DiscountSnapshotPaymentIntegrationTest extends DiscountFixture {
    static final String SEPAY_KEY = "dscit-sepay-key";

    @Autowired
    private BookingRepository bookingRepository;

    // P on A1 D+1..D+2 (20%), booking A1 D -> D+3: 3,000,000 / 400,000 / 2,600,000.
    private long createP() throws Exception {
        return create(percent(hotelA, "P", 20, D.plusDays(1), D.plusDays(2), a1));
    }

    private long bookingWith2600000() throws Exception {
        createP();
        JsonNode b = book(D, D.plusDays(3), a1);
        assertTotals(b, "3000000", "400000", "2600000");
        return b.get("bookingId").asLong();
    }

    private String status(long bookingId) {
        return jdbc.queryForObject("SELECT payment_status FROM bookings WHERE id = ?", String.class, bookingId);
    }

    private Resp sepayWebhook(long bookingId, String amount) throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", System.nanoTime());
        m.put("gateway", "MBBank");
        m.put("transactionDate", "2026-11-09 10:00:00");
        m.put("accountNumber", "0000000000");
        m.put("content", "Thanh toan " + SePayBookingRef.format(bookingId));
        m.put("transferType", "in");
        m.put("transferAmount", new BigDecimal(amount));
        m.put("referenceCode", "DSCIT" + System.nanoTime());
        return perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/payment/sepay/webhook")
                .characterEncoding(StandardCharsets.UTF_8)
                .header("Authorization", "Apikey " + SEPAY_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(JSON.writeValueAsString(m)));
    }

    // ------------------------------------------------------------------ SNAP

    @Test
    void snap01_lookupAndMe_returnTotalsAndRoomDetails() throws Exception {
        long p = createP();
        long id = book(D, D.plusDays(3), a1).get("bookingId").asLong();

        JsonNode l = lookup(id);
        assertTotals(l, "3000000", "400000", "2600000");
        assertApplied(roomLine(l, a1), p, uname("P"), "20", "PERCENT", 2, "400000");
        assertMoney("400000", roomLine(l, a1).get("discountAmount"), "room discountAmount");

        Resp me = get("/api/v1/bookings/me", customer);
        assertEquals(200, me.status(), me.toString());
        JsonNode mine = null;
        for (JsonNode b : me.data()) {
            if (b.get("id").asLong() == id) mine = b;
        }
        assertNotNull(mine, "booking missing in /bookings/me: " + me.raw());
        assertTotals(mine, "3000000", "400000", "2600000");
    }

    @Test
    void snap02_editDiscountAfterBooking_oldKeepsSnapshot_newUsesNewConfig() throws Exception {
        long p = createP();
        long oldId = book(D, D.plusDays(3), a1).get("bookingId").asLong();
        String oldState = bookingState(oldId);

        Resp upd = update(admin, p, body(null, uname("P edited"), 10, "PERCENT",
                D.plusDays(5), D.plusDays(6), List.of(a2.getId()), true));
        assertEquals(200, upd.status(), upd.toString());

        assertEquals(oldState, bookingState(oldId));
        JsonNode old = lookup(oldId);
        assertTotals(old, "3000000", "400000", "2600000");
        assertApplied(roomLine(old, a1), p, uname("P"), "20", "PERCENT", 2, "400000");

        JsonNode fresh = book(D.plusDays(5), D.plusDays(7), a2);
        assertTotals(fresh, "1000000", "100000", "900000");
        assertApplied(roomLine(fresh, a2), p, uname("P edited"), "10", "PERCENT", 2, "100000");
    }

    @Test
    void snap03_disableAfterBooking_oldKeepsPrice_newHasNoDiscount() throws Exception {
        Map<String, Object> pAll = percent(hotelA, "P all", 20, D.plusDays(1), D.plusDays(2));
        long p = create(pAll);
        long oldId = book(D, D.plusDays(3), a1).get("bookingId").asLong();
        String oldState = bookingState(oldId);

        pAll.put("active", false);
        assertEquals(200, update(admin, p, pAll).status());

        assertEquals(oldState, bookingState(oldId));
        JsonNode old = lookup(oldId);
        assertTotals(old, "3000000", "400000", "2600000");
        assertApplied(roomLine(old, a1), p, uname("P all"), "20", "PERCENT", 2, "400000");

        JsonNode fresh = book(D.plusDays(1), D.plusDays(3), a2);
        assertTotals(fresh, "1000000", "0", "1000000");
        assertEquals(0, roomLine(fresh, a2).get("discounts").size());
    }

    @Test
    void snap04_deleteDiscounts_bookingsKeepSnapshot() throws Exception {
        long p = createP();
        long single = book(D, D.plusDays(3), a1).get("bookingId").asLong();

        long f = create(fixed(hotelA, "F", 150000, D.plusDays(5), D.plusDays(8), a1));
        long p2 = create(percent(hotelA, "P2", 20, D.plusDays(6), D.plusDays(7), a1));
        JsonNode multiBooking = book(D.plusDays(5), D.plusDays(9), a1);
        long multi = multiBooking.get("bookingId").asLong();
        assertTotals(multiBooking, "4000000", "700000", "3300000");

        String singleState = bookingState(single);
        String multiState = bookingState(multi);

        for (long id : List.of(p, f, p2)) {
            Resp del = delete("/api/v1/discounts/" + id, admin);
            assertEquals(200, del.status(), del.toString());
            assertFalse(discountExists(id));
        }

        assertEquals(singleState, bookingState(single));
        assertEquals(multiState, bookingState(multi));

        JsonNode s = lookup(single);
        assertTotals(s, "3000000", "400000", "2600000");
        assertApplied(roomLine(s, a1), p, uname("P"), "20", "PERCENT", 2, "400000");

        JsonNode m = lookup(multi);
        assertTotals(m, "4000000", "700000", "3300000");
        assertApplied(roomLine(m, a1), f, uname("F"), "150000", "FIXED_AMOUNT", 2, "300000");
        assertApplied(roomLine(m, a1), p2, uname("P2"), "20", "PERCENT", 2, "400000");
    }

    // ------------------------------------------------------------------ PAY

    @Test
    void pay01_stripeAmountIsPayableVnd() throws Exception {
        long id = bookingWith2600000();
        assertStripeAmount(id, 2_600_000L);
    }

    @Test
    void pay02_sepayAmountAndQrArePayable() throws Exception {
        long id = bookingWith2600000();
        assertSePayAmount(id, "2600000");
    }

    @Test
    void pay03_sepayWebhookExactAmount_marksPaid() throws Exception {
        long id = bookingWith2600000();
        assertEquals("Pending", status(id));

        Resp r = sepayWebhook(id, "2600000");
        assertEquals(200, r.status(), r.toString());
        assertEquals("MARKED_PAID", r.body().get("outcome").asText(), r.raw());
        assertEquals("Completed", status(id));
    }

    @Test
    void pay04_sepayWebhookWrongAmount_staysPending() throws Exception {
        long id = bookingWith2600000();
        for (String amount : List.of("2599999", "2600001", "3000000")) {
            Resp r = sepayWebhook(id, amount);
            assertEquals(200, r.status(), r.toString());
            assertEquals("AMOUNT_MISMATCH", r.body().get("outcome").asText(), amount + " -> " + r.raw());
            assertEquals("Pending", status(id), "after transfer of " + amount);
        }
    }

    // Edit, disable, then delete the discount; payment for the old booking still uses the stored payable.
    private long bookingThenMutateDiscount() throws Exception {
        long p = createP();
        long id = book(D, D.plusDays(3), a1).get("bookingId").asLong();
        Map<String, Object> b = body(null, uname("P changed"), 50, "PERCENT", D, D.plusDays(3), List.of(), true);
        assertEquals(200, update(admin, p, b).status());
        assertSePayAmount(id, "2600000");
        b.put("active", false);
        assertEquals(200, update(admin, p, b).status());
        assertSePayAmount(id, "2600000");
        assertEquals(200, delete("/api/v1/discounts/" + p, admin).status());
        return id;
    }

    @Test
    void pay05_sepayUsesStoredPayableAfterDiscountChanges() throws Exception {
        long id = bookingThenMutateDiscount();
        assertSePayAmount(id, "2600000");
    }

    @Test
    void pay05_stripeUsesStoredPayableAfterDiscountChanges() throws Exception {
        long id = bookingThenMutateDiscount();
        assertStripeAmount(id, 2_600_000L);
    }

    @Test
    void pay06_sepayNoDiscount_fullStayGross() throws Exception {
        long id = book(D, D.plusDays(3), a1).get("bookingId").asLong();
        assertSePayAmount(id, "3000000");
    }

    @Test
    void pay06_stripeNoDiscount_fullStayGross() throws Exception {
        long id = book(D, D.plusDays(3), a1).get("bookingId").asLong();
        assertStripeAmount(id, 3_000_000L);
    }

    // LEGACY (implementer-defined fallback): booking without payableAmount ->
    // Σ pricePerNight × nights; lookup and SePay agree on it.
    @Test
    void legacy_nullPayable_fallsBackToPricePerNightTimesNights() throws Exception {
        Booking legacy = new Booking();
        legacy.setUser(customer);
        legacy.setCheckIn(D.plusDays(10));
        legacy.setCheckOut(D.plusDays(13));
        legacy.setAmount(new BigDecimal("3000000"));
        legacy.setBookingDate(LocalDateTime.now());
        legacy.setExpirationTime(LocalDateTime.now().plusHours(1));
        legacy.setPaymentStatus(PaymentStatus.Pending);
        BookingRoom br = new BookingRoom();
        br.setBooking(legacy);
        br.setRoom(a1);
        br.setPricePerNight(new BigDecimal("1000000"));
        legacy.setBookingRooms(new ArrayList<>(List.of(br)));
        long id = bookingRepository.save(legacy).getId();

        JsonNode l = lookup(id);
        assertTotals(l, "3000000", "0", "3000000");
        assertSePayAmount(id, "3000000");
    }
}
