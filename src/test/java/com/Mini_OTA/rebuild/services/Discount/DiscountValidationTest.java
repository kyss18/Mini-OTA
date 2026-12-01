package com.Mini_OTA.rebuild.services.Discount;

import com.Mini_OTA.rebuild.util.DiscountPricing;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

// DiscountTest.md section 3: VAL-01..08. Every rejected case checks the 400
// contract (error is an array of strings) and that the DB did not change
// (POST: no new row; PUT: the discount reads back exactly as before).
@Tag("mysql")
class DiscountValidationTest extends DiscountFixture {

    private Map<String, Object> valid() {
        return body(hotelA.getId(), uname("val"), 10, "PERCENT", D, D.plusDays(1), ids(a1), true);
    }

    private Map<String, Object> valid(Consumer<Map<String, Object>> change) {
        Map<String, Object> m = new LinkedHashMap<>(valid());
        change.accept(m);
        return m;
    }

    private long existing() throws Exception {
        return create(valid(m -> m.put("name", uname("val existing"))));
    }

    private void rejectPost(Map<String, Object> body, String message) throws Exception {
        long before = countAllFixtureDiscounts();
        Resp r = post("/api/v1/discounts", admin, body);
        assertErrorArrayContains(r, message);
        assertEquals(before, countAllFixtureDiscounts(), "POST rejected but a row was created");
    }

    private void rejectPut(long id, Map<String, Object> body, String message) throws Exception {
        String before = dbState(id);
        Resp r = update(admin, id, body);
        assertErrorArrayContains(r, message);
        assertEquals(before, dbState(id), "PUT rejected but the discount changed");
    }

    private void rejectBoth(long id, Map<String, Object> body, String message) throws Exception {
        rejectPost(body, message);
        rejectPut(id, body, message);
    }

    private void acceptPost(Map<String, Object> body) throws Exception {
        Resp r = post("/api/v1/discounts", admin, body);
        assertEquals(201, r.status(), "expected valid: " + body + " -> " + r);
    }

    private void acceptPut(long id, Map<String, Object> body) throws Exception {
        Resp r = update(admin, id, body);
        assertEquals(200, r.status(), "expected valid: " + body + " -> " + r);
    }

    @Test
    void val01_name() throws Exception {
        long id = existing();
        rejectBoth(id, valid(m -> m.put("name", "")), "Discount name is required");
        rejectBoth(id, valid(m -> m.put("name", "    ")), "Discount name is required");
        String n51 = "N".repeat(51);
        rejectBoth(id, valid(m -> m.put("name", n51)), "Discount name must be at most 50 characters");

        String n50 = "N".repeat(50);
        acceptPost(valid(m -> m.put("name", n50)));
        acceptPut(id, valid(m -> m.put("name", n50)));
        assertEquals(n50, jdbc.queryForObject("SELECT name FROM discounts WHERE discountid = ?", String.class, id));
    }

    @Test
    void val02_percentRange() throws Exception {
        long id = existing();
        for (int v : new int[]{-1, 0, 100, 101}) {
            rejectBoth(id, valid(m -> m.put("discountValue", v)), "Discount value must be between 0 and 100");
        }
        for (int v : new int[]{1, 99}) {
            acceptPost(valid(m -> m.put("discountValue", v)));
            acceptPut(id, valid(m -> m.put("discountValue", v)));
        }
    }

    @Test
    void val03_fixedAmountPositive() throws Exception {
        long id = existing();
        for (int v : new int[]{-1, 0}) {
            rejectBoth(id, valid(m -> {
                m.put("discountUnit", "FIXED_AMOUNT");
                m.put("discountValue", v);
            }), "Discount value must be greater than 0");
        }
        Map<String, Object> one = valid(m -> {
            m.put("discountUnit", "FIXED_AMOUNT");
            m.put("discountValue", 1);
        });
        acceptPost(one);
        acceptPut(id, one);
    }

    @Test
    void val04_dateOrder() throws Exception {
        long id = existing();
        rejectBoth(id, valid(m -> {
            m.put("startDate", D.plusDays(2).toString());
            m.put("endDate", D.plusDays(1).toString());
        }), "Start date must be before or equal to end date");

        Map<String, Object> same = valid(m -> {
            m.put("startDate", D.plusDays(1).toString());
            m.put("endDate", D.plusDays(1).toString());
        });
        acceptPost(same);
        acceptPut(id, same);
    }

    @Test
    void val05_endDateYesterdayRejected_todayAccepted() throws Exception {
        LocalDate today = DiscountPricing.today();
        rejectPost(valid(m -> {
            m.put("startDate", today.minusDays(1).toString());
            m.put("endDate", today.minusDays(1).toString());
        }), "End date must not be in the past");

        acceptPost(valid(m -> {
            m.put("startDate", today.toString());
            m.put("endDate", today.toString());
        }));
    }

    @Test
    void val06_roomsMustBelongToHotel() throws Exception {
        long id = existing();
        rejectBoth(id, valid(m -> m.put("roomIds", List.of(a1.getId(), b1.getId()))),
                "Room " + b1.getId() + " does not belong to this hotel");
        long missing = jdbc.queryForObject("SELECT COALESCE(MAX(id), 0) FROM rooms", Long.class) + 100_000L;
        rejectBoth(id, valid(m -> m.put("roomIds", List.of(missing))),
                "Room " + missing + " does not belong to this hotel");
    }

    @Test
    void val07_adminMustPickExistingHotel() throws Exception {
        rejectPost(valid(m -> m.remove("hotelId")), "Hotel is required");
        rejectPost(valid(m -> m.put("hotelId", 0)), "Hotel is required");
        long missing = jdbc.queryForObject("SELECT COALESCE(MAX(id), 0) FROM hotels", Long.class) + 100_000L;
        rejectPost(valid(m -> {
            m.put("hotelId", missing);
            m.put("roomIds", List.of());
        }), "This hotel is not exist");
    }

    @Test
    void val08_malformedInput() throws Exception {
        long id = existing();
        long countBefore = countAllFixtureDiscounts();
        String stateBefore = dbState(id);

        // Unknown enum / wrong type / bad date -> unreadable body -> 400 (error is a single string).
        List<Map<String, Object>> unreadable = List.of(
                valid(m -> m.put("discountUnit", "PERCENTAGE")),
                valid(m -> m.put("discountValue", "abc")),
                valid(m -> m.put("startDate", "2026-02-30")),
                valid(m -> m.put("endDate", "31/12/2030")),
                valid(m -> m.put("roomIds", "A1")));
        for (Map<String, Object> b : unreadable) {
            for (Resp r : List.of(post("/api/v1/discounts", admin, b), update(admin, id, b))) {
                assertEquals(400, r.status(), b + " -> " + r);
                assertEquals(400, r.body().get("statuscode").asInt(), r.toString());
                assertFalse(r.body().get("error").isNull(), r.toString());
                assertFalse(r.body().get("error").asText("x").isBlank(), r.toString());
            }
        }
        Resp malformed = post("/api/v1/discounts", admin, "{\"name\": ");
        assertEquals(400, malformed.status(), malformed.toString());

        // `unit` instead of `discountUnit` -> unit missing.
        Map<String, Object> withUnit = valid(m -> {
            m.remove("discountUnit");
            m.put("unit", "PERCENT");
        });
        rejectBoth(id, withUnit, "Discount unit is required");

        // PUT missing fields.
        rejectPut(id, valid(m -> m.remove("active")), "Active is required");
        rejectPut(id, valid(m -> m.remove("roomIds")), "Room ids are required");
        rejectPut(id, valid(m -> m.remove("name")), "Discount name is required");
        rejectPut(id, valid(m -> m.remove("discountValue")), "Discount value is required");
        rejectPut(id, valid(m -> m.remove("startDate")), "Start date is required");
        rejectPut(id, valid(m -> m.remove("endDate")), "End date is required");
        rejectPost(valid(m -> m.remove("roomIds")), "Room ids are required");

        assertEquals(countBefore, countAllFixtureDiscounts());
        assertEquals(stateBefore, dbState(id));

        // PUT/DELETE on a missing id -> 404.
        long missing = Long.MAX_VALUE - 7;
        assertEquals(404, update(admin, missing, valid()).status());
        assertEquals(404, delete("/api/v1/discounts/" + missing, admin).status());
    }
}
