package com.Mini_OTA.rebuild.services.Discount;

import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.util.DiscountPricing;
import com.Mini_OTA.rebuild.util.DiscountPricing.AppliedDiscount;
import com.Mini_OTA.rebuild.util.DiscountPricing.RoomPrice;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DiscountPricingTest {
    private static final LocalDate D = LocalDate.of(2031, 3, 10);

    private final Hotel hotelA = hotel(1L);
    private final RoomType a1 = roomType(11L, hotelA, "1000000");
    private final RoomType a2 = roomType(12L, hotelA, "500000");
    private final RoomType cheap = roomType(13L, hotelA, "1005");

    private static Hotel hotel(long id) {
        Hotel h = new Hotel();
        h.setId(id);
        return h;
    }

    private static RoomType roomType(long id, Hotel hotel, String price) {
        RoomType type = new RoomType();
        type.setId(id);
        type.setPrice(new BigDecimal(price));
        type.setHotel(hotel);
        return type;
    }

    private Discounts discount(long id, DiscountUnit unit, String value, LocalDate start, LocalDate end, RoomType... roomTypes) {
        Discounts d = new Discounts();
        d.setId(id);
        d.setHotel(hotelA);
        d.setName("d" + id);
        d.setActive(true);
        d.setDiscountUnit(unit);
        d.setDiscountValue(new BigDecimal(value));
        d.setStartDate(start);
        d.setEndDate(end);
        d.setRoomTypes(new HashSet<>(Arrays.asList(roomTypes)));
        return d;
    }

    private static void money(String expected, BigDecimal actual, String what) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), what + ": expected " + expected + " got " + actual);
    }

    private static void totals(RoomPrice p, String subtotal, String discount, String total) {
        assertAll(
                () -> money(subtotal, p.subtotal(), "subtotal"),
                () -> money(discount, p.discountAmount(), "discount"),
                () -> money(total, p.total(), "total"));
    }

    private static AppliedDiscount applied(RoomPrice p, Discounts d) {
        return p.applied().stream().filter(a -> a.discount() == d).findFirst()
                .orElseThrow(() -> new AssertionError("discount " + d.getId() + " not applied: " + p.applied()));
    }

    @Test
    void book10_fixed150k_oneNight() {
        Discounts f = discount(1, DiscountUnit.FIXED_AMOUNT, "150000", D, D, a1);
        RoomPrice p = DiscountPricing.priceRoom(a1, D, D.plusDays(1), List.of(f));
        totals(p, "1000000", "150000", "850000");
        assertEquals(1, applied(p, f).nights());
        money("150000", applied(p, f).amount(), "applied amount");
    }

    @Test
    void book11_fixedAtOrAbovePrice_capsAtPrice() {
        Discounts f500 = discount(1, DiscountUnit.FIXED_AMOUNT, "500000", D, D, a2);
        Discounts f600 = discount(2, DiscountUnit.FIXED_AMOUNT, "600000", D, D, a2);
        totals(DiscountPricing.priceRoom(a2, D, D.plusDays(1), List.of(f500)), "500000", "500000", "0");
        totals(DiscountPricing.priceRoom(a2, D, D.plusDays(1), List.of(f600)), "500000", "500000", "0");
    }

    @Test
    void book12_percentRoundsHalfUpPerNight() {
        Discounts p10 = discount(1, DiscountUnit.PERCENT, "10", D, D.plusDays(1), cheap);
        money("101", DiscountPricing.nightAmount(new BigDecimal("1005"), p10), "per night");
        RoomPrice p = DiscountPricing.priceRoom(cheap, D, D.plusDays(2), List.of(p10));
        totals(p, "2010", "202", "1808");
        assertEquals(2, applied(p, p10).nights());
    }

    @Test
    void book13_bestDiscountPerRoomType() {
        Discounts pct = discount(1, DiscountUnit.PERCENT, "20", D.plusDays(1), D.plusDays(2), a1, a2);
        Discounts fix = discount(2, DiscountUnit.FIXED_AMOUNT, "150000", D.plusDays(1), D.plusDays(1), a1, a2);
        RoomPrice r1 = DiscountPricing.priceRoom(a1, D.plusDays(1), D.plusDays(2), List.of(pct, fix));
        RoomPrice r2 = DiscountPricing.priceRoom(a2, D.plusDays(1), D.plusDays(2), List.of(pct, fix));
        totals(r1, "1000000", "200000", "800000");
        totals(r2, "500000", "150000", "350000");
        assertEquals(List.of(pct), r1.applied().stream().map(AppliedDiscount::discount).toList());
        assertEquals(List.of(fix), r2.applied().stream().map(AppliedDiscount::discount).toList());
        money("1500000", r1.subtotal().add(r2.subtotal()), "sum subtotal");
        money("350000", r1.discountAmount().add(r2.discountAmount()), "sum discount");
        money("1150000", r1.total().add(r2.total()), "sum payable");
    }

    @Test
    void book14_tie_earlierStartWinsOverSmallerId() {
        Discounts laterStartSmallId = discount(1, DiscountUnit.FIXED_AMOUNT, "200000", D.plusDays(1), D.plusDays(1), a1);
        Discounts earlierStartBigId = discount(2, DiscountUnit.FIXED_AMOUNT, "200000", D, D.plusDays(1), a1);
        RoomPrice p = DiscountPricing.priceRoom(a1, D.plusDays(1), D.plusDays(2), List.of(laterStartSmallId, earlierStartBigId));
        assertEquals(List.of(earlierStartBigId), p.applied().stream().map(AppliedDiscount::discount).toList());
    }

    @Test
    void nightly_oneEntryPerNight_withChosenDiscount() {
        Discounts f = discount(1, DiscountUnit.FIXED_AMOUNT, "150000", D, D.plusDays(3), a1);
        Discounts p = discount(2, DiscountUnit.PERCENT, "20", D.plusDays(1), D.plusDays(2), a1);
        RoomPrice r = DiscountPricing.priceRoom(a1, D, D.plusDays(4), List.of(f, p));
        assertEquals(4, r.nightly().size());
        String[][] expected = {
                {"150000", "850000"}, {"200000", "800000"}, {"200000", "800000"}, {"150000", "850000"}};
        Discounts[] chosen = {f, p, p, f};
        for (int i = 0; i < 4; i++) {
            DiscountPricing.NightPrice n = r.nightly().get(i);
            assertEquals(D.plusDays(i), n.date(), "night " + i + " date");
            money("1000000", n.price(), "night " + i + " price");
            money(expected[i][0], n.discountAmount(), "night " + i + " discount");
            money(expected[i][1], n.finalPrice(), "night " + i + " final");
            assertSame(chosen[i], n.discount(), "night " + i + " discount");
        }
        BigDecimal sumDiscount = r.nightly().stream().map(DiscountPricing.NightPrice::discountAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal sumFinal = r.nightly().stream().map(DiscountPricing.NightPrice::finalPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        money("700000", sumDiscount, "sum of nightly discount = discountAmount");
        money("3300000", sumFinal, "sum of nightly final = total");
    }

    @Test
    void nightly_noDiscount_finalEqualsPrice_andNullDiscount() {
        RoomPrice r = DiscountPricing.priceRoom(a2, D, D.plusDays(2), List.of());
        assertEquals(2, r.nightly().size());
        for (DiscountPricing.NightPrice n : r.nightly()) {
            money("500000", n.price(), "price");
            money("0", n.discountAmount(), "discount");
            money("500000", n.finalPrice(), "final");
            assertNull(n.discount());
        }
    }

    @Test
    void book15_tie_sameStart_smallerIdWins() {
        Discounts big = discount(9, DiscountUnit.FIXED_AMOUNT, "200000", D, D.plusDays(1), a1);
        Discounts small = discount(3, DiscountUnit.PERCENT, "20", D, D.plusDays(1), a1);
        RoomPrice p = DiscountPricing.priceRoom(a1, D, D.plusDays(1), List.of(big, small));
        assertEquals(List.of(small), p.applied().stream().map(AppliedDiscount::discount).toList());
    }

    @Test
    void book16_fourNights_fixedOuter_percentMiddle() {
        Discounts f = discount(1, DiscountUnit.FIXED_AMOUNT, "150000", D, D.plusDays(3), a1);
        Discounts pct = discount(2, DiscountUnit.PERCENT, "20", D.plusDays(1), D.plusDays(2), a1);
        RoomPrice p = DiscountPricing.priceRoom(a1, D, D.plusDays(4), List.of(f, pct));
        totals(p, "4000000", "700000", "3300000");
        assertEquals(4, p.nights());
        assertEquals(2, applied(p, f).nights());
        money("300000", applied(p, f).amount(), "F amount");
        assertEquals(2, applied(p, pct).nights());
        money("400000", applied(p, pct).amount(), "P amount");
    }

    @Test
    void emptyRoomTypes_appliesToEveryRoomTypeOfTheHotelOnly() {
        Discounts hotelWide = discount(1, DiscountUnit.PERCENT, "20", D, D);
        RoomType otherHotelType = roomType(21L, hotel(2L), "1000000");
        for (RoomType type : List.of(a1, a2, cheap)) {
            assertTrue(DiscountPricing.appliesTo(hotelWide, type, D));
        }
        assertFalse(DiscountPricing.appliesTo(hotelWide, otherHotelType, D));
    }

    @Test
    void listedRoomTypes_appliesOnlyToThem() {
        Discounts onlyA1 = discount(1, DiscountUnit.PERCENT, "20", D, D, a1);
        assertTrue(DiscountPricing.appliesTo(onlyA1, a1, D));
        assertFalse(DiscountPricing.appliesTo(onlyA1, a2, D));
    }
}
