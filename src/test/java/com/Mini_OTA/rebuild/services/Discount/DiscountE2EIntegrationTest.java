package com.Mini_OTA.rebuild.services.Discount;

import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Room;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// DiscountTest.md section 1: E2E-01..05. The flow is sequential, so each
// test replays the earlier steps on a fresh fixture (Hotel E has no rooms
// when the discount is created).
@Tag("mysql")
class DiscountE2EIntegrationTest extends DiscountFixture {
    private static final String NAME = "Ưu đãi test 20%";

    private Hotel hotelE;
    private long discountId;
    private Map<String, Object> discountBody;

    @BeforeEach
    void emptyHotel() {
        hotelE = newHotel("E");
    }

    private JsonNode step01() throws Exception {
        assertEquals(0L, jdbc.queryForObject("SELECT COUNT(*) FROM rooms WHERE hotel_id = ?", Long.class, hotelE.getId()));
        discountBody = body(hotelE.getId(), NAME, 20, "PERCENT", D.plusDays(1), D.plusDays(1), List.of(), true);
        Resp r = post("/api/v1/discounts", admin, discountBody);
        assertEquals(201, r.status(), r.toString());
        discountId = r.data().get("id").asLong();
        return r.data();
    }

    private Room step02() throws Exception {
        step01();
        return newRoom(hotelE, "E1", "1000000");
    }

    private JsonNode step03(Room room) throws Exception {
        return book(D, D.plusDays(2), room);
    }

    @Test
    void e2e01_createDiscountForHotelWithoutRooms() throws Exception {
        JsonNode d = step01();
        assertEquals(hotelE.getId(), d.get("hotelId").asLong());
        assertEquals(NAME, d.get("name").asText());
        assertTrue(d.get("roomIds").isArray());
        assertEquals(0, d.get("roomIds").size());

        Resp read = get("/api/v1/discounts/" + discountId, admin);
        assertEquals(200, read.status(), read.toString());
        assertEquals(NAME, read.data().get("name").asText());
        assertEquals(hotelE.getId(), read.data().get("hotelId").asLong());
    }

    @Test
    void e2e02_roomCreatedAfterDiscount_isTagged_priceUnchanged() throws Exception {
        Room e1 = step02();

        Resp room = get("/api/v1/rooms/" + e1.getId(), null);
        assertEquals(200, room.status(), room.toString());
        assertEquals(List.of(discountId), idList(room.data().get("discounts")));
        assertMoney("1000000", room.data().get("roomType").get("price"), "roomType.price");

        Resp hotel = get("/api/v1/hotels/" + hotelE.getId(), null);
        assertEquals(200, hotel.status(), hotel.toString());
        JsonNode r = hotel.data().get("rooms").get(0);
        assertEquals(e1.getId(), r.get("id").asLong());
        assertEquals(List.of(discountId), idList(r.get("discounts")));
        assertMoney("1000000", r.get("roomType").get("price"), "roomType.price in hotel detail");
        Resp type = get("/api/v1/room-types/" + r.get("roomType").get("id").asLong(), null);
        assertEquals(200, type.status(), type.toString());
        assertMoney("1000000", type.data().get("price"), "room type price");
    }

    @Test
    void e2e03_bookTwoNights_oneDiscounted() throws Exception {
        Room e1 = step02();
        JsonNode b = step03(e1);
        assertEquals(2, b.get("nights").asInt());
        assertTotals(b, "2000000", "200000", "1800000");
        assertApplied(roomLine(b, e1), discountId, NAME, "20", "PERCENT", 1, "200000");
    }

    @Test
    void e2e04_sepayAmountAndQr_1800000() throws Exception {
        Room e1 = step02();
        long id = step03(e1).get("bookingId").asLong();
        assertSePayAmount(id, "1800000");
    }

    @Test
    void e2e04_stripeAmount_1800000() throws Exception {
        Room e1 = step02();
        long id = step03(e1).get("bookingId").asLong();
        assertStripeAmount(id, 1_800_000L);
    }

    @Test
    void e2e05_disableDiscount_tagGone_bookingKeepsPrice() throws Exception {
        Room e1 = step02();
        long id = step03(e1).get("bookingId").asLong();

        discountBody.remove("hotelId");
        discountBody.put("active", false);
        Resp upd = update(admin, discountId, discountBody);
        assertEquals(200, upd.status(), upd.toString());
        assertFalse(upd.data().get("active").asBoolean());

        Resp room = get("/api/v1/rooms/" + e1.getId(), null);
        assertEquals(List.of(), idList(room.data().get("discounts")));
        Resp hotel = get("/api/v1/hotels/" + hotelE.getId(), null);
        assertEquals(List.of(), idList(hotel.data().get("rooms").get(0).get("discounts")));

        JsonNode l = lookup(id);
        assertTotals(l, "2000000", "200000", "1800000");
        assertApplied(roomLine(l, e1), discountId, NAME, "20", "PERCENT", 1, "200000");
    }
}
