package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.View;
import com.Mini_OTA.rebuild.util.DiscountPricing;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

// CrudServicesTest.md §6 — RoomService, /api/manager/rooms, /api/v1/rooms/{id}.
// MediaService is mocked: findOwnerBlockers -> [] unless stubbed, deleteAllOfOwner verified.
@Tag("mysql")
class RoomCrudTest extends CrudFixture {
    private static final String URL = "/api/manager/rooms";

    private Map<String, Object> body(String number, Long roomTypeId, Object price) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("roomNumber", number);
        m.put("roomTypeId", roomTypeId);
        m.put("price", price);
        return m;
    }

    private long roomsNumbered(Long hotelId, String number) {
        return count("SELECT COUNT(*) FROM rooms WHERE hotel_id = ? AND room_number = ?", hotelId, number);
    }

    private void setAveragePrice(String value) {
        jdbc.update("UPDATE hotels SET average_price = ? WHERE id = ?", value == null ? null : new BigDecimal(value), hotelA.getId());
    }

    // ------------------------------------------------------------------ create

    @Test
    void RM_01_create_valid_roomHotelIsRoomTypeHotel() throws Exception {
        RoomType type = newType(hotelA, "T");
        Resp r = post(URL, managerA, body("101", type.getId(), 500000));
        assertStatus(201, r);
        long id = r.data().get("id").asLong();
        assertEquals(hotelA.getId(), count("SELECT hotel_id FROM rooms WHERE id = ?", id));
        assertEquals(type.getId(), count("SELECT room_type_id FROM rooms WHERE id = ?", id));
    }

    @Test
    void RM_02_create_roomTypeOfOtherHotel_returns404() throws Exception {
        RoomType other = newType(hotelB, "TB");
        assertError(404, "Room type not found", post(URL, managerA, body("102", other.getId(), 500000)));
        assertEquals(0, roomsNumbered(hotelA.getId(), "102"));
        assertEquals(0, roomsNumbered(hotelB.getId(), "102"));
    }

    @Test
    void RM_03_create_unknownViewId_returns400() throws Exception {
        RoomType type = newType(hotelA, "T");
        Map<String, Object> b = body("103", type.getId(), 500000);
        b.put("viewIds", List.of(987_654_321L));
        assertError(400, "987654321", post(URL, managerA, b));
        assertEquals(0, roomsNumbered(hotelA.getId(), "103"));
    }

    @Test
    void RM_04_create_duplicateNumberSameHotel_returns409() throws Exception {
        RoomType type = newType(hotelA, "T");
        newRoom(type, "104");
        assertError(409, "already exists", post(URL, managerA, body("104", type.getId(), 500000)));
        assertEquals(1, roomsNumbered(hotelA.getId(), "104"));
    }

    @Test
    void RM_05_create_duplicateNumberOtherHotel_succeeds() throws Exception {
        newRoom(newType(hotelB, "TB"), "105");
        RoomType type = newType(hotelA, "T");
        assertStatus(201, post(URL, managerA, body("105", type.getId(), 500000)));
        assertEquals(1, roomsNumbered(hotelA.getId(), "105"));
        assertEquals(1, roomsNumbered(hotelB.getId(), "105"));
    }

    @Test
    void RM_06_create_nullStatus_available() throws Exception {
        RoomType type = newType(hotelA, "T");
        Map<String, Object> b = body("106", type.getId(), 500000);
        b.put("status", null);
        Resp r = post(URL, managerA, b);
        assertStatus(201, r);
        assertEquals("AVAILABLE", r.data().get("status").asText());
        assertEquals("AVAILABLE", jdbc.queryForObject("SELECT status FROM rooms WHERE id = ?", String.class, r.data().get("id").asLong()));
    }

    @Test
    void RM_07_create_withImages_roomImagesCreated() throws Exception {
        RoomType type = newType(hotelA, "T");
        Map<String, Object> b = body("107", type.getId(), 500000);
        b.put("images", List.of("https://example.com/1.jpg", "https://example.com/2.jpg", "https://example.com/3.jpg"));
        Resp r = post(URL, managerA, b);
        assertStatus(201, r);
        long id = r.data().get("id").asLong();
        assertEquals(3, count("SELECT COUNT(*) FROM room_images WHERE room_id = ?", id));
        assertEquals(3, r.data().get("images").size());
    }

    @Test
    void RM_08_create_recalculatesAveragePrice() throws Exception {
        RoomType type = newType(hotelA, "T", "1000000");
        newRoom(type, "201");
        setAveragePrice("1000000");
        assertStatus(201, post(URL, managerA, body("108", type.getId(), 500000)));
        assertMoney("750000", averagePrice(hotelA), "averagePrice");
    }

    // ------------------------------------------------------------------ update

    @Test
    void RM_09_updateOtherHotelsRoom_returns404() throws Exception {
        RoomType tb = newType(hotelB, "TB");
        Room room = newRoom(tb, "109");
        assertError(404, "Room not found", put(URL + "/" + room.getId(), managerA, body("109X", tb.getId(), 1)));
        assertEquals("109", jdbc.queryForObject("SELECT room_number FROM rooms WHERE id = ?", String.class, room.getId()));
    }

    @Test
    void RM_10_updateUnknownId_returns404() throws Exception {
        RoomType type = newType(hotelA, "T");
        assertError(404, "Room not found", put(URL + "/987654321", managerA, body("110", type.getId(), 1)));
    }

    @Test
    void RM_11_updateToOtherHotelsRoomType_returns404() throws Exception {
        RoomType ta = newType(hotelA, "TA");
        RoomType tb = newType(hotelB, "TB");
        Room room = newRoom(ta, "111");
        assertError(404, "Room type not found", put(URL + "/" + room.getId(), managerA, body("111", tb.getId(), 1000000)));
        assertEquals(ta.getId(), count("SELECT room_type_id FROM rooms WHERE id = ?", room.getId()));
    }

    @Test
    void RM_12_updateToOtherRoomsNumber_returns409() throws Exception {
        RoomType type = newType(hotelA, "T");
        newRoom(type, "112A");
        Room room = newRoom(type, "112B");
        assertError(409, "already exists", put(URL + "/" + room.getId(), managerA, body("112A", type.getId(), 1000000)));
        assertEquals("112B", jdbc.queryForObject("SELECT room_number FROM rooms WHERE id = ?", String.class, room.getId()));
    }

    @Test
    void RM_13_updateKeepOwnNumber_succeeds() throws Exception {
        RoomType type = newType(hotelA, "T");
        Room room = newRoom(type, "113");
        Map<String, Object> b = body("113", type.getId(), 1000000);
        b.put("floor", 7);
        assertStatus(200, put(URL + "/" + room.getId(), managerA, b));
        assertEquals(7, count("SELECT floor FROM rooms WHERE id = ?", room.getId()));
    }

    @Test
    void RM_14_updateNullStatus_keepsStatus() throws Exception {
        RoomType type = newType(hotelA, "T");
        Room room = newRoom(type, "114");
        jdbc.update("UPDATE rooms SET status = 'MAINTENANCE' WHERE id = ?", room.getId());
        Map<String, Object> b = body("114", type.getId(), 1000000);
        b.put("status", null);
        Resp r = put(URL + "/" + room.getId(), managerA, b);
        assertStatus(200, r);
        assertEquals("MAINTENANCE", jdbc.queryForObject("SELECT status FROM rooms WHERE id = ?", String.class, room.getId()));
    }

    @Test
    void RM_15_updateViewsAndImages_replacedWhole_oldImagesDeleted() throws Exception {
        View sea = newView("Sea");
        View city = newView("City");
        View garden = newView("Garden");
        RoomType type = newType(hotelA, "T");
        Map<String, Object> create = body("115", type.getId(), 1000000);
        create.put("viewIds", List.of(sea.getId(), city.getId()));
        create.put("images", List.of("https://example.com/old1.jpg", "https://example.com/old2.jpg"));
        long id = post(URL, managerA, create).data().get("id").asLong();

        Map<String, Object> upd = body("115", type.getId(), 1000000);
        upd.put("viewIds", List.of(garden.getId()));
        upd.put("images", List.of("https://example.com/new.jpg"));
        Resp r = put(URL + "/" + id, managerA, upd);
        assertStatus(200, r);
        assertEquals(List.of(garden.getId()), jdbc.queryForList("SELECT view_id FROM room_views WHERE room_id = ?", Long.class, id));
        assertEquals(List.of("https://example.com/new.jpg"),
                jdbc.queryForList("SELECT image FROM room_images WHERE room_id = ?", String.class, id));
        assertEquals(0, count("SELECT COUNT(*) FROM room_images WHERE image LIKE 'https://example.com/old%' AND (room_id = ? OR room_id IS NULL)", id));
    }

    @Test
    void RM_16_updatePrice_recalculatesAveragePrice() throws Exception {
        RoomType type = newType(hotelA, "T", "1000000");
        Room room = newRoom(type, "116");
        newRoom(type, "116B");
        setAveragePrice("1000000");
        assertStatus(200, put(URL + "/" + room.getId(), managerA, body("116", type.getId(), 2000000)));
        assertMoney("1500000", averagePrice(hotelA), "averagePrice");
    }

    @Test
    void RM_17_updatePrice100To100_00_noRecalculation() throws Exception {
        RoomType type = newType(hotelA, "T", "100");
        Room room = newRoom(type, "117");
        // Sentinel: a recalculation would overwrite it with AVG(price) = 100.
        setAveragePrice("1");
        assertStatus(200, put(URL + "/" + room.getId(), managerA, body("117", type.getId(), new BigDecimal("100.00"))));
        assertMoney("1", averagePrice(hotelA), "averagePrice must not be recalculated");
    }

    // ------------------------------------------------------------------ delete

    @Test
    void RM_18_deleteWithHeldNightsFromToday_returns409() throws Exception {
        Room room = newRoom(newType(hotelA, "T"), "118");
        newBooking(room, today(), today().plusDays(2), PaymentStatus.Completed, true);
        assertError(409, "upcoming bookings", delete(URL + "/" + room.getId(), managerA));
        assertEquals(1, count("SELECT COUNT(*) FROM rooms WHERE id = ?", room.getId()));
        verify(mediaService, never()).deleteAllOfOwner(any(), anyLong());
    }

    @Test
    void RM_19_deleteWithOnlyBookingHistory_returns409_suggestsMaintenance() throws Exception {
        Room room = newRoom(newType(hotelA, "T"), "119");
        newBooking(room, today().minusDays(10), today().minusDays(8), PaymentStatus.Completed, false);
        assertError(409, "MAINTENANCE", delete(URL + "/" + room.getId(), managerA));
        assertEquals(1, count("SELECT COUNT(*) FROM rooms WHERE id = ?", room.getId()));
    }

    @Test
    void RM_20_cascadeFalse_externalHotspots_returns409WithList() throws Exception {
        Room room = newRoom(newType(hotelA, "T"), "120");
        when(mediaService.findOwnerBlockers(MediaOwnerType.ROOM, room.getId()))
                .thenReturn(List.of("Hotspot 1 in tour X", "Hotspot 2 in tour Y"));
        Resp r = delete(URL + "/" + room.getId(), managerA, Map.of("cascade", "false"));
        assertStatus(409, r);
        assertEquals(List.of("Hotspot 1 in tour X", "Hotspot 2 in tour Y"), errors(r));
        assertEquals(1, count("SELECT COUNT(*) FROM rooms WHERE id = ?", room.getId()));
        verify(mediaService, never()).deleteAllOfOwner(any(), anyLong());
    }

    @Test
    void RM_21_cascadeTrue_externalHotspots_deleted() throws Exception {
        Room room = newRoom(newType(hotelA, "T"), "121");
        when(mediaService.findOwnerBlockers(MediaOwnerType.ROOM, room.getId())).thenReturn(List.of("Hotspot 1"));
        assertStatus(200, delete(URL + "/" + room.getId(), managerA, Map.of("cascade", "true")));
        assertEquals(0, count("SELECT COUNT(*) FROM rooms WHERE id = ?", room.getId()));
        verify(mediaService).deleteAllOfOwner(MediaOwnerType.ROOM, room.getId());
    }

    @Test
    void RM_22_deleteValid_mediaCleaned_averagePriceRecalculated() throws Exception {
        RoomType type = newType(hotelA, "T", "1000000");
        Room room = newRoom(type, "122");
        Room cheap = newRoom(type, "122B");
        jdbc.update("UPDATE rooms SET price = 500000 WHERE id = ?", cheap.getId());
        setAveragePrice("750000");
        assertStatus(200, delete(URL + "/" + room.getId(), managerA));
        assertEquals(0, count("SELECT COUNT(*) FROM rooms WHERE id = ?", room.getId()));
        verify(mediaService).deleteAllOfOwner(MediaOwnerType.ROOM, room.getId());
        assertMoney("500000", averagePrice(hotelA), "averagePrice");
    }

    @Test
    void RM_23_deleteLastRoom_noErrorWhenAvgHasNoData() throws Exception {
        Room room = newRoom(newType(hotelA, "T"), "123");
        setAveragePrice("1000000");
        assertStatus(200, delete(URL + "/" + room.getId(), managerA));
        assertNull(averagePrice(hotelA));
    }

    // ------------------------------------------------------------------ public read

    @Test
    void RM_24_publicRead_noToken_succeeds_notWishlisted() throws Exception {
        Room room = newRoom(newType(hotelA, "T"), "124");
        newWishlist(customer, room);
        Resp r = get("/api/v1/rooms/" + room.getId(), null);
        assertStatus(200, r);
        assertEquals(room.getId(), r.data().get("id").asLong());
        assertFalse(r.data().get("wishlisted").asBoolean(), "no token -> no wishlist state");
    }

    @Test
    void RM_25_readWithToken_wishlistedFlag() throws Exception {
        RoomType type = newType(hotelA, "T");
        Room liked = newRoom(type, "125A");
        Room other = newRoom(type, "125B");
        newWishlist(customer, liked);
        assertTrue(get("/api/v1/rooms/" + liked.getId(), customer).data().get("wishlisted").asBoolean());
        assertFalse(get("/api/v1/rooms/" + other.getId(), customer).data().get("wishlisted").asBoolean());
    }

    @Test
    void RM_26_readRoomWithDiscountAndBooking_tagsAndRanges() throws Exception {
        Room room = newRoom(newType(hotelA, "T"), "126");
        LocalDate dToday = DiscountPricing.today();
        newDiscount(hotelA, "Promo", dToday, dToday.plusDays(30), room);
        newBooking(room, today().plusDays(5), today().plusDays(7), PaymentStatus.Completed, true);
        Resp r = get("/api/v1/rooms/" + room.getId(), null);
        assertStatus(200, r);
        assertTrue(r.data().get("discounts").size() >= 1, "discount tags expected: " + r.data().get("discounts"));
        assertEquals(uname("Promo"), r.data().get("discounts").get(0).get("name").asText());
        assertTrue(r.data().get("unavailableRanges").size() >= 1, "unavailable ranges expected: " + r.data());
    }

    @Test
    void RM_27_publicReadUnknownId_returns400() throws Exception {
        assertError(400, "This room is not exist", get("/api/v1/rooms/987654321", null));
    }

    @Test
    void RM_28_managerReadOtherHotelsRoom_returns404() throws Exception {
        Room room = newRoom(newType(hotelB, "TB"), "128");
        assertError(404, "Room not found", get(URL + "/" + room.getId(), managerA));
    }
}
