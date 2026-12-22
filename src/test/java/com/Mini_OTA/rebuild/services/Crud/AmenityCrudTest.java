package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

// CrudServicesTest.md §8 — AmenityService, /api/v1/amenity, /api/v1/amenity_list.
@Tag("mysql")
class AmenityCrudTest extends CrudFixture {
    private static final String URL = "/api/v1/amenity";

    private Map<String, Object> body(String name, String icon, AmenityScope scope) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("icon", icon);
        m.put("scope", scope == null ? null : scope.name());
        return m;
    }

    private Map<String, Object> updateBody(Long id, String name, String icon, AmenityScope scope) {
        Map<String, Object> m = body(name, icon, scope);
        m.put("id", id);
        return m;
    }

    private long amenitiesNamed(String name) {
        return count("SELECT COUNT(*) FROM amenities WHERE LOWER(name) = LOWER(?)", name);
    }

    private void attachToType(Amenities amenity, RoomType type) {
        jdbc.update("INSERT INTO room_type_amenities (room_type_id, amenity_id) VALUES (?, ?)", type.getId(), amenity.getId());
    }

    private void attachToHotel(Amenities amenity, Hotel hotel) {
        jdbc.update("INSERT INTO hotel_amenities (hotel_id, amenity_id) VALUES (?, ?)", hotel.getId(), amenity.getId());
    }

    @Test
    void AM_01_create_trimsName() throws Exception {
        Resp r = post(URL, admin, body("   " + uname("Trim") + "   ", " icon-trim ", AmenityScope.ROOM));
        assertStatus(201, r);
        assertEquals(uname("Trim"), r.data().get("name").asText());
        assertEquals(uname("Trim"), jdbc.queryForObject("SELECT name FROM amenities WHERE id = ?", String.class,
                r.data().get("id").asLong()));
    }

    @Test
    void AM_02_create_nullScope_storedRoom() throws Exception {
        Resp r = post(URL, admin, body(uname("NoScope"), "icon", null));
        assertStatus(201, r);
        assertEquals("ROOM", r.data().get("scope").asText());
        assertEquals("ROOM", jdbc.queryForObject("SELECT scope FROM amenities WHERE id = ?", String.class,
                r.data().get("id").asLong()));
    }

    @Test
    void AM_03_create_duplicateSameScopeDifferentCase_returns409() throws Exception {
        newAmenity("Wifi", AmenityScope.ROOM);
        Resp r = post(URL, admin, body(uname("Wifi").toUpperCase(Locale.ROOT), "icon", AmenityScope.ROOM));
        assertError(409, "already exists", r);
        assertEquals(1, amenitiesNamed(uname("Wifi")));
    }

    @Test
    void AM_04_create_sameNameOtherScope_succeeds() throws Exception {
        newAmenity("Parking", AmenityScope.ROOM);
        Resp r = post(URL, admin, body(uname("Parking"), "icon", AmenityScope.HOTEL));
        assertStatus(201, r);
        assertEquals(2, amenitiesNamed(uname("Parking")));
    }

    @Test
    void AM_05_notAdmin_returns403() throws Exception {
        Amenities existing = newAmenity("Locked", AmenityScope.ROOM);
        assertStatus(403, post(URL, managerA, body(uname("Nope"), "icon", null)));
        assertStatus(403, put(URL, managerA, updateBody(existing.getId(), uname("Hack"), "icon", null)));
        assertStatus(403, delete(URL + "/" + existing.getId(), managerA));
        assertStatus(403, post("/api/v1/amenity_list", managerA, List.of(body(uname("Nope2"), "icon", null))));
        assertEquals(0, amenitiesNamed(uname("Nope")));
        assertEquals(uname("Locked"), jdbc.queryForObject("SELECT name FROM amenities WHERE id = ?", String.class, existing.getId()));
    }

    @Test
    void AM_06_update_nullScope_keepsScope() throws Exception {
        Amenities a = newAmenity("Keep", AmenityScope.HOTEL);
        Resp r = put(URL, admin, updateBody(a.getId(), uname("Keep2"), "icon2", null));
        assertStatus(200, r);
        assertEquals("HOTEL", r.data().get("scope").asText());
        assertEquals("HOTEL", jdbc.queryForObject("SELECT scope FROM amenities WHERE id = ?", String.class, a.getId()));
    }

    @Test
    void AM_07_update_changeScope_notAssigned_succeeds() throws Exception {
        Amenities a = newAmenity("Free", AmenityScope.ROOM);
        Resp r = put(URL, admin, updateBody(a.getId(), uname("Free"), "icon", AmenityScope.HOTEL));
        assertStatus(200, r);
        assertEquals("HOTEL", jdbc.queryForObject("SELECT scope FROM amenities WHERE id = ?", String.class, a.getId()));
    }

    @Test
    void AM_08_update_changeScope_assigned_returns409() throws Exception {
        Amenities a = newAmenity("Used", AmenityScope.ROOM);
        attachToType(a, newType(hotelA, "T"));
        Resp r = put(URL, admin, updateBody(a.getId(), uname("Used"), "icon", AmenityScope.HOTEL));
        assertError(409, "in use", r);
        assertEquals("ROOM", jdbc.queryForObject("SELECT scope FROM amenities WHERE id = ?", String.class, a.getId()));
    }

    @Test
    void AM_09_update_renameAndIcon_assigned_succeeds() throws Exception {
        Amenities a = newAmenity("Rename", AmenityScope.HOTEL);
        attachToHotel(a, hotelA);
        Resp r = put(URL, admin, updateBody(a.getId(), uname("Renamed"), "icon-new", null));
        assertStatus(200, r);
        Map<String, Object> row = row("SELECT name, icon FROM amenities WHERE id = ?", a.getId());
        assertEquals(uname("Renamed"), row.get("name"));
        assertEquals("icon-new", row.get("icon"));
        assertEquals(1, count("SELECT COUNT(*) FROM hotel_amenities WHERE amenity_id = ?", a.getId()));
    }

    @Test
    void AM_10_update_toOtherAmenitysNameSameScope_returns409() throws Exception {
        newAmenity("Taken", AmenityScope.ROOM);
        Amenities a = newAmenity("Mine", AmenityScope.ROOM);
        Resp r = put(URL, admin, updateBody(a.getId(), uname("taken"), "icon", null));
        assertError(409, "already exists", r);
        assertEquals(uname("Mine"), jdbc.queryForObject("SELECT name FROM amenities WHERE id = ?", String.class, a.getId()));
    }

    @Test
    void AM_11_update_unknownId_returns404() throws Exception {
        Resp r = put(URL, admin, updateBody(987_654_321L, uname("Ghost"), "icon", null));
        assertError(404, "Amenity not exist", r);
        assertEquals(0, amenitiesNamed(uname("Ghost")));
    }

    @Test
    void AM_12_delete_assigned_detachesAndReturnsIds() throws Exception {
        Amenities room = newAmenity("RoomUsed", AmenityScope.ROOM);
        Amenities hotel = newAmenity("HotelUsed", AmenityScope.HOTEL);
        RoomType t1 = newType(hotelA, "T1");
        RoomType t2 = newType(hotelB, "T2");
        attachToType(room, t1);
        attachToType(room, t2);
        attachToHotel(hotel, hotelA);

        Resp r1 = delete(URL + "/" + room.getId(), admin);
        assertStatus(200, r1);
        assertEquals(Set.of(t1.getId(), t2.getId()), new HashSet<>(ids(r1.data().get("roomTypeIds"))));
        assertEquals(0, r1.data().get("hotelIds").size());
        assertEquals(0, count("SELECT COUNT(*) FROM room_type_amenities WHERE amenity_id = ?", room.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM amenities WHERE id = ?", room.getId()));

        Resp r2 = delete(URL + "/" + hotel.getId(), admin);
        assertStatus(200, r2);
        assertEquals(List.of(hotelA.getId()), ids(r2.data().get("hotelIds")));
        assertEquals(0, r2.data().get("roomTypeIds").size());
        assertEquals(0, count("SELECT COUNT(*) FROM hotel_amenities WHERE amenity_id = ?", hotel.getId()));
        assertEquals(2, count("SELECT COUNT(*) FROM room_types WHERE id IN (?, ?)", t1.getId(), t2.getId()), "room types kept");
    }

    @Test
    void AM_13_delete_unassigned_returnsEmptyLists() throws Exception {
        Amenities a = newAmenity("Lonely", AmenityScope.ROOM);
        Resp r = delete(URL + "/" + a.getId(), admin);
        assertStatus(200, r);
        assertTrue(r.data().get("roomTypeIds").isArray());
        assertEquals(0, r.data().get("roomTypeIds").size());
        assertTrue(r.data().get("hotelIds").isArray());
        assertEquals(0, r.data().get("hotelIds").size());
        assertEquals(0, count("SELECT COUNT(*) FROM amenities WHERE id = ?", a.getId()));
    }

    @Test
    void AM_14_bulk_skipsBlankDuplicateExisting_createsRest() throws Exception {
        newAmenity("Exists", AmenityScope.ROOM);
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(body("   ", "icon", null));                         // blank name
        list.add(body(uname("NoIcon"), "  ", null));                 // blank icon
        list.add(body(uname("New1"), "icon", null));                 // created
        list.add(body(uname("new1"), "icon", AmenityScope.ROOM));    // duplicate in the list
        list.add(body(uname("Exists"), "icon", AmenityScope.ROOM));  // already exists
        list.add(body(uname("New2"), "icon", AmenityScope.HOTEL));   // created
        Resp r = post("/api/v1/amenity_list", admin, list);
        // Spec: invalid / duplicate / existing items are skipped without an error.
        assertStatus(201, r);
        List<String> names = new ArrayList<>();
        r.data().forEach(n -> names.add(n.get("name").asText()));
        assertEquals(List.of(uname("New1"), uname("New2")), names);
        assertEquals(1, amenitiesNamed(uname("New1")));
        assertEquals(1, amenitiesNamed(uname("Exists")));
        assertEquals(0, amenitiesNamed(uname("NoIcon")));
    }

    @Test
    void AM_15_listByScope_returnsOnlyThatScope() throws Exception {
        Amenities room = newAmenity("ListRoom", AmenityScope.ROOM);
        Amenities hotel = newAmenity("ListHotel", AmenityScope.HOTEL);
        Resp r = get(URL, null, Map.of("scope", "HOTEL"));
        assertStatus(200, r);
        Set<String> scopes = new HashSet<>();
        Set<Long> got = new HashSet<>();
        r.data().forEach(n -> {
            scopes.add(n.get("scope").asText());
            got.add(n.get("id").asLong());
        });
        assertEquals(Set.of("HOTEL"), scopes);
        assertTrue(got.contains(hotel.getId()));
        assertFalse(got.contains(room.getId()));
    }
}
