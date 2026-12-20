package com.Mini_OTA.rebuild.services.Discount;

import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.util.DiscountPricing;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

// DiscountTest.md section 4: TAG-01..08. Every check reads the room's tags
// from all public views (GET /rooms/{id}, GET /hotels/{id} rooms[],
// GET /hotel/{id}/rooms, GET /wishlist) and requires them to agree.
@Tag("mysql")
class DiscountTagIntegrationTest extends DiscountFixture {

    @BeforeEach
    void addFixtureRoomsToWishlist() throws Exception {
        for (Room r : List.of(a1, a2, b1)) {
            addToWishlist(r);
        }
    }

    private void addToWishlist(Room r) throws Exception {
        Resp resp = post("/api/v1/wishlist/rooms/" + r.getId(), customer, null);
        assertTrue(resp.status() == 200 || resp.status() == 201, resp.toString());
    }

    private Hotel hotelOf(Room room) {
        return room.getHotel().getId().equals(hotelA.getId()) ? hotelA : hotelB;
    }

    // tag nodes per view for one room
    private Map<String, JsonNode> tagViews(Room room) throws Exception {
        Map<String, JsonNode> views = new LinkedHashMap<>();
        Resp detail = get("/api/v1/rooms/" + room.getId(), null);
        assertEquals(200, detail.status(), detail.toString());
        views.put("GET /rooms/{id}", detail.data().get("discounts"));

        Resp hotel = get("/api/v1/hotels/" + hotelOf(room).getId(), null);
        assertEquals(200, hotel.status(), hotel.toString());
        views.put("GET /hotels/{id}", findRoom(hotel.data().get("rooms"), room).get("discounts"));

        Resp page = get("/api/v1/hotel/" + hotelOf(room).getId() + "/rooms", null, Map.of("page", "1", "size", "100"));
        assertEquals(200, page.status(), page.toString());
        views.put("GET /hotel/{id}/rooms", findRoom(page.data().get("result"), room).get("discounts"));

        Resp wishlist = get("/api/v1/wishlist", customer);
        assertEquals(200, wishlist.status(), wishlist.toString());
        JsonNode wishRoom = null;
        for (JsonNode w : wishlist.data()) {
            if (w.get("room").get("id").asLong() == room.getId()) {
                wishRoom = w.get("room");
            }
        }
        assertNotNull(wishRoom, "room not in wishlist: " + wishlist.raw());
        views.put("GET /wishlist", wishRoom.get("discounts"));
        return views;
    }

    private static JsonNode findRoom(JsonNode rooms, Room room) {
        for (JsonNode r : rooms) {
            if (r.get("id").asLong() == room.getId()) {
                return r;
            }
        }
        fail("room " + room.getId() + " missing in " + rooms);
        return null;
    }

    // Tag ids of a room; asserts every view returns a non-null array with the same ids.
    private List<Long> tags(Room room) throws Exception {
        List<Long> expected = null;
        for (Map.Entry<String, JsonNode> e : tagViews(room).entrySet()) {
            JsonNode node = e.getValue();
            assertNotNull(node, e.getKey() + ": discounts missing");
            assertTrue(node.isArray(), e.getKey() + ": discounts must be an array, was " + node);
            List<Long> ids = idList(node);
            if (expected == null) {
                expected = ids;
            } else {
                assertEquals(expected, ids, e.getKey() + " disagrees with other views");
            }
        }
        return expected;
    }

    @Test
    void tag01_onlyA1HasTag() throws Exception {
        long id = create(percent(hotelA, "tag01", 20, D, D.plusDays(1), a1));
        assertEquals(List.of(id), tags(a1));
        assertEquals(List.of(), tags(a2));
        assertEquals(List.of(), tags(b1));
    }

    @Test
    void tag02_allRoomsOfHotel_includingRoomCreatedLater_notOtherHotel() throws Exception {
        long id = create(percent(hotelA, "tag02", 20, D, D.plusDays(1)));
        Room later = newRoom(hotelA, "A3", "700000");
        addToWishlist(later);

        assertEquals(List.of(id), tags(a1));
        assertEquals(List.of(id), tags(a2));
        assertEquals(List.of(id), tags(later));
        assertEquals(List.of(), tags(b1));
    }

    @Test
    void tag03_futureStartStillShown() throws Exception {
        long id = create(percent(hotelA, "tag03", 20, D.plusDays(60), D.plusDays(90), a1));
        assertEquals(List.of(id), tags(a1));
    }

    @Test
    void tag04_endedYesterdayHidden_endsTodayShown() throws Exception {
        LocalDate today = DiscountPricing.today();
        var expired = insertDiscount(hotelA, uname("tag04 expired"), DiscountUnit.PERCENT, "20",
                today.minusDays(5), today.minusDays(1), true, a1);
        long endsToday = create(percent(hotelA, "tag04 today", 20, today.minusDays(2), today, a1));

        List<Long> t = tags(a1);
        assertFalse(t.contains(expired.getId()), "expired discount still tagged: " + t);
        assertEquals(List.of(endsToday), t);
    }

    @Test
    void tag05_disable_enable_delete() throws Exception {
        Map<String, Object> b = percent(hotelA, "tag05", 20, D, D.plusDays(1), a1);
        long id = create(b);
        assertEquals(List.of(id), tags(a1));

        b.put("active", false);
        assertEquals(200, update(admin, id, b).status());
        assertEquals(List.of(), tags(a1));

        b.put("active", true);
        assertEquals(200, update(admin, id, b).status());
        assertEquals(List.of(id), tags(a1));

        assertEquals(200, delete("/api/v1/discounts/" + id, admin).status());
        assertEquals(List.of(), tags(a1));
    }

    @Test
    void tag06_twoEligibleDiscounts_bothTagged() throws Exception {
        long first = create(percent(hotelA, "tag06 a", 20, D, D.plusDays(1), a1));
        long second = create(fixed(hotelA, "tag06 b", 150000, D.plusDays(2), D.plusDays(3)));
        assertEquals(List.of(first, second), tags(a1));
    }

    @Test
    void tag07_noEligibleDiscount_emptyArray() throws Exception {
        create(percent(hotelA, "tag07 other room", 20, D, D.plusDays(1), a2));
        Map<String, Object> off = percent(hotelA, "tag07 off", 20, D, D.plusDays(1), a1);
        off.put("active", false);
        create(off);
        assertEquals(List.of(), tags(a1));
    }

    @Test
    void tag08_tagShape_andPriceUnchanged() throws Exception {
        long id = create(percent(hotelA, "tag08", 20, D, D.plusDays(1), a1));
        for (Map.Entry<String, JsonNode> e : tagViews(a1).entrySet()) {
            JsonNode t = e.getValue().get(0);
            assertNotNull(t, e.getKey() + " has no tag");
            assertAll(e.getKey() + " " + t,
                    () -> assertEquals(id, t.get("id").asLong()),
                    () -> assertEquals(uname("tag08"), t.get("name").asText()),
                    () -> assertMoney("20", t.get("discountValue"), "discountValue"),
                    () -> assertEquals("PERCENT", t.get("discountUnit").asText()),
                    () -> assertEquals(D.toString(), t.get("startDate").asText()),
                    () -> assertEquals(D.plusDays(1).toString(), t.get("endDate").asText()));
        }
        // Giá nằm ở phòng: GET /rooms/{id} -> price; rooms[] của GET /hotels/{id}
        // cũng có price; GET /room-types/{id} -> minPrice (giá thấp nhất của loại).
        Resp detail = get("/api/v1/rooms/" + a1.getId(), null);
        assertMoney("1000000", detail.data().get("price"), "room price");
        Resp hotel = get("/api/v1/hotels/" + hotelA.getId(), null);
        JsonNode inHotel = findRoom(hotel.data().get("rooms"), a1);
        assertMoney("1000000", inHotel.get("price"), "room price in hotel detail");
        long typeId = inHotel.get("roomType").get("id").asLong();
        Resp type = get("/api/v1/room-types/" + typeId, null);
        assertEquals(200, type.status(), type.toString());
        assertMoney("1000000", type.data().get("minPrice"), "room type minPrice of the room in hotel");
    }
}
