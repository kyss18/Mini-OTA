package com.Mini_OTA.rebuild.services.Room;

import com.Mini_OTA.rebuild.domain.RoomType;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

// RemakeRelationShipTest.md mục 5 (Amenities) + RemakeRelationshipApi.md mục 3
// (PUT /api/manager/hotel/amenities).
@Tag("mysql")
class AmenityApiIntegrationTest extends RoomFixture {

    private static final String URL = "/api/v1/amenity";

    private Map<String, Object> amenityBody(String name, String scope) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("icon", "icon");
        if (scope != null) m.put("scope", scope);
        return m;
    }

    // ------------------------------------------------------------------ admin CRUD

    @Test
    void adminCrud_createReadUpdateDelete() throws Exception {
        Resp created = post(URL, admin, amenityBody(uname("Bathtub"), "ROOM"));
        assertStatus(201, created);
        long id = created.data().get("id").asLong();
        assertEquals("ROOM", created.data().get("scope").asText());
        assertNull(created.data().get("roomTypes"));
        assertNull(created.data().get("hotels"));

        Resp hotelScoped = post(URL, admin, amenityBody(uname("Spa"), "HOTEL"));
        assertStatus(201, hotelScoped);

        Resp listHotel = get(URL, null, Map.of("scope", "HOTEL"));
        assertStatus(200, listHotel);
        List<Long> hotelIdsList = ids(listHotel.data());
        assertTrue(hotelIdsList.contains(hotelScoped.data().get("id").asLong()));
        assertFalse(hotelIdsList.contains(id), "scope filter");

        Map<String, Object> upd = amenityBody(uname("Bathtub2"), null);
        upd.put("id", id);
        Resp updated = put(URL, admin, upd);
        assertStatus(200, updated);
        assertEquals(uname("Bathtub2"), updated.data().get("name").asText());
        assertEquals("ROOM", updated.data().get("scope").asText(), "null scope keeps current");

        assertStatus(200, delete(URL + "/" + id, admin));
        assertEquals(0, count("SELECT COUNT(*) FROM amenities WHERE id = ?", id));
    }

    @Test
    void create_withoutScope_defaultsToRoom() throws Exception {
        Resp r = post(URL, admin, amenityBody(uname("NoScope"), null));
        assertStatus(201, r);
        assertEquals("ROOM", r.data().get("scope").asText());
    }

    @Test
    void managerCallingAdminEndpoints_shouldReturn403() throws Exception {
        assertStatus(403, post(URL, managerA, amenityBody(uname("X"), "ROOM")));
        Map<String, Object> upd = amenityBody(uname("X"), "ROOM");
        upd.put("id", roomWifi.getId());
        assertStatus(403, put(URL, managerA, upd));
        assertStatus(403, delete(URL + "/" + roomWifi.getId(), managerA));
        assertStatus(403, post(URL + "_list", managerA, List.of(amenityBody(uname("Y"), "ROOM"))));
        assertEquals(1, count("SELECT COUNT(*) FROM amenities WHERE id = ?", roomWifi.getId()));
    }

    @Test
    void anonymousCallingAdminEndpoints_shouldReturn401() throws Exception {
        assertStatus(401, post(URL, null, amenityBody(uname("X"), "ROOM")));
    }

    @Test
    void create_nameNormalized_trimAndCaseInsensitive_isDuplicateInSameScope() throws Exception {
        assertStatus(201, post(URL, admin, amenityBody(uname("wifi2"), "ROOM")));
        Resp dup = post(URL, admin, amenityBody("  " + uname("WIFI2") + "  ", "ROOM"));
        assertStatus(409, dup);
        assertEquals(1, count("SELECT COUNT(*) FROM amenities WHERE name = ?", uname("wifi2")));
    }

    @Test
    void create_shouldReturn409_notServerError_whenNameDiffersOnlyByAccents() throws Exception {
        assertStatus(201, post(URL, admin, amenityBody(uname("Ho boi"), "HOTEL")));
        assertStatus(409, post(URL, admin, amenityBody(uname("Hồ bơi"), "HOTEL")));
    }

    @Test
    void create_sameNameInOtherScope_isAllowed() throws Exception {
        // roomWifi (ROOM) có sẵn -> cùng tên ở HOTEL vẫn tạo được.
        Resp r = post(URL, admin, amenityBody(roomWifi.getName(), "HOTEL"));
        assertStatus(201, r);
        assertEquals("HOTEL", r.data().get("scope").asText());
    }

    @Test
    void create_storesTrimmedName_andValidatesRequired() throws Exception {
        Resp r = post(URL, admin, amenityBody("   " + uname("Kettle") + "   ", "ROOM"));
        assertStatus(201, r);
        assertEquals(uname("Kettle"), r.data().get("name").asText());
        assertBadRequest(post(URL, admin, amenityBody("   ", "ROOM")), "Amenity name is required");
    }

    @Test
    void update_toNameOfAnotherAmenityInSameScope_returns409() throws Exception {
        Map<String, Object> upd = amenityBody(" " + roomWifi.getName().toLowerCase(Locale.ROOT) + " ", "ROOM");
        upd.put("id", roomMinibar.getId());
        assertStatus(409, put(URL, admin, upd));
    }

    @Test
    void update_scopeOfAmenityInUse_returns409() throws Exception {
        newType(hotelA, "Deluxe", "100000", roomWifi);
        Map<String, Object> upd = amenityBody(roomWifi.getName(), "HOTEL");
        upd.put("id", roomWifi.getId());
        assertStatus(409, put(URL, admin, upd));
    }

    @Test
    void createList_skipsDuplicatesWithinScope() throws Exception {
        Resp r = post(URL + "_list", admin, List.of(
                amenityBody(uname("Safe"), "ROOM"),
                amenityBody(" " + uname("SAFE"), "ROOM"),
                amenityBody(uname("Safe"), "HOTEL"),
                amenityBody(roomWifi.getName(), "ROOM")));
        assertStatus(201, r);
        assertEquals(2, r.data().size(), r.raw());
    }

    @Test
    void delete_unlinksFromRoomTypesAndHotels() throws Exception {
        RoomType type = newType(hotelA, "Deluxe", "100000", roomWifi, roomMinibar);
        assertStatus(200, put("/api/manager/hotel/amenities", managerA, Map.of("amenityIds", List.of(hotelPool.getId()))));

        Resp r = delete(URL + "/" + roomWifi.getId(), admin);
        assertStatus(200, r);
        assertEquals(List.of(type.getId()), ids(r.data().get("roomTypeIds")));
        assertEquals(0, count("SELECT COUNT(*) FROM room_type_amenities WHERE amenity_id = ?", roomWifi.getId()));
        assertEquals(1, count("SELECT COUNT(*) FROM room_type_amenities WHERE room_type_id = ?", type.getId()));

        Resp h = delete(URL + "/" + hotelPool.getId(), admin);
        assertStatus(200, h);
        assertEquals(List.of(hotelA.getId()), ids(h.data().get("hotelIds")));
        assertEquals(0, count("SELECT COUNT(*) FROM hotel_amenities WHERE hotel_id = ?", hotelA.getId()));
    }

    // ------------------------------------------------------------------ hotel amenities

    @Test
    void setHotelAmenities_acceptsHotelScope_andReplacesWholeSet() throws Exception {
        Resp first = put("/api/manager/hotel/amenities", managerA,
                Map.of("amenityIds", List.of(hotelPool.getId(), hotelParking.getId(), hotelPool.getId())));
        assertStatus(200, first);
        assertEquals(List.of(hotelPool.getId(), hotelParking.getId()), ids(first.data()));

        Resp second = put("/api/manager/hotel/amenities", managerA, Map.of("amenityIds", List.of(hotelParking.getId())));
        assertStatus(200, second);
        assertEquals(List.of(hotelParking.getId()),
                jdbc.queryForList("SELECT amenity_id FROM hotel_amenities WHERE hotel_id = ?", Long.class, hotelA.getId()));

        Resp detail = get("/api/v1/hotels/" + hotelA.getId(), null);
        assertEquals(List.of(hotelParking.getId()), ids(detail.data().get("amenities")));

        Map<String, Object> clear = new LinkedHashMap<>();
        clear.put("amenityIds", null);
        assertStatus(200, put("/api/manager/hotel/amenities", managerA, clear));
        assertEquals(0, count("SELECT COUNT(*) FROM hotel_amenities WHERE hotel_id = ?", hotelA.getId()));
    }

    @Test
    void setHotelAmenities_rejectsRoomScopeOrUnknownIds_with400_andKeepsCurrentSet() throws Exception {
        assertStatus(200, put("/api/manager/hotel/amenities", managerA, Map.of("amenityIds", List.of(hotelPool.getId()))));

        assertBadRequest(put("/api/manager/hotel/amenities", managerA,
                Map.of("amenityIds", List.of(hotelParking.getId(), roomWifi.getId()))), String.valueOf(roomWifi.getId()));
        assertBadRequest(put("/api/manager/hotel/amenities", managerA,
                Map.of("amenityIds", List.of(987654321L))), "987654321");

        assertEquals(List.of(hotelPool.getId()),
                jdbc.queryForList("SELECT amenity_id FROM hotel_amenities WHERE hotel_id = ?", Long.class, hotelA.getId()));
    }

    @Test
    void setHotelAmenities_onlyTouchesCallersHotel_ignoringHotelIdInBody() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("hotelId", hotelB.getId());
        body.put("amenityIds", List.of(hotelPool.getId()));
        assertStatus(200, put("/api/manager/hotel/amenities", managerA, body));
        assertEquals(1, count("SELECT COUNT(*) FROM hotel_amenities WHERE hotel_id = ?", hotelA.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM hotel_amenities WHERE hotel_id = ?", hotelB.getId()));
    }

    @Test
    void setHotelAmenities_security() throws Exception {
        Map<String, Object> body = Map.of("amenityIds", List.of(hotelPool.getId()));
        assertStatus(401, put("/api/manager/hotel/amenities", null, body));
        assertStatus(403, put("/api/manager/hotel/amenities", readOnlyA, body));
        assertStatus(403, put("/api/manager/hotel/amenities", noHotel, body));
    }

    @Test
    void roomTypeDto_amenityShape() throws Exception {
        Map<String, Object> body = typeBody("Deluxe", 100000, 2);
        body.put("amenityIds", List.of(roomWifi.getId()));
        JsonNode d = createType(managerA, body);
        JsonNode a = d.get("amenities").get(0);
        assertEquals(roomWifi.getId(), a.get("id").asLong());
        assertEquals(roomWifi.getName(), a.get("name").asText());
        assertEquals("ROOM", a.get("scope").asText());
    }
}
