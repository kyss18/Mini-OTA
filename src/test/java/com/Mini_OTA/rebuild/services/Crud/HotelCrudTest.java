package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.domain.request.Hotels.ReqCreateHotelDTO;
import com.Mini_OTA.rebuild.search.documents.HotelsDocuments;
import com.Mini_OTA.rebuild.service.crud.HotelCrud;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// CrudServicesTest.md §5 — HotelService, /api/v1/hotels.
// `admin` (hotel 0) holds HOTEL_CREATE / *_ALL; managerA/B hold HOTEL_UPDATE_OWN + HOTEL_DELETE_OWN.
// Elasticsearch (HotelSearchRepository) is mocked; the sync listener runs @Async after commit.
@Tag("mysql")
class HotelCrudTest extends CrudFixture {
    private static final String URL = "/api/v1/hotels";
    private static final String WARD = "00004";
    private static final long ES_TIMEOUT_MS = 5000;

    @Autowired private HotelCrud hotelService;

    private String wardName() {
        return jdbc.queryForObject("SELECT name FROM wards WHERE id = ?", String.class, WARD);
    }

    private String provinceName() {
        return jdbc.queryForObject("SELECT p.name FROM wards w JOIN provinces p ON p.id = w.province_id WHERE w.id = ?",
                String.class, WARD);
    }

    private Map<String, Object> createBody(String label, String wardId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", uname(label));
        m.put("address", "12 Test Street");
        m.put("image", "https://example.com/" + label + ".jpg");
        m.put("latitude", "21.03");
        m.put("longitude", "105.85");
        m.put("wardId", wardId);
        return m;
    }

    private Map<String, Object> updateBody(Long id, String label, String image, String wardId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("name", uname(label));
        m.put("address", "99 Updated Street");
        m.put("latitude", "10.77");
        m.put("longitude", "106.70");
        m.put("image", image);
        m.put("wardId", wardId);
        return m;
    }

    private long hotelsNamed(String name) {
        return count("SELECT COUNT(*) FROM hotels WHERE name = ?", name);
    }

    // ------------------------------------------------------------------ create

    @Test
    void HT_01_adminCreates_addressJoinsWardAndProvince() throws Exception {
        Resp r = post(URL, admin, createBody("New", WARD));
        assertStatus(201, r);
        String expected = "12 Test Street, " + wardName() + ", " + provinceName();
        assertEquals(expected, r.data().get("address").asText());
        assertEquals(expected, jdbc.queryForObject("SELECT address FROM hotels WHERE id = ?", String.class, r.data().get("id").asLong()));
    }

    @Test
    void HT_02_createWithoutHotelCreate_returns403() throws Exception {
        assertStatus(403, post(URL, managerA, createBody("Denied", WARD)));
        assertEquals(0, hotelsNamed(uname("Denied")));
    }

    @Test
    void HT_03_createUnknownWard_returns400() throws Exception {
        assertError(400, "Ward not found", post(URL, admin, createBody("NoWard", "ZZZZZ-NOPE")));
        assertEquals(0, hotelsNamed(uname("NoWard")));
    }

    @Test
    void HT_04_create_noUserAssignedToHotel() throws Exception {
        Resp r = post(URL, admin, createBody("Lonely", WARD));
        assertStatus(201, r);
        assertEquals(0, count("SELECT COUNT(*) FROM users WHERE hotel_id = ?", r.data().get("id").asLong()));
        assertEquals(system.getId(), count("SELECT hotel_id FROM users WHERE id = ?", admin.getId()));
    }

    @Test
    void HT_05_createAndUpdate_indexedInElasticsearchAfterCommit() throws Exception {
        Resp r = post(URL, admin, createBody("Indexed", WARD));
        assertStatus(201, r);
        long id = r.data().get("id").asLong();
        verify(hotelSearchRepository, timeout(ES_TIMEOUT_MS)).save(argThat(
                (HotelsDocuments d) -> d != null && String.valueOf(id).equals(String.valueOf(d.getId()))));

        clearInvocations(hotelSearchRepository);
        assertStatus(200, put(URL, admin, updateBody(id, "Indexed2", "https://example.com/x.jpg", WARD)));
        verify(hotelSearchRepository, timeout(ES_TIMEOUT_MS)).save(argThat(
                (HotelsDocuments d) -> d != null && String.valueOf(id).equals(String.valueOf(d.getId()))));
    }

    @Test
    void HT_06_rollback_elasticsearchNotCalled() throws Exception {
        ReqCreateHotelDTO req = new ReqCreateHotelDTO();
        req.setName(uname("RolledBack"));
        req.setAddress("1 Rollback");
        req.setImage("https://example.com/rb.jpg");
        req.setLatitude("1");
        req.setLongitude("2");
        req.setWardId(WARD);
        tx().executeWithoutResult(status -> {
            hotelService.create(req);
            status.setRollbackOnly();
        });
        Thread.sleep(1000); // the listener is @Async: give it the chance to (wrongly) run
        verify(hotelSearchRepository, never()).save(any());
        assertEquals(0, hotelsNamed(uname("RolledBack")));
    }

    // ------------------------------------------------------------------ update

    @Test
    void HT_07_memberOfHotelUpdates_succeeds() throws Exception {
        Resp r = put(URL, managerA, updateBody(hotelA.getId(), "A2", "https://example.com/a2.jpg", WARD));
        assertStatus(200, r);
        assertEquals(uname("A2"), jdbc.queryForObject("SELECT name FROM hotels WHERE id = ?", String.class, hotelA.getId()));
    }

    @Test
    void HT_08_outsiderWithoutUpdateAll_returns403() throws Exception {
        assertStatus(403, put(URL, managerB, updateBody(hotelA.getId(), "Hack", "https://example.com/h.jpg", WARD)));
        assertEquals(hotelA.getName(), jdbc.queryForObject("SELECT name FROM hotels WHERE id = ?", String.class, hotelA.getId()));
    }

    @Test
    void HT_09_updateAll_anyHotel_succeeds() throws Exception {
        assertStatus(200, put(URL, admin, updateBody(hotelB.getId(), "B2", "https://example.com/b2.jpg", WARD)));
        assertEquals(uname("B2"), jdbc.queryForObject("SELECT name FROM hotels WHERE id = ?", String.class, hotelB.getId()));
    }

    @Test
    void HT_10a_update_imageNull_keepsOldImage() throws Exception {
        Resp r = put(URL, managerA, updateBody(hotelA.getId(), "KeepImg", null, WARD));
        assertStatus(200, r);
        assertEquals(hotelA.getImage(), jdbc.queryForObject("SELECT image FROM hotels WHERE id = ?", String.class, hotelA.getId()));
    }

    @Test
    void HT_10b_update_imageGiven_replacesImage() throws Exception {
        Resp r = put(URL, managerA, updateBody(hotelA.getId(), "NewImg", "https://example.com/new.jpg", WARD));
        assertStatus(200, r);
        assertEquals("https://example.com/new.jpg", jdbc.queryForObject("SELECT image FROM hotels WHERE id = ?", String.class, hotelA.getId()));
    }

    @Test
    void HT_11_updateUnknownHotel_returns404() throws Exception {
        assertError(404, "Hotel not exist", put(URL, admin, updateBody(987_654_321L, "Ghost", "https://example.com/g.jpg", WARD)));
    }

    @Test
    void HT_12_updateUnknownWard_returns404() throws Exception {
        assertError(404, "Ward not exist", put(URL, admin, updateBody(hotelA.getId(), "NoWard", "https://example.com/g.jpg", "ZZZZZ-NOPE")));
        assertEquals(hotelA.getName(), jdbc.queryForObject("SELECT name FROM hotels WHERE id = ?", String.class, hotelA.getId()));
    }

    @Test
    void HT_13_updateUnknownHotelAndWard_returns404WithBothErrors() throws Exception {
        Resp r = put(URL, admin, updateBody(987_654_321L, "Both", "https://example.com/g.jpg", "ZZZZZ-NOPE"));
        assertStatus(404, r);
        List<String> errs = errors(r);
        assertEquals(2, errs.size(), errs.toString());
        assertTrue(errs.contains("Hotel not exist"), errs.toString());
        assertTrue(errs.contains("Ward not exist"), errs.toString());
    }

    // ------------------------------------------------------------------ delete

    @Test
    void HT_14_deleteWithoutPermission_returns403() throws Exception {
        assertStatus(403, delete(URL + "/" + hotelA.getId(), customer));   // no HOTEL_DELETE_*
        assertStatus(403, delete(URL + "/" + hotelA.getId(), managerB));   // HOTEL_DELETE_OWN, other hotel
        assertEquals(1, count("SELECT COUNT(*) FROM hotels WHERE id = ?", hotelA.getId()));
    }

    @Test
    void HT_15_deleteWithBookings_returns409_nothingDeleted() throws Exception {
        RoomType type = newType(hotelA, "T");
        Room room = newRoom(type, "101");
        newBooking(room, today().minusDays(10), today().minusDays(8), PaymentStatus.Completed, false);
        assertError(409, "Hotel has bookings", delete(URL + "/" + hotelA.getId(), admin));
        assertEquals(1, count("SELECT COUNT(*) FROM hotels WHERE id = ?", hotelA.getId()));
        assertEquals(1, count("SELECT COUNT(*) FROM rooms WHERE id = ?", room.getId()));
        assertEquals(1, count("SELECT COUNT(*) FROM room_types WHERE id = ?", type.getId()));
        verify(mediaService, never()).deleteAllOfOwner(any(), any());
    }

    @Test
    void HT_16_deleteUnknownId_returns404() throws Exception {
        assertError(404, "Hotel not exist", delete(URL + "/987654321", admin));
    }

    @Test
    void HT_17_deleteValid_mediaCleaned_roomsBeforeTypes_noFkError() throws Exception {
        Hotel h = newHotel("Doomed");
        RoomType t1 = newType(h, "T1");
        RoomType t2 = newType(h, "T2");
        Room r1 = newRoom(t1, "1");
        Room r2 = newRoom(t2, "2");
        Amenities pool = newAmenity("Pool", AmenityScope.HOTEL);
        jdbc.update("INSERT INTO hotel_amenities (hotel_id, amenity_id) VALUES (?, ?)", h.getId(), pool.getId());

        Resp resp = delete(URL + "/" + h.getId(), admin);
        assertStatus(200, resp);

        assertEquals(0, count("SELECT COUNT(*) FROM hotels WHERE id = ?", h.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM rooms WHERE hotel_id = ?", h.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM room_types WHERE hotel_id = ?", h.getId()));
        verify(mediaService).deleteAllOfOwner(MediaOwnerType.ROOM, r1.getId());
        verify(mediaService).deleteAllOfOwner(MediaOwnerType.ROOM, r2.getId());
        verify(mediaService).deleteAllOfOwner(MediaOwnerType.ROOM_TYPE, t1.getId());
        verify(mediaService).deleteAllOfOwner(MediaOwnerType.ROOM_TYPE, t2.getId());
        verify(mediaService).deleteAllOfOwner(MediaOwnerType.HOTEL, h.getId());
        assertEquals(1, count("SELECT COUNT(*) FROM amenities WHERE id = ?", pool.getId()), "amenity itself kept");
    }

    @Test
    void HT_18_deleteValid_publishesHotelDeletedEvent() throws Exception {
        Hotel h = newHotel("Evented");
        assertStatus(200, delete(URL + "/" + h.getId(), admin));
        verify(hotelSearchRepository, timeout(ES_TIMEOUT_MS)).deleteById(eq(String.valueOf(h.getId())));
    }

    // ------------------------------------------------------------------ read / list

    @Test
    void HT_19_read_roomsSortedAmenitiesAveragePrice() throws Exception {
        RoomType type = newType(hotelA, "T", "1000000");
        newRoom(type, "101");
        newRoom(type, "102");
        Amenities a1 = newAmenity("Zeta", AmenityScope.HOTEL);
        Amenities a2 = newAmenity("Alpha", AmenityScope.HOTEL);
        jdbc.update("INSERT INTO hotel_amenities (hotel_id, amenity_id) VALUES (?, ?)", hotelA.getId(), a2.getId());
        jdbc.update("INSERT INTO hotel_amenities (hotel_id, amenity_id) VALUES (?, ?)", hotelA.getId(), a1.getId());
        jdbc.update("UPDATE hotels SET average_price = ? WHERE id = ?", new BigDecimal("1000000"), hotelA.getId());

        Resp r = get(URL + "/" + hotelA.getId(), null);
        assertStatus(200, r);
        assertEquals(2, r.data().get("rooms").size());
        List<Long> amenityIds = ids(r.data().get("amenities"));
        List<Long> sorted = new ArrayList<>(amenityIds);
        Collections.sort(sorted);
        assertEquals(sorted, amenityIds, "amenities sorted by id");
        assertEquals(Set.of(a1.getId(), a2.getId()), new HashSet<>(amenityIds));
        assertMoney("1000000", r.data().get("averagePrice"), "averagePrice");
    }

    @Test
    void HT_20_readUnknownId_returns400_not404() throws Exception {
        assertError(400, "Hotel not found", get(URL + "/987654321", null));
    }

    @Test
    void HT_21_list_neverContainsSystemHotel() throws Exception {
        for (User caller : Arrays.asList(null, admin, customer)) {
            Resp r = get(URL, caller, Map.of("page", "1", "size", "5", "sort", "id,asc"));
            assertStatus(200, r);
            ids(r.data().get("result")).forEach(id -> assertNotEquals(0L, id, "hotel 0 listed for " + caller));
        }
        Resp filtered = get(URL, admin, Map.of("filter", "id:0"));
        assertStatus(200, filtered);
        assertEquals(0, filtered.data().get("result").size(), filtered.toString());
    }

    @Test
    void HT_22_ownerOrStaffList_onlyOwnHotel() throws Exception {
        Resp r = get(URL, managerA, Map.of("page", "1", "size", "100"));
        assertStatus(200, r);
        assertEquals(List.of(hotelA.getId()), ids(r.data().get("result")));
    }
}
