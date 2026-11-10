package com.Mini_OTA.rebuild.services.Discount;

import com.Mini_OTA.rebuild.domain.Room;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// DiscountTest.md section 5: BOOK-01..19 through POST /api/v1/bookings
// (current booking body, no discount code). P = 20% on A1, D+1..D+2
// inclusive. F = fixed 150,000/night, scope per case.
@Tag("mysql")
class DiscountBookingIntegrationTest extends DiscountFixture {

    private long createP() throws Exception {
        return create(percent(hotelA, "P", 20, D.plusDays(1), D.plusDays(2), a1));
    }

    private static void noDiscounts(JsonNode booking) {
        for (JsonNode r : booking.get("rooms")) {
            assertTrue(r.get("discounts").isArray(), r.toString());
            assertEquals(0, r.get("discounts").size(), "expected no applied discounts: " + r);
        }
    }

    @Test
    void book01_noDiscount() throws Exception {
        JsonNode b = book(D, D.plusDays(3), a1);
        assertEquals(3, b.get("nights").asInt());
        assertTotals(b, "3000000", "0", "3000000");
        noDiscounts(b);
    }

    @Test
    void book02_percentTwoNights() throws Exception {
        long p = createP();
        JsonNode b = book(D, D.plusDays(3), a1);
        assertTotals(b, "3000000", "400000", "2600000");
        assertApplied(roomLine(b, a1), p, uname("P"), "20", "PERCENT", 2, "400000");
        assertMoney("400000", roomLine(b, a1).get("discountAmount"), "room discountAmount");
        assertMoney("3000000", roomLine(b, a1).get("subtotal"), "room subtotal");
        assertMoney("2600000", roomLine(b, a1).get("total"), "room total");
    }

    @Test
    void book03_checkoutDayNotANight() throws Exception {
        createP();
        JsonNode b = book(D, D.plusDays(1), a1);
        assertTotals(b, "1000000", "0", "1000000");
        noDiscounts(b);
    }

    @Test
    void book04_startDateCounts() throws Exception {
        long p = createP();
        JsonNode b = book(D.plusDays(1), D.plusDays(2), a1);
        assertTotals(b, "1000000", "200000", "800000");
        assertApplied(roomLine(b, a1), p, uname("P"), "20", "PERCENT", 1, "200000");
    }

    @Test
    void book05_endDateCounts() throws Exception {
        long p = createP();
        JsonNode b = book(D.plusDays(2), D.plusDays(3), a1);
        assertTotals(b, "1000000", "200000", "800000");
        assertApplied(roomLine(b, a1), p, uname("P"), "20", "PERCENT", 1, "200000");
    }

    @Test
    void book06_afterEndDate() throws Exception {
        createP();
        JsonNode b = book(D.plusDays(3), D.plusDays(4), a1);
        assertTotals(b, "1000000", "0", "1000000");
        noDiscounts(b);
    }

    @Test
    void book07_inactive() throws Exception {
        Map<String, Object> p = percent(hotelA, "P", 20, D.plusDays(1), D.plusDays(2), a1);
        p.put("active", false);
        create(p);
        JsonNode b = book(D.plusDays(1), D.plusDays(3), a1);
        assertTotals(b, "2000000", "0", "2000000");
        noDiscounts(b);
    }

    @Test
    void book08_otherRoomSameHotel() throws Exception {
        createP();
        JsonNode b = book(D.plusDays(1), D.plusDays(3), a2);
        assertTotals(b, "1000000", "0", "1000000");
        noDiscounts(b);
    }

    @Test
    void book09_otherHotel() throws Exception {
        create(percent(hotelA, "P all A", 20, D.plusDays(1), D.plusDays(2)));
        JsonNode b = book(D.plusDays(1), D.plusDays(3), b1);
        assertTotals(b, "2000000", "0", "2000000");
        noDiscounts(b);
    }

    @Test
    void book10_fixed150k() throws Exception {
        long f = create(fixed(hotelA, "F", 150000, D, D, a1));
        JsonNode b = book(D, D.plusDays(1), a1);
        assertTotals(b, "1000000", "150000", "850000");
        assertApplied(roomLine(b, a1), f, uname("F"), "150000", "FIXED_AMOUNT", 1, "150000");
    }

    @Test
    void book11_fixedAtOrAbovePrice_payableZero() throws Exception {
        long f500 = create(fixed(hotelA, "F500", 500000, D, D, a2));
        long f600 = create(fixed(hotelA, "F600", 600000, D.plusDays(1), D.plusDays(1), a2));

        JsonNode b1 = book(D, D.plusDays(1), a2);
        assertTotals(b1, "500000", "500000", "0");
        assertApplied(roomLine(b1, a2), f500, uname("F500"), "500000", "FIXED_AMOUNT", 1, "500000");

        JsonNode b2 = book(D.plusDays(1), D.plusDays(2), a2);
        assertTotals(b2, "500000", "500000", "0");
        assertApplied(roomLine(b2, a2), f600, uname("F600"), "600000", "FIXED_AMOUNT", 1, "500000");

        // Decision recorded by the implementer: nothing to pay -> Completed.
        assertEquals("Completed", b1.get("paymentStatus").asText());
        assertEquals("Completed", b2.get("paymentStatus").asText());
    }

    @Test
    void book12_roundingPerNight() throws Exception {
        Room cheap = newRoom(hotelA, "A1005", "1005");
        long p = create(percent(hotelA, "P10", 10, D, D.plusDays(1), cheap));
        JsonNode b = book(D, D.plusDays(2), cheap);
        assertTotals(b, "2010", "202", "1808");
        assertApplied(roomLine(b, cheap), p, uname("P10"), "10", "PERCENT", 2, "202");
    }

    @Test
    void book13_bestPerRoom_twoRooms() throws Exception {
        long p = create(percent(hotelA, "P", 20, D.plusDays(1), D.plusDays(2), a1, a2));
        long f = create(fixed(hotelA, "F", 150000, D.plusDays(1), D.plusDays(1), a1, a2));
        JsonNode b = book(D.plusDays(1), D.plusDays(2), a1, a2);
        assertTotals(b, "1500000", "350000", "1150000");
        JsonNode r1 = roomLine(b, a1);
        JsonNode r2 = roomLine(b, a2);
        assertEquals(1, r1.get("discounts").size(), r1.toString());
        assertEquals(1, r2.get("discounts").size(), r2.toString());
        assertApplied(r1, p, uname("P"), "20", "PERCENT", 1, "200000");
        assertApplied(r2, f, uname("F"), "150000", "FIXED_AMOUNT", 1, "150000");
    }

    @Test
    void book14_tie_earlierStartWins_evenWithLargerId() throws Exception {
        long laterStart = create(fixed(hotelA, "later", 200000, D.plusDays(1), D.plusDays(1), a1));
        long earlierStart = create(fixed(hotelA, "earlier", 200000, D, D.plusDays(1), a1));
        assertTrue(earlierStart > laterStart);
        JsonNode b = book(D.plusDays(1), D.plusDays(2), a1);
        JsonNode r = roomLine(b, a1);
        assertEquals(1, r.get("discounts").size(), r.toString());
        assertApplied(r, earlierStart, uname("earlier"), "200000", "FIXED_AMOUNT", 1, "200000");
        assertTotals(b, "1000000", "200000", "800000");
    }

    @Test
    void book15_tie_sameStart_smallerIdWins() throws Exception {
        long first = create(fixed(hotelA, "first", 200000, D, D.plusDays(1), a1));
        long second = create(percent(hotelA, "second", 20, D, D.plusDays(1), a1));
        assertTrue(first < second);
        JsonNode b = book(D, D.plusDays(1), a1);
        JsonNode r = roomLine(b, a1);
        assertEquals(1, r.get("discounts").size(), r.toString());
        assertApplied(r, first, uname("first"), "200000", "FIXED_AMOUNT", 1, "200000");
    }

    @Test
    void book16_twoDiscountsSplitAcrossNights() throws Exception {
        long f = create(fixed(hotelA, "F", 150000, D, D.plusDays(3), a1));
        long p = createP();
        JsonNode b = book(D, D.plusDays(4), a1);
        assertTotals(b, "4000000", "700000", "3300000");
        JsonNode r = roomLine(b, a1);
        assertEquals(2, r.get("discounts").size(), r.toString());
        assertApplied(r, f, uname("F"), "150000", "FIXED_AMOUNT", 2, "300000");
        assertApplied(r, p, uname("P"), "20", "PERCENT", 2, "400000");
    }

    @Test
    void book17_twoRooms_onlyA1Discounted() throws Exception {
        long p = createP();
        JsonNode b = book(D, D.plusDays(3), a1, a2);
        assertTotals(b, "4500000", "400000", "4100000");
        assertMoney("400000", roomLine(b, a1).get("discountAmount"), "A1 discount");
        assertMoney("0", roomLine(b, a2).get("discountAmount"), "A2 discount");
        assertApplied(roomLine(b, a1), p, uname("P"), "20", "PERCENT", 2, "400000");
        assertEquals(0, roomLine(b, a2).get("discounts").size());
    }

    @Test
    void book18_monthBoundary() throws Exception {
        LocalDate today = LocalDate.now();
        int year = today.isBefore(LocalDate.of(today.getYear(), 10, 30)) ? today.getYear() : today.getYear() + 1;
        LocalDate in = LocalDate.of(year, 10, 30);
        LocalDate out = LocalDate.of(year, 11, 2);
        long p = create(percent(hotelA, "Nov", 20, LocalDate.of(year, 11, 1), LocalDate.of(year, 11, 30), a1));
        JsonNode b = book(in, out, a1);
        assertEquals(3, b.get("nights").asInt());
        assertTotals(b, "3000000", "200000", "2800000");
        assertApplied(roomLine(b, a1), p, uname("Nov"), "20", "PERCENT", 1, "200000");
    }

    // Spec: backend applies discounts by itself; the three totals match the
    // pricing; totalAmount = amount the guest actually pays (= payableAmount).
    @Test
    void book19_noCodeInBody_autoApplied_totalAmountIsPayable() throws Exception {
        long p = createP();
        JsonNode b = book(D, D.plusDays(3), a1);
        assertTotals(b, "3000000", "400000", "2600000");
        assertApplied(roomLine(b, a1), p, uname("P"), "20", "PERCENT", 2, "400000");
        assertMoney("2600000", b.get("totalAmount"), "totalAmount (= payableAmount, after discount)");
    }
}
