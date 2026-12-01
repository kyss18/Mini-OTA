package com.Mini_OTA.rebuild.services.Discount;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// DiscountTest.md section 2: CRUD-01..07, LIST-01..04.
@Tag("mysql")
class DiscountCrudIntegrationTest extends DiscountFixture {

    private Map<String, String> filterName(String contains) {
        return Map.of("filter", "name~'*" + contains + "*'", "page", "1", "size", "100");
    }

    @Test
    void crud01_createForA1_thenGetById() throws Exception {
        Map<String, Object> body = percent(hotelA, "crud01", 20, D.plusDays(1), D.plusDays(2), a1);
        Resp created = post("/api/v1/discounts", admin, body);
        assertEquals(201, created.status(), created.toString());
        long id = created.data().get("id").asLong();

        Resp read = get("/api/v1/discounts/" + id, admin);
        assertEquals(200, read.status(), read.toString());
        for (JsonNode d : List.of(created.data(), read.data())) {
            assertAll("discount " + d,
                    () -> assertEquals(id, d.get("id").asLong()),
                    () -> assertEquals(hotelA.getId(), d.get("hotelId").asLong()),
                    () -> assertEquals(hotelA.getName(), d.get("hotelName").asText()),
                    () -> assertEquals(uname("crud01"), d.get("name").asText()),
                    () -> assertMoney("20", d.get("discountValue"), "discountValue"),
                    () -> assertEquals("PERCENT", d.get("discountUnit").asText()),
                    () -> assertEquals(D.plusDays(1).toString(), d.get("startDate").asText()),
                    () -> assertEquals(D.plusDays(2).toString(), d.get("endDate").asText()),
                    () -> assertTrue(d.get("active").asBoolean()),
                    () -> assertEquals(List.of(a1.getId()), idList(d.get("roomIds"))),
                    () -> assertFalse(d.path("createdAt").isNull() || d.path("createdAt").isMissingNode(), "createdAt"),
                    () -> assertFalse(d.path("updatedAt").isNull() || d.path("updatedAt").isMissingNode(), "updatedAt"),
                    () -> assertEquals(admin.getEmail(), d.path("createdBy").asText()));
        }
    }

    @Test
    void crud02_twoDiscountsSameRoomSameDates_bothCreated() throws Exception {
        long first = create(percent(hotelA, "crud02 a", 10, D, D.plusDays(3), a1));
        long second = create(percent(hotelA, "crud02 b", 15, D, D.plusDays(3), a1));
        assertNotEquals(first, second);
        assertTrue(discountExists(first));
        assertTrue(discountExists(second));
    }

    @Test
    void crud03_putAllFields_changesEverything() throws Exception {
        long id = create(percent(hotelA, "crud03", 20, D, D.plusDays(1), a1));
        Map<String, Object> changed = body(null, uname("crud03 renamed"), 300000, "FIXED_AMOUNT",
                D.plusDays(5), D.plusDays(9), List.of(a2.getId()), false);

        Resp r = update(admin, id, changed);
        assertEquals(200, r.status(), r.toString());

        JsonNode d = get("/api/v1/discounts/" + id, admin).data();
        assertAll(
                () -> assertEquals(uname("crud03 renamed"), d.get("name").asText()),
                () -> assertMoney("300000", d.get("discountValue"), "discountValue"),
                () -> assertEquals("FIXED_AMOUNT", d.get("discountUnit").asText()),
                () -> assertEquals(D.plusDays(5).toString(), d.get("startDate").asText()),
                () -> assertEquals(D.plusDays(9).toString(), d.get("endDate").asText()),
                () -> assertFalse(d.get("active").asBoolean()),
                () -> assertEquals(List.of(a2.getId()), idList(d.get("roomIds"))),
                () -> assertEquals(hotelA.getId(), d.get("hotelId").asLong()));
    }

    @Test
    void crud04_adminPutWithOtherHotelId_staysInA() throws Exception {
        long id = create(percent(hotelA, "crud04", 20, D, D.plusDays(1), a1));
        Map<String, Object> b = body(hotelB.getId(), uname("crud04 x"), 25, "PERCENT",
                D, D.plusDays(2), List.of(), true);

        Resp r = update(admin, id, b);
        assertEquals(200, r.status(), r.toString());
        assertEquals(hotelA.getId(), r.data().get("hotelId").asLong());
        assertEquals(hotelA.getId(),
                jdbc.queryForObject("SELECT hotel_id FROM discounts WHERE discountid = ?", Long.class, id));
    }

    @Test
    void crud05_delete_thenGet404_andNotInList() throws Exception {
        long id = create(percent(hotelA, "crud05", 20, D, D.plusDays(1), a1));

        Resp del = delete("/api/v1/discounts/" + id, admin);
        assertEquals(200, del.status(), del.toString());
        assertTrue(del.body().has("data"), "delete response must be an envelope with data: '" + del.raw() + "'");
        assertTrue(del.body().get("data").isNull(), "data must be null: " + del.raw());

        Resp read = get("/api/v1/discounts/" + id, admin);
        assertEquals(404, read.status(), read.toString());
        assertFalse(discountExists(id));

        Resp list = get("/api/v1/discounts", admin, filterName(tag));
        assertEquals(200, list.status(), list.toString());
        assertFalse(idList(list.data().get("result")).contains(id));
    }

    @Test
    void crud06_envelopeOnSuccessAndError_andDiscountUnitField() throws Exception {
        Resp ok = post("/api/v1/discounts", admin, percent(hotelA, "crud06", 20, D, D, a1));
        assertEquals(201, ok.status(), ok.toString());
        for (String key : List.of("statuscode", "error", "message", "data")) {
            assertTrue(ok.body().has(key), "success envelope missing " + key + ": " + ok.raw());
        }
        assertEquals(201, ok.body().get("statuscode").asInt());
        assertTrue(ok.data().has("discountUnit"), ok.raw());
        assertFalse(ok.data().has("unit"), ok.raw());

        Resp list = get("/api/v1/discounts", admin, filterName(tag));
        for (String key : List.of("statuscode", "error", "message", "data")) {
            assertTrue(list.body().has(key), "list envelope missing " + key + ": " + list.raw());
        }

        Resp bad = post("/api/v1/discounts", admin,
                body(hotelA.getId(), "", 20, "PERCENT", D, D, ids(a1), true));
        assertEquals(400, bad.status(), bad.toString());
        for (String key : List.of("statuscode", "error", "message", "data")) {
            assertTrue(bad.body().has(key), "error envelope missing " + key + ": " + bad.raw());
        }

        Resp notFound = get("/api/v1/discounts/" + Long.MAX_VALUE, admin);
        assertEquals(404, notFound.status(), notFound.toString());
        for (String key : List.of("statuscode", "error", "message", "data")) {
            assertTrue(notFound.body().has(key), "404 envelope missing " + key + ": " + notFound.raw());
        }
        assertEquals(404, notFound.body().get("statuscode").asInt());
    }

    @Test
    void crud07_legacyRoutes_doNothing() throws Exception {
        long id = create(percent(hotelA, "crud07", 20, D, D.plusDays(1), a1));
        String before = dbState(id);

        Resp assign = post("/api/v1/room/" + a2.getId() + "/discounts", admin, Map.of("discountId", id));
        Resp remove = send(org.springframework.http.HttpMethod.DELETE, "/api/v1/discounts", admin,
                Map.of("discountId", id, "roomId", a1.getId()), null);

        assertFalse(assign.status() >= 200 && assign.status() < 300, "POST /room/{id}/discounts must be gone: " + assign);
        assertFalse(remove.status() >= 200 && remove.status() < 300, "DELETE /discounts must be gone: " + remove);
        assertEquals(before, dbState(id));
    }

    @Test
    void list01_adminSeesAllHotels_thenFiltersByHotel() throws Exception {
        long a = create(percent(hotelA, "list01 a", 10, D, D.plusDays(1), a1));
        long b = create(percent(hotelB, "list01 b", 10, D, D.plusDays(1), b1));

        Resp all = get("/api/v1/discounts", admin, filterName(tag));
        assertEquals(200, all.status(), all.toString());
        List<Long> allIds = idList(all.data().get("result"));
        assertTrue(allIds.containsAll(List.of(a, b)), "admin without hotelId must see A and B: " + allIds);

        Map<String, String> p = new java.util.HashMap<>(filterName(tag));
        p.put("hotelId", String.valueOf(hotelA.getId()));
        Resp onlyA = get("/api/v1/discounts", admin, p);
        List<Long> aIds = idList(onlyA.data().get("result"));
        assertEquals(List.of(a), aIds);
        onlyA.data().get("result").forEach(d -> assertEquals(hotelA.getId(), d.get("hotelId").asLong()));
    }

    @Test
    void list02_ownerSeesOnlyOwnHotel_evenWithOtherHotelId() throws Exception {
        long a = create(percent(hotelA, "list02 a", 10, D, D.plusDays(1), a1));
        create(percent(hotelB, "list02 b", 10, D, D.plusDays(1), b1));

        Resp plain = get("/api/v1/discounts", ownerA, Map.of("page", "1", "size", "100"));
        Map<String, String> p = new java.util.HashMap<>(Map.of("page", "1", "size", "100"));
        p.put("hotelId", String.valueOf(hotelB.getId()));
        Resp withB = get("/api/v1/discounts", ownerA, p);

        for (Resp r : List.of(plain, withB)) {
            assertEquals(200, r.status(), r.toString());
            assertEquals(List.of(a), idList(r.data().get("result")), r.raw());
            r.data().get("result").forEach(d -> assertEquals(hotelA.getId(), d.get("hotelId").asLong()));
        }
    }

    @Test
    void list03_filterByName_matchAndNoMatch() throws Exception {
        long abc = create(percent(hotelA, "zz-abc-zz", 10, D, D.plusDays(1), a1));
        create(percent(hotelA, "other", 10, D, D.plusDays(1), a1));

        Resp match = get("/api/v1/discounts", ownerA, filterName(tag + " zz-abc"));
        assertEquals(200, match.status(), match.toString());
        assertEquals(List.of(abc), idList(match.data().get("result")));

        Resp none = get("/api/v1/discounts", ownerA, filterName("no-such-name-" + tag));
        assertEquals(200, none.status(), none.toString());
        assertTrue(none.data().get("result").isArray());
        assertEquals(0, none.data().get("result").size(), none.raw());
    }

    @Test
    void list04_pagination_sortedByStartDateDesc() throws Exception {
        long oldest = create(percent(hotelA, "list04 1", 10, D, D.plusDays(5), a1));
        long middle = create(percent(hotelA, "list04 2", 10, D.plusDays(1), D.plusDays(5), a1));
        long newest = create(percent(hotelA, "list04 3", 10, D.plusDays(2), D.plusDays(5), a1));

        Resp p1 = get("/api/v1/discounts", ownerA, Map.of("page", "1", "size", "2"));
        Resp p2 = get("/api/v1/discounts", ownerA, Map.of("page", "2", "size", "2"));
        assertEquals(200, p1.status(), p1.toString());
        assertEquals(200, p2.status(), p2.toString());

        assertEquals(List.of(newest, middle), idList(p1.data().get("result")));
        assertEquals(List.of(oldest), idList(p2.data().get("result")));
        for (Resp r : List.of(p1, p2)) {
            JsonNode meta = r.data().get("meta");
            assertEquals(3, meta.get("total").asLong(), meta.toString());
            assertEquals(2, meta.get("totalPages").asInt(), meta.toString());
            assertEquals(2, meta.get("pageSize").asInt(), meta.toString());
        }
        assertEquals(1, p1.data().get("meta").get("current").asInt());
        assertEquals(2, p2.data().get("meta").get("current").asInt());
    }
}
