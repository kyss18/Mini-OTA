package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@Tag("mysql")
class RoomTypeCrudTest extends CrudFixture {
    private static final String URL = "/api/manager/room-types";

    private Map<String, Object> body(String label, Long... amenityIds) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", label == null ? null : uname(label));
        m.put("price", 800000);
        m.put("capacity", 2);
        m.put("amenityIds", List.of(amenityIds));
        return m;
    }

    private long typesNamed(String name) {
        return count("SELECT COUNT(*) FROM room_types WHERE name = ?", name);
    }

    @Test
    void RT_01_create_valid_belongsToManagersHotel() throws Exception {
        Amenities wifi = newAmenity("Wifi", AmenityScope.ROOM);
        Resp r = post(URL, managerA, body("Deluxe", wifi.getId()));
        assertStatus(201, r);
        long id = r.data().get("id").asLong();
        assertEquals(uname("Deluxe"), r.data().get("name").asText());
        assertEquals(hotelA.getId(), count("SELECT hotel_id FROM room_types WHERE id = ?", id));
        assertEquals(List.of(wifi.getId()), ids(r.data().get("amenities")));
    }

    @Test
    void RT_02_create_hotelIdInBody_isIgnored() throws Exception {
        Map<String, Object> b = body("Ignore");
        b.put("hotelId", hotelB.getId());
        Resp r = post(URL, managerA, b);
        assertStatus(201, r);
        assertEquals(hotelA.getId(), count("SELECT hotel_id FROM room_types WHERE id = ?", r.data().get("id").asLong()));
        assertEquals(0, count("SELECT COUNT(*) FROM room_types WHERE hotel_id = ?", hotelB.getId()));
    }

    @Test
    void RT_03_create_duplicateName_returns409() throws Exception {
        newType(hotelA, "Dup");
        Resp r = post(URL, managerA, body("Dup"));
        assertError(409, "already exists", r);
        assertEquals(1, typesNamed(uname("Dup")));
    }

    @Test
    void RT_04_create_duplicateNameDifferentCase_returns409() throws Exception {
        newType(hotelA, "Case");
        Map<String, Object> b = body(null);
        b.put("name", uname("Case").toUpperCase(Locale.ROOT));
        Resp r = post(URL, managerA, b);
        assertStatus(409, r);
        assertEquals(1, count("SELECT COUNT(*) FROM room_types WHERE hotel_id = ?", hotelA.getId()));
    }

    @Test
    void RT_05_create_sameNameOtherHotel_succeeds() throws Exception {
        newType(hotelB, "Shared");
        Resp r = post(URL, managerA, body("Shared"));
        assertStatus(201, r);
        assertEquals(2, typesNamed(uname("Shared")));
    }

    @Test
    void RT_06_create_unknownAmenityId_returns400ListingIds() throws Exception {
        long unknown = 987_654_321L;
        Resp r = post(URL, managerA, body("BadAm", unknown));
        assertError(400, String.valueOf(unknown), r);
        assertEquals(0, typesNamed(uname("BadAm")));
    }

    @Test
    void RT_07_create_hotelScopeAmenity_returns400ListingIds() throws Exception {
        Amenities pool = newAmenity("Pool", AmenityScope.HOTEL);
        Resp r = post(URL, managerA, body("Scope", pool.getId()));
        assertError(400, String.valueOf(pool.getId()), r);
        assertEquals(0, typesNamed(uname("Scope")));
    }

    @Test
    void RT_08_create_nullBooleans_storedFalse() throws Exception {
        Map<String, Object> b = body("Bools");
        b.put("allowSmoking", null);
        b.put("allowPets", null);
        b.put("cancellationPolicy", null);
        Resp r = post(URL, managerA, b);
        assertStatus(201, r);
        Map<String, Object> row = row("SELECT allow_smoking, allow_pets, cancellation_policy FROM room_types WHERE id = ?",
                r.data().get("id").asLong());
        row.values().forEach(v -> assertEquals(Boolean.FALSE, toBool(v), "boolean stored: " + row));
        assertFalse(r.data().get("allowSmoking").asBoolean());
    }

    private static Boolean toBool(Object v) {
        if (v instanceof Boolean b) return b;
        if (v instanceof Number n) return n.intValue() != 0;
        if (v instanceof byte[] bytes) return bytes.length > 0 && bytes[0] != 0;
        return v == null ? null : Boolean.valueOf(v.toString());
    }

    @Test
    void RT_09_update_replacesWholeAmenitySet() throws Exception {
        Amenities wifi = newAmenity("Wifi", AmenityScope.ROOM);
        Amenities minibar = newAmenity("Minibar", AmenityScope.ROOM);
        Amenities tv = newAmenity("Tv", AmenityScope.ROOM);
        RoomType type = newType(hotelA, "Upd", wifi, minibar);
        Resp r = put(URL + "/" + type.getId(), managerA, body("Upd", tv.getId()));
        assertStatus(200, r);
        assertEquals(List.of(tv.getId()), ids(r.data().get("amenities")));
        assertEquals(List.of(tv.getId()),
                jdbc.queryForList("SELECT amenity_id FROM room_type_amenities WHERE room_type_id = ?", Long.class, type.getId()));
    }

    @Test
    void RT_10_update_keepOwnName_succeeds() throws Exception {
        RoomType type = newType(hotelA, "Same");
        Map<String, Object> b = body("Same");
        b.put("capacity", 4);
        Resp r = put(URL + "/" + type.getId(), managerA, b);
        assertStatus(200, r);
        assertEquals(4, r.data().get("capacity").asInt());
    }

    @Test
    void RT_11_update_toOtherTypesName_returns409() throws Exception {
        newType(hotelA, "Taken");
        RoomType type = newType(hotelA, "Mine");
        Resp r = put(URL + "/" + type.getId(), managerA, body("Taken"));
        assertError(409, "already exists", r);
        assertEquals(uname("Mine"), jdbc.queryForObject("SELECT name FROM room_types WHERE id = ?", String.class, type.getId()));
    }

    @Test
    void RT_12_update_samePrice_averagePriceUnchanged() throws Exception {
        RoomType type = newType(hotelA, "Avg", "800000.00");
        jdbc.update("UPDATE hotels SET average_price = ? WHERE id = ?", new BigDecimal("1"), hotelA.getId());
        assertStatus(200, put(URL + "/" + type.getId(), managerA, body("Avg")));
        assertMoney("1", averagePrice(hotelA), "averagePrice must not be recalculated");
    }

    @Test
    void RT_12b_createUpdateDelete_recalculateAveragePrice() throws Exception {
        RoomType type = newType(hotelA, "Avg", "1000000");
        Resp created = post(URL, managerA, body("Avg2"));
        assertStatus(201, created);
        assertMoney("900000", averagePrice(hotelA), "after create");
        assertStatus(200, put(URL + "/" + type.getId(), managerA, body("Avg")));
        assertMoney("800000", averagePrice(hotelA), "after price change");
        assertStatus(200, delete(URL + "/" + type.getId(), managerA));
        assertStatus(200, delete(URL + "/" + created.data().get("id").asLong(), managerA));
        assertNull(averagePrice(hotelA), "no room type left");
    }

    @Test
    void RT_13_otherHotelsType_readUpdateDelete_return404() throws Exception {
        RoomType other = newType(hotelB, "Other");
        String url = URL + "/" + other.getId();
        assertError(404, "Room type not found", get(url, managerA));
        assertError(404, "Room type not found", put(url, managerA, body("Hack")));
        assertError(404, "Room type not found", delete(url, managerA));
        assertEquals(uname("Other"), jdbc.queryForObject("SELECT name FROM room_types WHERE id = ?", String.class, other.getId()));
    }

    @Test
    void RT_14_unknownId_readUpdateDelete_return404() throws Exception {
        String url = URL + "/987654321";
        assertError(404, "Room type not found", get(url, managerA));
        assertError(404, "Room type not found", put(url, managerA, body("Nope")));
        assertError(404, "Room type not found", delete(url, managerA));
    }

    @Test
    void RT_15_delete_withRooms_returns409_notDeleted() throws Exception {
        RoomType type = newType(hotelA, "HasRoom");
        newRoom(type, "201");
        Resp r = delete(URL + "/" + type.getId(), managerA);
        assertError(409, "room(s)", r);
        assertEquals(1, count("SELECT COUNT(*) FROM room_types WHERE id = ?", type.getId()));
    }

    @Test
    void RT_15b_delete_usedByDiscount_returns409_andKeepsTheDiscountLink() throws Exception {
        RoomType type = newType(hotelA, "HasDiscount");
        Discounts discount = newDiscount(hotelA, "UsesType", today(), today().plusDays(5));
        jdbc.update("INSERT INTO discount_room_types (discount_id, room_type_id) VALUES (?, ?)", discount.getId(), type.getId());
        Resp r = delete(URL + "/" + type.getId(), managerA);
        assertError(409, "Room type is still used by 1 discount(s)", r);
        assertEquals(1, count("SELECT COUNT(*) FROM room_types WHERE id = ?", type.getId()));
        assertEquals(1, count("SELECT COUNT(*) FROM discount_room_types WHERE discount_id = ? AND room_type_id = ?",
                discount.getId(), type.getId()));
    }

    @Test
    void RT_16_delete_withBookings_returns409_notDeleted() throws Exception {
        RoomType type = newType(hotelA, "HasBooking");
        Room room = newRoom(type, "301");
        newBooking(room, today().minusDays(10), today().minusDays(8), PaymentStatus.Completed, false);
        Resp r = delete(URL + "/" + type.getId(), managerA);
        assertError(409, "booking(s)", r);
        assertEquals(1, count("SELECT COUNT(*) FROM room_types WHERE id = ?", type.getId()));
        assertEquals(1, count("SELECT COUNT(*) FROM booking_rooms WHERE room_id = ?", room.getId()));
    }

    @Test
    void RT_17_delete_withRoomsAndBookings_returns409WithBothErrors() throws Exception {
        RoomType type = newType(hotelA, "Both");
        Room room = newRoom(type, "401");
        newBooking(room, today().minusDays(5), today().minusDays(3), PaymentStatus.Completed, false);
        Resp r = delete(URL + "/" + type.getId(), managerA);
        assertStatus(409, r);
        List<String> errs = errors(r);
        assertEquals(2, errs.size(), "both reasons expected: " + errs);
        assertTrue(errs.stream().anyMatch(e -> e.contains("room(s)")), errs.toString());
        assertTrue(errs.stream().anyMatch(e -> e.contains("booking(s)")), errs.toString());
        assertTrue(r.body().get("error").isArray());
        assertEquals(1, count("SELECT COUNT(*) FROM room_types WHERE id = ?", type.getId()));
    }

    @Test
    void RT_18_delete_valid_deletedAndThumbnailCleaned() throws Exception {
        RoomType type = newType(hotelA, "Gone");
        Resp r = delete(URL + "/" + type.getId(), managerA);
        assertStatus(200, r);
        assertEquals(0, count("SELECT COUNT(*) FROM room_types WHERE id = ?", type.getId()));
        verify(mediaService).deleteAllOfOwner(MediaOwnerType.ROOM_TYPE, type.getId());
    }

    @Test
    void RT_18b_delete_rejected_mediaNotTouched() throws Exception {
        RoomType type = newType(hotelA, "Kept");
        newRoom(type, "501");
        assertStatus(409, delete(URL + "/" + type.getId(), managerA));
        verify(mediaService, never()).deleteAllOfOwner(any(), anyLong());
    }

    @Test
    void RT_19_list_onlyManagersHotel() throws Exception {
        RoomType mine = newType(hotelA, "Mine1");
        RoomType mine2 = newType(hotelA, "Mine2");
        newType(hotelB, "Theirs");
        Resp r = get(URL, managerA);
        assertStatus(200, r);
        assertEquals(List.of(mine.getId(), mine2.getId()), ids(r.data()));
        Set<Long> hotelsOfList = new HashSet<>(jdbc.queryForList(
                "SELECT DISTINCT hotel_id FROM room_types WHERE id IN (" + in(ids(r.data())) + ")", Long.class));
        assertEquals(Set.of(hotelA.getId()), hotelsOfList);
        verify(mediaService, never()).deleteAllOfOwner(eq(MediaOwnerType.ROOM_TYPE), anyLong());
    }
}
