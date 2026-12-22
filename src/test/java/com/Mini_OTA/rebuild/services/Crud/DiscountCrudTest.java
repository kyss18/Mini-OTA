package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.util.DiscountPricing;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

// CrudServicesTest.md §3 — DiscountService, /api/v1/discounts. Admin = hotelId 0.
// managerA = owner of hotel A, managerB = staff of hotel B (both hold DISCOUNT_*).
@Tag("mysql")
class DiscountCrudTest extends CrudFixture {
    private static final String URL = "/api/v1/discounts";

    private LocalDate D;
    private Room a1, a2, b1;

    @BeforeEach
    void rooms() {
        D = DiscountPricing.today().plusDays(30);
        a1 = newRoom(newType(hotelA, "TA1"), "A1");
        a2 = newRoom(newType(hotelA, "TA2"), "A2");
        b1 = newRoom(newType(hotelB, "TB1"), "B1");
    }

    private Map<String, Object> body(String label) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", label == null ? null : uname(label));
        m.put("discountValue", 10);
        m.put("discountUnit", "PERCENT");
        m.put("startDate", D.toString());
        m.put("endDate", D.plusDays(5).toString());
        m.put("roomIds", new ArrayList<>(List.of(a1.getId())));
        m.put("active", true);
        return m;
    }

    private Map<String, Object> adminBody(String label, Object hotelId) {
        Map<String, Object> m = body(label);
        m.put("hotelId", hotelId);
        m.put("roomIds", new ArrayList<>());
        return m;
    }

    private long discountsNamed(String name) {
        return count("SELECT COUNT(*) FROM discounts WHERE name = ?", name);
    }

    private long totalDiscounts() {
        return count("SELECT COUNT(*) FROM discounts");
    }

    private Discounts existing(String label, Room... rooms) {
        return newDiscount(hotelA, label, D, D.plusDays(5), rooms);
    }

    private void assertBad(Resp r, String part) {
        assertError(400, part, r);
        assertTrue(r.body().get("error").isArray(), "discount errors are always an array: " + r);
    }

    // ------------------------------------------------------------------ create

    @Test
    void DC_01_adminCreatesWithValidHotelId_succeeds() throws Exception {
        Resp r = post(URL, admin, adminBody("Admin", hotelB.getId()));
        assertStatus(201, r);
        assertEquals(hotelB.getId(), r.data().get("hotelId").asLong());
        assertEquals(hotelB.getId(), count("SELECT hotel_id FROM discounts WHERE discountid = ?", r.data().get("id").asLong()));
    }

    @Test
    void DC_02_adminWithoutHotelIdOrZero_rejected_notCreated() throws Exception {
        long before = totalDiscounts();
        Map<String, Object> noHotel = adminBody("NoHotel", null);
        noHotel.remove("hotelId");
        // status from code: ExceptionMessageArrayList -> 400 "Hotel is required"
        assertBad(post(URL, admin, noHotel), "Hotel is required");
        assertBad(post(URL, admin, adminBody("Zero", 0)), "Hotel is required");
        assertEquals(before, totalDiscounts());
    }

    @Test
    void DC_03_adminUnknownHotel_rejected_notCreated() throws Exception {
        long before = totalDiscounts();
        // status from code: 400 "This hotel is not exist"
        assertBad(post(URL, admin, adminBody("Ghost", 987_654_321L)), "This hotel is not exist");
        assertEquals(before, totalDiscounts());
    }

    @Test
    void DC_04_ownerSendsOtherHotelId_createdForOwnHotel() throws Exception {
        Map<String, Object> b = body("Own");
        b.put("hotelId", hotelB.getId());
        Resp r = post(URL, managerA, b);
        assertStatus(201, r);
        assertEquals(hotelA.getId(), r.data().get("hotelId").asLong());
        assertEquals(0, count("SELECT COUNT(*) FROM discounts WHERE hotel_id = ?", hotelB.getId()));
    }

    @Test
    void DC_05_blankName_returns400() throws Exception {
        Map<String, Object> b = body(null);
        b.put("name", "   ");
        assertBad(post(URL, managerA, b), "Discount name is required");
        assertEquals(0, count("SELECT COUNT(*) FROM discounts WHERE hotel_id = ?", hotelA.getId()));
    }

    @Test
    void DC_06_name50Ok_51Rejected() throws Exception {
        String base = uname("");
        String n50 = base + "x".repeat(50 - base.length());
        String n51 = base + "y".repeat(51 - base.length());
        Map<String, Object> ok = body(null);
        ok.put("name", n50);
        assertStatus(201, post(URL, managerA, ok));
        Map<String, Object> bad = body(null);
        bad.put("name", n51);
        assertBad(post(URL, managerA, bad), "at most 50 characters");
        assertEquals(0, discountsNamed(n51));
    }

    @Test
    void DC_07_missingUnit_returns400() throws Exception {
        Map<String, Object> b = body("NoUnit");
        b.remove("discountUnit");
        assertBad(post(URL, managerA, b), "Discount unit is required");
        assertEquals(0, discountsNamed(uname("NoUnit")));
    }

    @Test
    void DC_08_percent0_100_minus1_return400() throws Exception {
        for (int v : new int[]{0, 100, -1}) {
            Map<String, Object> b = body("P" + (v < 0 ? "m1" : v));
            b.put("discountValue", v);
            assertBad(post(URL, managerA, b), "between 0 and 100");
        }
        assertEquals(0, count("SELECT COUNT(*) FROM discounts WHERE hotel_id = ?", hotelA.getId()));
    }

    @Test
    void DC_09_percent1_and99_succeed() throws Exception {
        for (int v : new int[]{1, 99}) {
            Map<String, Object> b = body("P" + v);
            b.put("discountValue", v);
            assertStatus(201, post(URL, managerA, b));
        }
        assertEquals(2, count("SELECT COUNT(*) FROM discounts WHERE hotel_id = ?", hotelA.getId()));
    }

    @Test
    void DC_10_fixed0_minus1_return400() throws Exception {
        for (int v : new int[]{0, -1}) {
            Map<String, Object> b = body("F" + (v < 0 ? "m1" : v));
            b.put("discountUnit", "FIXED_AMOUNT");
            b.put("discountValue", v);
            assertBad(post(URL, managerA, b), "greater than 0");
        }
        assertEquals(0, count("SELECT COUNT(*) FROM discounts WHERE hotel_id = ?", hotelA.getId()));
    }

    @Test
    void DC_11_fixed150_succeeds() throws Exception {
        Map<String, Object> b = body("F150");
        b.put("discountUnit", "FIXED_AMOUNT");
        b.put("discountValue", 150);
        Resp r = post(URL, managerA, b);
        assertStatus(201, r);
        assertMoney("150", r.data().get("discountValue"), "discountValue");
        assertEquals("FIXED_AMOUNT", r.data().get("discountUnit").asText());
    }

    @Test
    void DC_12_missingStartOrEnd_returns400() throws Exception {
        Map<String, Object> noStart = body("NoStart");
        noStart.remove("startDate");
        assertBad(post(URL, managerA, noStart), "Start date is required");
        Map<String, Object> noEnd = body("NoEnd");
        noEnd.remove("endDate");
        assertBad(post(URL, managerA, noEnd), "End date is required");
        assertEquals(0, count("SELECT COUNT(*) FROM discounts WHERE hotel_id = ?", hotelA.getId()));
    }

    @Test
    void DC_13_startAfterEnd_returns400() throws Exception {
        Map<String, Object> b = body("Swap");
        b.put("startDate", D.plusDays(3).toString());
        b.put("endDate", D.toString());
        assertBad(post(URL, managerA, b), "Start date must be before or equal to end date");
        assertEquals(0, discountsNamed(uname("Swap")));
    }

    @Test
    void DC_14_startEqualsEnd_succeeds() throws Exception {
        Map<String, Object> b = body("OneDay");
        b.put("startDate", D.toString());
        b.put("endDate", D.toString());
        assertStatus(201, post(URL, managerA, b));
    }

    @Test
    void DC_15_endYesterdayRejected_endTodayOk() throws Exception {
        LocalDate today = DiscountPricing.today();
        Map<String, Object> past = body("Past");
        past.put("startDate", today.minusDays(3).toString());
        past.put("endDate", today.minusDays(1).toString());
        assertBad(post(URL, managerA, past), "End date must not be in the past");
        assertEquals(0, discountsNamed(uname("Past")));

        Map<String, Object> todayBody = body("Today");
        todayBody.put("startDate", today.minusDays(3).toString());
        todayBody.put("endDate", today.toString());
        assertStatus(201, post(URL, managerA, todayBody));
    }

    @Test
    void DC_16_roomIdsNull_returns400() throws Exception {
        Map<String, Object> b = body("NullRooms");
        b.put("roomIds", null);
        assertBad(post(URL, managerA, b), "Room ids are required");
        assertEquals(0, discountsNamed(uname("NullRooms")));
    }

    @Test
    void DC_17_roomIdsEmpty_succeeds_appliesToAllRooms() throws Exception {
        Map<String, Object> b = body("AllRooms");
        b.put("roomIds", List.of());
        Resp r = post(URL, managerA, b);
        assertStatus(201, r);
        assertEquals(0, r.data().get("roomIds").size());
        assertEquals(0, count("SELECT COUNT(*) FROM discount_rooms WHERE discount_id = ?", r.data().get("id").asLong()));
    }

    @Test
    void DC_18_roomOfOtherHotel_returns400() throws Exception {
        Map<String, Object> b = body("Foreign");
        b.put("roomIds", List.of(a1.getId(), b1.getId()));
        assertBad(post(URL, managerA, b), "Room " + b1.getId() + " does not belong to this hotel");
        assertEquals(0, discountsNamed(uname("Foreign")));
    }

    @Test
    void DC_19_manyInvalidFields_400WithAllErrors() throws Exception {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("name", "");
        b.put("discountValue", 0);
        b.put("discountUnit", "PERCENT");
        b.put("roomIds", null);
        Resp r = post(URL, managerA, b);
        assertStatus(400, r);
        assertTrue(r.body().get("error").isArray());
        List<String> errs = errors(r);
        for (String part : List.of("Discount name is required", "between 0 and 100", "Start date is required",
                "End date is required", "Room ids are required")) {
            assertTrue(errs.stream().anyMatch(e -> e.contains(part)), "missing '" + part + "' in " + errs);
        }
        assertEquals(0, count("SELECT COUNT(*) FROM discounts WHERE hotel_id = ?", hotelA.getId()));
    }

    @Test
    void DC_20_singleInvalidField_400StillArray() throws Exception {
        Map<String, Object> b = body("One");
        b.remove("discountUnit");
        Resp r = post(URL, managerA, b);
        assertStatus(400, r);
        assertTrue(r.body().get("error").isArray(), "error must stay an array: " + r);
        assertEquals(1, r.body().get("error").size(), r.toString());
    }

    @Test
    void DC_21_createActiveNull_storedTrue() throws Exception {
        Map<String, Object> b = body("ActiveNull");
        b.put("active", null);
        Resp r = post(URL, managerA, b);
        assertStatus(201, r);
        assertTrue(r.data().get("active").asBoolean());
        assertEquals(1, count("SELECT COUNT(*) FROM discounts WHERE discountid = ? AND active = 1", r.data().get("id").asLong()));
    }

    // ------------------------------------------------------------------ update

    @Test
    void DC_22_updateActiveNull_returns400() throws Exception {
        Discounts d = existing("U22", a1);
        Map<String, Object> b = body("U22");
        b.put("active", null);
        assertBad(put(URL + "/" + d.getId(), managerA, b), "Active is required");
    }

    @Test
    void DC_23_updateEndDateInPast_succeeds() throws Exception {
        Discounts d = existing("U23", a1);
        LocalDate today = DiscountPricing.today();
        Map<String, Object> b = body("U23");
        b.put("startDate", today.minusDays(10).toString());
        b.put("endDate", today.minusDays(1).toString());
        Resp r = put(URL + "/" + d.getId(), managerA, b);
        assertStatus(200, r);
        assertEquals(today.minusDays(1).toString(), r.data().get("endDate").asText());
    }

    @Test
    void DC_24_updateWithOtherHotelId_hotelUnchanged() throws Exception {
        Discounts d = existing("U24", a1);
        Map<String, Object> b = body("U24");
        b.put("hotelId", hotelB.getId());
        Resp r = put(URL + "/" + d.getId(), admin, b);
        assertStatus(200, r);
        assertEquals(hotelA.getId(), count("SELECT hotel_id FROM discounts WHERE discountid = ?", d.getId()));
        Resp r2 = put(URL + "/" + d.getId(), managerA, b);
        assertStatus(200, r2);
        assertEquals(hotelA.getId(), count("SELECT hotel_id FROM discounts WHERE discountid = ?", d.getId()));
    }

    @Test
    void DC_25_updateLegacyDiscountWithoutHotel_rejected() throws Exception {
        Discounts legacy = newDiscount(null, "Legacy25", D, D.plusDays(1));
        Map<String, Object> b = body("Legacy25b");
        b.put("roomIds", List.of());
        Resp r = put(URL + "/" + legacy.getId(), admin, b);
        // status from code: admin passes the hotel check, updateEntity adds "Hotel is required" -> 400
        assertBad(r, "Hotel is required");
        assertEquals(uname("Legacy25"), jdbc.queryForObject("SELECT name FROM discounts WHERE discountid = ?", String.class, legacy.getId()));
        // owner/staff: the hotel check rejects first -> 403
        assertStatus(403, put(URL + "/" + legacy.getId(), managerA, b));
    }

    @Test
    void DC_26_deleteLegacyDiscountWithoutHotel_byAuthorizedUser_succeeds() throws Exception {
        Discounts legacy = newDiscount(null, "Legacy26", D, D.plusDays(1));
        assertStatus(200, delete(URL + "/" + legacy.getId(), admin));
        assertEquals(0, count("SELECT COUNT(*) FROM discounts WHERE discountid = ?", legacy.getId()));
    }

    @Test
    void DC_27_ownerUpdatesOrDeletesOtherHotelsDiscount_returns403() throws Exception {
        Discounts d = existing("U27", a1);
        Map<String, Object> b = body("U27hack");
        b.put("roomIds", List.of());
        assertStatus(403, put(URL + "/" + d.getId(), managerB, b));
        assertStatus(403, delete(URL + "/" + d.getId(), managerB));
        assertEquals(uname("U27"), jdbc.queryForObject("SELECT name FROM discounts WHERE discountid = ?", String.class, d.getId()));
    }

    @Test
    void DC_28_ownerReadsOtherHotelsDiscount_returns404() throws Exception {
        Discounts d = existing("U28", a1);
        assertError(404, "This discount is not exist", get(URL + "/" + d.getId(), managerB));
    }

    @Test
    void DC_29_adminReadUpdateDeleteAnyHotel_succeeds() throws Exception {
        Discounts d = newDiscount(hotelB, "U29", D, D.plusDays(5), b1);
        assertStatus(200, get(URL + "/" + d.getId(), admin));
        Map<String, Object> b = body("U29b");
        b.put("roomIds", List.of(b1.getId()));
        Resp r = put(URL + "/" + d.getId(), admin, b);
        assertStatus(200, r);
        assertEquals(uname("U29b"), r.data().get("name").asText());
        assertStatus(200, delete(URL + "/" + d.getId(), admin));
        assertEquals(0, count("SELECT COUNT(*) FROM discounts WHERE discountid = ?", d.getId()));
    }

    @Test
    void DC_30_unknownId_returns404() throws Exception {
        String url = URL + "/987654321";
        assertError(404, "This discount is not exist", get(url, managerA));
        assertError(404, "This discount is not exist", put(url, managerA, body("Ghost")));
        assertError(404, "This discount is not exist", delete(url, managerA));
    }

    @Test
    void DC_31_updateOnlyRoomList_bumpsUpdatedAtAndUpdatedBy() throws Exception {
        Discounts d = existing("U31", a1);
        LocalDateTime old = LocalDateTime.of(2020, 1, 1, 0, 0);
        jdbc.update("UPDATE discounts SET updated_at = '2020-01-01 00:00:00', updated_by = 'someone-else' WHERE discountid = ?",
                d.getId());
        Map<String, Object> b = body("U31");
        b.put("roomIds", List.of(a1.getId(), a2.getId()));
        Resp r = put(URL + "/" + d.getId(), managerA, b);
        assertStatus(200, r);
        LocalDateTime updatedAt = jdbc.queryForObject("SELECT updated_at FROM discounts WHERE discountid = ?",
                LocalDateTime.class, d.getId());
        assertNotNull(updatedAt);
        assertTrue(updatedAt.isAfter(old.plusDays(1)), "updatedAt not bumped: " + updatedAt);
        assertEquals(managerA.getEmail(), jdbc.queryForObject("SELECT updated_by FROM discounts WHERE discountid = ?",
                String.class, d.getId()));
    }

    @Test
    void DC_32_deleteDiscountUsedInBooking_fkDetached_snapshotKept() throws Exception {
        Discounts d = existing("U32", a1);
        Booking booking = newBooking(a1, D, D.plusDays(2), PaymentStatus.Completed, false);
        Long bookingRoomId = jdbc.queryForObject("SELECT id FROM booking_rooms WHERE booking_id = ?", Long.class, booking.getId());
        jdbc.update("UPDATE booking_rooms SET discount_id = ?, discount_name = ?, discount_amount = 100000 WHERE id = ?",
                d.getId(), d.getName(), bookingRoomId);
        jdbc.update("INSERT INTO booking_room_discounts (booking_room_id, discount_id, original_discount_id, name, discount_value, discount_unit, nights, amount) "
                + "VALUES (?, ?, ?, ?, 10, 'PERCENT', 2, 100000)", bookingRoomId, d.getId(), d.getId(), d.getName());

        assertStatus(200, delete(URL + "/" + d.getId(), managerA));

        assertEquals(0, count("SELECT COUNT(*) FROM discounts WHERE discountid = ?", d.getId()));
        Map<String, Object> br = row("SELECT discount_id, discount_name, discount_amount FROM booking_rooms WHERE id = ?", bookingRoomId);
        assertNull(br.get("discount_id"));
        assertEquals(d.getName(), br.get("discount_name"));
        assertMoney("100000", br.get("discount_amount"), "discount_amount");
        Map<String, Object> brd = row("SELECT discount_id, original_discount_id, name, amount FROM booking_room_discounts WHERE booking_room_id = ?", bookingRoomId);
        assertNull(brd.get("discount_id"));
        assertEquals(d.getId(), ((Number) brd.get("original_discount_id")).longValue());
        assertEquals(d.getName(), brd.get("name"));
        assertMoney("100000", brd.get("amount"), "amount");
    }

    // ------------------------------------------------------------------ list

    @Test
    void DC_33_ownerListWithOtherHotelFilter_seesOnlyOwnHotel() throws Exception {
        Discounts mine = existing("Mine");
        newDiscount(hotelB, "Theirs", D, D.plusDays(5));
        Resp r = get(URL, managerA, Map.of("hotelId", String.valueOf(hotelB.getId()), "page", "1", "size", "100"));
        assertStatus(200, r);
        Set<Long> hotels = new HashSet<>();
        List<Long> got = new ArrayList<>();
        r.data().get("result").forEach(n -> {
            hotels.add(n.get("hotelId").asLong());
            got.add(n.get("id").asLong());
        });
        assertEquals(Set.of(hotelA.getId()), hotels);
        assertTrue(got.contains(mine.getId()));
    }

    @Test
    void DC_34_adminList_filtersByHotel_sortedStartDescIdDesc() throws Exception {
        Discounts early = newDiscount(hotelB, "Early", D, D.plusDays(5));
        Discounts late = newDiscount(hotelB, "Late", D.plusDays(10), D.plusDays(15));
        Discounts sameDay = newDiscount(hotelB, "SameDay", D, D.plusDays(2));
        newDiscount(hotelA, "OtherHotel", D.plusDays(20), D.plusDays(25));
        Resp r = get(URL, admin, Map.of("hotelId", String.valueOf(hotelB.getId()), "page", "1", "size", "100"));
        assertStatus(200, r);
        List<Long> got = ids(r.data().get("result"));
        assertEquals(List.of(late.getId(), sameDay.getId(), early.getId()), got);
        assertEquals(3, r.data().get("meta").get("total").asLong());
    }
}
