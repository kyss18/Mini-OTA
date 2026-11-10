package com.Mini_OTA.rebuild.services.Discount;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

// DiscountTest.md section 2: AUTH-01..06.
@Tag("mysql")
class DiscountAuthIntegrationTest extends DiscountFixture {

    private Resp raw(HttpMethod method, String url, String authorization, Object body) throws Exception {
        var req = request(method, url).characterEncoding(StandardCharsets.UTF_8);
        if (authorization != null) {
            req.header("Authorization", authorization);
        }
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(JSON.writeValueAsString(body));
        }
        return perform(req);
    }

    @Test
    void auth01_noJwtOrBadJwt_401OnEveryEndpoint() throws Exception {
        long id = create(percent(hotelA, "auth01", 20, D, D.plusDays(1), a1));
        String before = dbState(id);
        long countBefore = countAllFixtureDiscounts();
        Map<String, Object> b = percent(hotelA, "auth01 new", 20, D, D.plusDays(1), a1);
        Map<String, Object> u = body(null, uname("auth01 changed"), 30, "PERCENT", D, D.plusDays(1), List.of(), true);

        String[] auths = {null, "Bearer not.a.jwt", "Bearer " + jwtUtils.createAccessToken(admin) + "x"};
        for (String auth : auths) {
            List<Resp> responses = List.of(
                    raw(HttpMethod.GET, "/api/v1/discounts", auth, null),
                    raw(HttpMethod.GET, "/api/v1/discounts/" + id, auth, null),
                    raw(HttpMethod.POST, "/api/v1/discounts", auth, b),
                    raw(HttpMethod.PUT, "/api/v1/discounts/" + id, auth, u),
                    raw(HttpMethod.DELETE, "/api/v1/discounts/" + id, auth, null));
            for (Resp r : responses) {
                assertEquals(401, r.status(), "auth=" + auth + " -> " + r);
                assertEquals(401, r.body().get("statuscode").asInt(), r.toString());
            }
        }
        assertEquals(before, dbState(id));
        assertEquals(countBefore, countAllFixtureDiscounts());
    }

    @Test
    void auth02_missingEachPermission_403() throws Exception {
        long id = create(percent(hotelA, "auth02", 20, D, D.plusDays(1), a1));
        String before = dbState(id);
        long countBefore = countDiscounts(hotelA);

        Resp list = get("/api/v1/discounts", noRead);
        Resp detail = get("/api/v1/discounts/" + id, noRead);
        Resp create = post("/api/v1/discounts", noCreate, percent(hotelA, "auth02 new", 20, D, D.plusDays(1), a1));
        Resp upd = update(noUpdate, id, body(null, uname("auth02 changed"), 30, "PERCENT", D, D.plusDays(1), List.of(), true));
        Resp del = delete("/api/v1/discounts/" + id, noDelete);

        for (Resp r : List.of(list, detail, create, upd, del)) {
            assertEquals(403, r.status(), r.toString());
            assertEquals(403, r.body().get("statuscode").asInt(), r.toString());
        }
        assertEquals(before, dbState(id));
        assertEquals(countBefore, countDiscounts(hotelA));

        // The same users can still use the permissions they do have.
        assertEquals(200, get("/api/v1/discounts/" + id, noCreate).status());
        assertEquals(201, post("/api/v1/discounts", noRead, percent(hotelA, "auth02 ok", 20, D, D.plusDays(1), a1)).status());
    }

    @Test
    void auth03_ownerReadsOtherHotelDiscount_404() throws Exception {
        long bId = create(percent(hotelB, "auth03", 20, D, D.plusDays(1), b1));
        Resp r = get("/api/v1/discounts/" + bId, ownerA);
        assertEquals(404, r.status(), r.toString());
        assertEquals(404, r.body().get("statuscode").asInt());
    }

    @Test
    void auth04_ownerUpdatesOrDeletesOtherHotelDiscount_403_unchanged() throws Exception {
        long bId = create(percent(hotelB, "auth04", 20, D, D.plusDays(1), b1));
        String before = dbState(bId);

        Resp upd = update(ownerA, bId, body(null, uname("auth04 hacked"), 50, "PERCENT", D, D.plusDays(1), List.of(), false));
        Resp del = delete("/api/v1/discounts/" + bId, ownerA);

        assertEquals(403, upd.status(), upd.toString());
        assertEquals(403, del.status(), del.toString());
        assertEquals(before, dbState(bId));
    }

    @Test
    void auth05_ownerCreatesWithOtherHotelId_notCreatedForB() throws Exception {
        long bBefore = countDiscounts(hotelB);
        Map<String, Object> b = body(hotelB.getId(), uname("auth05"), 20, "PERCENT", D, D.plusDays(1), List.of(), true);

        Resp r = post("/api/v1/discounts", ownerA, b);

        assertTrue(r.status() == 403 || r.status() == 201, r.toString());
        if (r.status() == 201) {
            assertEquals(hotelA.getId(), r.data().get("hotelId").asLong(), r.raw());
            assertEquals(hotelA.getId(), jdbc.queryForObject(
                    "SELECT hotel_id FROM discounts WHERE discountid = ?", Long.class, r.data().get("id").asLong()));
        }
        assertEquals(bBefore, countDiscounts(hotelB));
    }

    @Test
    void auth06_adminReadsUpdatesDeletesInBothHotels() throws Exception {
        long aId = create(ownerA, percent(hotelA, "auth06 a", 20, D, D.plusDays(1), a1));
        long bId = create(staffB, percent(hotelB, "auth06 b", 20, D, D.plusDays(1), b1));

        for (long id : List.of(aId, bId)) {
            Resp read = get("/api/v1/discounts/" + id, admin);
            assertEquals(200, read.status(), read.toString());

            Resp upd = update(admin, id, body(null, uname("auth06 upd " + id), 30, "PERCENT", D, D.plusDays(2), List.of(), true));
            assertEquals(200, upd.status(), upd.toString());
            assertEquals(uname("auth06 upd " + id), jdbc.queryForObject(
                    "SELECT name FROM discounts WHERE discountid = ?", String.class, id));

            Resp del = delete("/api/v1/discounts/" + id, admin);
            assertEquals(200, del.status(), del.toString());
            assertFalse(discountExists(id));
        }
    }
}
