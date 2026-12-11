package com.Mini_OTA.rebuild.services.Room;

import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

// RemakeRelationshipApi.md mục 2 (Room) + RemakeRelationShipTest.md mục 4, 6:
// mọi quy tắc trong bảng field, 409 trùng số phòng, 404 khác hotel, hotelId
// trong body bị bỏ qua, bulk all-or-nothing, PUT/PATCH/DELETE.
@Tag("mysql")
class RoomApiIntegrationTest extends RoomFixture {

    private static final String URL = "/api/manager/rooms";

    private RoomType deluxeA, suiteA, deluxeB;

    @BeforeEach
    void types() {
        deluxeA = newType(hotelA, "Deluxe", "1000000");
        suiteA = newType(hotelA, "Suite", "2000000");
        deluxeB = newType(hotelB, "Deluxe", "1000000");
    }

    private long roomsInHotel(long hotelId) {
        return count("SELECT COUNT(*) FROM rooms WHERE hotel_id = ?", hotelId);
    }

    // ------------------------------------------------------------------ create

    @Test
    void create_shouldReturn201_withDtoShape_andHotelFromRoomType() throws Exception {
        Map<String, Object> body = roomBody("101", deluxeA.getId());
        body.put("floor", 1);
        body.put("viewIds", List.of(seaView.getId(), cityView.getId()));
        JsonNode d = createRoom(managerA, body);

        assertEquals("101", d.get("roomNumber").asText());
        assertEquals(1, d.get("floor").asInt());
        assertEquals("AVAILABLE", d.get("status").asText(), "status defaults to AVAILABLE");
        assertEquals(deluxeA.getId(), d.get("roomType").get("id").asLong());
        assertEquals(uname("Deluxe"), d.get("roomType").get("name").asText());
        assertEquals(List.of(seaView.getId(), cityView.getId()), ids(d.get("views")));
        assertNull(d.get("hotel"));
        assertMoney("1000000", d.get("price"), "price");
        assertEquals(List.of(), JSON.convertValue(d.get("images"), List.class));
        assertNull(d.get("amenities"));
        assertNull(d.get("discounts"), "manager DTO has no discounts field");

        long id = d.get("id").asLong();
        assertEquals(hotelA.getId(), count("SELECT hotel_id FROM rooms WHERE id = ?", id));
        assertEquals(deluxeA.getId(), count("SELECT room_type_id FROM rooms WHERE id = ?", id));
    }

    @Test
    void create_shouldIgnoreHotelIdInBody() throws Exception {
        Map<String, Object> body = roomBody("101", deluxeA.getId());
        body.put("hotelId", hotelB.getId());
        long id = createRoom(managerA, body).get("id").asLong();
        assertEquals(hotelA.getId(), count("SELECT hotel_id FROM rooms WHERE id = ?", id));
        assertEquals(0, roomsInHotel(hotelB.getId()));
    }

    // averagePrice = AVG(Room.price) của hotel, tính lại mỗi lần tạo phòng.
    @Test
    void create_shouldRecalculateAveragePrice_fromRoomPrices() throws Exception {
        assertNull(averagePrice(hotelA));
        createRoom(managerA, roomBody("101", deluxeA.getId(), 1000000));
        assertEquals(0, new BigDecimal("1000000").compareTo(averagePrice(hotelA)));
        createRoom(managerA, roomBody("102", deluxeA.getId(), 2000000));
        assertEquals(0, new BigDecimal("1500000").compareTo(averagePrice(hotelA)));
        assertNull(averagePrice(hotelB), "other hotel untouched");
    }

    @Test
    void create_shouldStoreImages_trimmedAndDeduplicated() throws Exception {
        Map<String, Object> body = roomBody("101", deluxeA.getId(), 40000);
        body.put("images", List.of(" https://example.com/1.jpg ", "https://example.com/2.jpg", "https://example.com/1.jpg", "  "));
        JsonNode d = createRoom(managerA, body);
        assertMoney("40000", d.get("price"), "price");
        assertEquals(List.of("https://example.com/1.jpg", "https://example.com/2.jpg"),
                JSON.convertValue(d.get("images"), List.class));
        assertEquals(2, count("SELECT COUNT(*) FROM room_images WHERE room_id = ?", d.get("id").asLong()));
    }

    @Test
    void create_shouldReturn400_whenPriceMissingZeroNegativeOrTooManyDecimals() throws Exception {
        Map<String, Object> body = roomBody("101", deluxeA.getId());
        body.remove("price");
        assertBadRequest(post(URL, managerA, body), "price is required");
        assertBadRequest(post(URL, managerA, roomBody("101", deluxeA.getId(), 0)), "price must be greater than 0");
        assertBadRequest(post(URL, managerA, roomBody("101", deluxeA.getId(), -1)), "price must be greater than 0");
        assertBadRequest(post(URL, managerA, roomBody("101", deluxeA.getId(), new BigDecimal("100.123"))),
                "price must have at most 2 decimal places");
        JsonNode ok = createRoom(managerA, roomBody("101", deluxeA.getId(), new BigDecimal("100.12")));
        assertMoney("100.12", ok.get("price"), "price");
    }

    @Test
    void create_shouldReturn400_whenImagesTooManyOrTooLong() throws Exception {
        Map<String, Object> body = roomBody("101", deluxeA.getId());
        List<String> many = new java.util.ArrayList<>();
        for (int i = 0; i < 21; i++) many.add("https://example.com/" + i + ".jpg");
        body.put("images", many);
        assertBadRequest(post(URL, managerA, body), "images must have at most 20 items");

        body.put("images", List.of("i".repeat(501)));
        assertBadRequest(post(URL, managerA, body), "each image must be at most 500 characters");

        body.put("images", many.subList(0, 20));
        assertEquals(20, createRoom(managerA, body).get("images").size());
    }

    @Test
    void create_withStatusMaintenance_andDuplicateViewIds() throws Exception {
        Map<String, Object> body = roomBody("B1", deluxeA.getId());
        body.put("status", "MAINTENANCE");
        body.put("viewIds", List.of(seaView.getId(), seaView.getId()));
        JsonNode d = createRoom(managerA, body);
        assertEquals("MAINTENANCE", d.get("status").asText());
        assertEquals(List.of(seaView.getId()), ids(d.get("views")));
        assertEquals(1, count("SELECT COUNT(*) FROM room_views WHERE room_id = ?", d.get("id").asLong()));
    }

    @Test
    void create_shouldReturn400_whenRequiredFieldsMissing() throws Exception {
        Resp r = post(URL, managerA, new LinkedHashMap<>());
        assertBadRequest(r, "roomNumber is required");
        assertBadRequest(r, "roomTypeId is required");

        Map<String, Object> blank = roomBody("   ", deluxeA.getId());
        assertBadRequest(post(URL, managerA, blank), "roomNumber is required");
    }

    @Test
    void create_shouldReturn400_whenRoomNumberInvalid() throws Exception {
        for (String bad : List.of("10 1", "A_1", "1/2", "Phòng1")) {
            assertBadRequest(post(URL, managerA, roomBody(bad, deluxeA.getId())),
                    "roomNumber may only contain letters, digits and '-'");
        }
        assertBadRequest(post(URL, managerA, roomBody("1".repeat(21), deluxeA.getId())),
                "roomNumber must be at most 20 characters");
        createRoom(managerA, roomBody("A-" + "1".repeat(18), deluxeA.getId()));
        createRoom(managerA, roomBody("  B-2  ", deluxeA.getId())); // trimmed
        assertEquals(1, count("SELECT COUNT(*) FROM rooms WHERE hotel_id = ? AND room_number = 'B-2'", hotelA.getId()));
    }

    @Test
    void create_shouldReturn400_whenFloorOutOfRange() throws Exception {
        Map<String, Object> body = roomBody("101", deluxeA.getId());
        body.put("floor", -6);
        assertBadRequest(post(URL, managerA, body), "floor must be between -5 and 200");
        body.put("floor", 201);
        assertBadRequest(post(URL, managerA, body), "floor must be between -5 and 200");
        body.put("floor", -5);
        assertStatus(201, post(URL, managerA, body));
        Map<String, Object> top = roomBody("102", deluxeA.getId());
        top.put("floor", 200);
        assertStatus(201, post(URL, managerA, top));
    }

    @Test
    void create_shouldReturn404_whenRoomTypeBelongsToAnotherHotel_andSaveNothing() throws Exception {
        assertStatus(404, post(URL, managerA, roomBody("101", deluxeB.getId())));
        assertEquals(0, roomsInHotel(hotelA.getId()));
        assertEquals(0, roomsInHotel(hotelB.getId()));
    }

    @Test
    void create_shouldReturn404_whenRoomTypeDoesNotExist() throws Exception {
        assertStatus(404, post(URL, managerA, roomBody("101", 987654321L)));
    }

    @Test
    void create_shouldReturn400_whenViewIdUnknown() throws Exception {
        Map<String, Object> body = roomBody("101", deluxeA.getId());
        body.put("viewIds", List.of(seaView.getId(), 987654321L));
        assertBadRequest(post(URL, managerA, body), "987654321");
        assertEquals(0, roomsInHotel(hotelA.getId()));
    }

    @Test
    void create_shouldReturn400_whenStatusUnknown() throws Exception {
        Map<String, Object> body = roomBody("101", deluxeA.getId());
        body.put("status", "BROKEN");
        assertStatus(400, post(URL, managerA, body));
    }

    @Test
    void create_shouldReturn409_whenRoomNumberDuplicateInSameHotel() throws Exception {
        createRoom(managerA, roomBody("101", deluxeA.getId()));
        assertStatus(409, post(URL, managerA, roomBody("101", suiteA.getId())));
        // MySQL so sánh không phân biệt hoa thường -> "a1" trùng "A1": 409, không 500.
        createRoom(managerA, roomBody("A1", deluxeA.getId()));
        assertStatus(409, post(URL, managerA, roomBody("a1", deluxeA.getId())));
        assertEquals(2, roomsInHotel(hotelA.getId()));
    }

    @Test
    void create_shouldAllowSameRoomNumberInAnotherHotel() throws Exception {
        createRoom(managerA, roomBody("101", deluxeA.getId()));
        createRoom(managerB, roomBody("101", deluxeB.getId()));
    }

    @Test
    void create_shouldReturn401_whenAnonymous_and403_withoutPermission() throws Exception {
        assertStatus(401, post(URL, null, roomBody("101", deluxeA.getId())));
        assertStatus(401, get(URL, null));
        assertStatus(403, post(URL, readOnlyA, roomBody("101", deluxeA.getId())));
        assertStatus(403, post(URL, noHotel, roomBody("101", deluxeA.getId())));
    }

    // ------------------------------------------------------------------ bulk

    private Map<String, Object> bulkBody(Long typeId, Object numbers) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("roomTypeId", typeId);
        m.put("floor", 2);
        m.put("price", 1000000);
        m.put("roomNumbers", numbers);
        m.put("viewIds", List.of(cityView.getId()));
        return m;
    }

    @Test
    void bulk_shouldCreateAllRooms() throws Exception {
        Resp r = post(URL + "/bulk", managerA, bulkBody(deluxeA.getId(), List.of("201", "202", "203")));
        assertStatus(201, r);
        assertEquals(3, r.data().size());
        for (JsonNode room : r.data()) {
            assertEquals(2, room.get("floor").asInt());
            assertEquals(deluxeA.getId(), room.get("roomType").get("id").asLong());
            assertEquals(List.of(cityView.getId()), ids(room.get("views")));
            assertEquals("AVAILABLE", room.get("status").asText());
            assertMoney("1000000", room.get("price"), "price");
        }
        assertEquals(3, roomsInHotel(hotelA.getId()));
        assertEquals(0, new BigDecimal("1000000").compareTo(averagePrice(hotelA)), "bulk recalculates averagePrice");
    }

    @Test
    void bulk_shouldReturn409_listingConflicts_andSaveNothing() throws Exception {
        createRoom(managerA, roomBody("202", deluxeA.getId()));
        createRoom(managerA, roomBody("204", deluxeA.getId()));
        Resp r = post(URL + "/bulk", managerA, bulkBody(deluxeA.getId(), List.of("201", "202", "203", "204")));
        assertStatus(409, r);
        List<String> errs = errors(r);
        assertTrue(errs.stream().anyMatch(e -> e.contains("202")), errs.toString());
        assertTrue(errs.stream().anyMatch(e -> e.contains("204")), errs.toString());
        assertFalse(errs.stream().anyMatch(e -> e.contains("201")), errs.toString());
        assertEquals(2, roomsInHotel(hotelA.getId()), "all-or-nothing: nothing saved");
    }

    @Test
    void bulk_shouldReturn400_whenDuplicatesInList() throws Exception {
        assertBadRequest(post(URL + "/bulk", managerA, bulkBody(deluxeA.getId(), List.of("201", "202", "201"))), "201");
        assertEquals(0, roomsInHotel(hotelA.getId()));
    }

    @Test
    void bulk_shouldReturn400_whenListEmptyMissingOrTooLong() throws Exception {
        assertBadRequest(post(URL + "/bulk", managerA, bulkBody(deluxeA.getId(), List.of())), "roomNumbers is required");
        assertBadRequest(post(URL + "/bulk", managerA, bulkBody(deluxeA.getId(), null)), "roomNumbers is required");
        List<String> many = new ArrayList<>();
        for (int i = 0; i < 101; i++) many.add("R" + i);
        assertBadRequest(post(URL + "/bulk", managerA, bulkBody(deluxeA.getId(), many)), "roomNumbers must have at most 100 items");
        assertStatus(201, post(URL + "/bulk", managerA, bulkBody(deluxeA.getId(), many.subList(0, 100))));
        assertEquals(100, roomsInHotel(hotelA.getId()));
    }

    @Test
    void bulk_shouldReturn400_whenAnyNumberInvalid_andSaveNothing() throws Exception {
        assertBadRequest(post(URL + "/bulk", managerA, bulkBody(deluxeA.getId(), List.of("201", "2 02"))),
                "roomNumber may only contain letters, digits and '-'");
        assertBadRequest(post(URL + "/bulk", managerA, bulkBody(deluxeA.getId(), Arrays.asList("201", " "))),
                "roomNumber is required");
        assertEquals(0, roomsInHotel(hotelA.getId()));
    }

    @Test
    void bulk_shouldReturn404_forAnotherHotelsRoomType_and400_forMissingTypeOrUnknownView() throws Exception {
        assertStatus(404, post(URL + "/bulk", managerA, bulkBody(deluxeB.getId(), List.of("201"))));
        assertBadRequest(post(URL + "/bulk", managerA, bulkBody(null, List.of("201"))), "roomTypeId is required");
        Map<String, Object> body = bulkBody(deluxeA.getId(), List.of("201"));
        body.put("viewIds", List.of(987654321L));
        assertBadRequest(post(URL + "/bulk", managerA, body), "987654321");
        Map<String, Object> floor = bulkBody(deluxeA.getId(), List.of("201"));
        floor.put("floor", 500);
        assertBadRequest(post(URL + "/bulk", managerA, floor), "floor must be between -5 and 200");
        assertEquals(0, roomsInHotel(hotelA.getId()));
    }

    // ------------------------------------------------------------------ update

    @Test
    void update_priceChange_shouldRecalculateAveragePrice_andReplaceImages() throws Exception {
        Map<String, Object> body = roomBody("101", deluxeA.getId(), 1000000);
        body.put("images", List.of("https://example.com/old.jpg"));
        long id = createRoom(managerA, body).get("id").asLong();
        createRoom(managerA, roomBody("102", deluxeA.getId(), 1000000));

        Map<String, Object> change = roomBody("101", deluxeA.getId(), 3000000);
        change.put("images", List.of("https://example.com/new.jpg"));
        Resp r = put(URL + "/" + id, managerA, change);
        assertStatus(200, r);
        assertMoney("3000000", r.data().get("price"), "price");
        assertEquals(List.of("https://example.com/new.jpg"), JSON.convertValue(r.data().get("images"), List.class));
        assertEquals(1, count("SELECT COUNT(*) FROM room_images WHERE room_id = ?", id));
        assertEquals(0, new BigDecimal("2000000").compareTo(averagePrice(hotelA)));
    }

    @Test
    void update_shouldReplaceFields_andAllowChangingToSameHotelType() throws Exception {
        Room room = newRoom(deluxeA, "101", seaView, cityView);
        Map<String, Object> body = roomBody("101A", suiteA.getId());
        body.put("floor", 3);
        body.put("viewIds", List.of(gardenView.getId()));
        body.put("status", "MAINTENANCE");
        Resp r = put(URL + "/" + room.getId(), managerA, body);
        assertStatus(200, r);
        JsonNode d = r.data();
        assertEquals("101A", d.get("roomNumber").asText());
        assertEquals(3, d.get("floor").asInt());
        assertEquals("MAINTENANCE", d.get("status").asText());
        assertEquals(suiteA.getId(), d.get("roomType").get("id").asLong());
        assertEquals(List.of(gardenView.getId()), ids(d.get("views")), "viewIds replaces the set");
        assertEquals(hotelA.getId(), count("SELECT hotel_id FROM rooms WHERE id = ?", room.getId()));
    }

    @Test
    void update_withoutViewIds_clearsViews() throws Exception {
        Room room = newRoom(deluxeA, "101", seaView);
        assertStatus(200, put(URL + "/" + room.getId(), managerA, roomBody("101", deluxeA.getId())));
        assertEquals(0, count("SELECT COUNT(*) FROM room_views WHERE room_id = ?", room.getId()));
    }

    @Test
    void update_shouldReturn404_whenNewRoomTypeBelongsToAnotherHotel() throws Exception {
        Room room = newRoom(deluxeA, "101");
        assertStatus(404, put(URL + "/" + room.getId(), managerA, roomBody("101", deluxeB.getId())));
        assertEquals(deluxeA.getId(), count("SELECT room_type_id FROM rooms WHERE id = ?", room.getId()));
        assertEquals(hotelA.getId(), count("SELECT hotel_id FROM rooms WHERE id = ?", room.getId()));
    }

    @Test
    void update_shouldReturn404_whenRoomBelongsToAnotherHotel() throws Exception {
        Room room = newRoom(deluxeA, "101");
        assertStatus(404, put(URL + "/" + room.getId(), managerB, roomBody("999", deluxeB.getId())));
        assertStatus(404, get(URL + "/" + room.getId(), managerB));
        assertStatus(404, patch(URL + "/" + room.getId() + "/status", managerB, Map.of("status", "MAINTENANCE")));
        assertStatus(404, delete(URL + "/" + room.getId(), managerB));
        assertEquals(1, count("SELECT COUNT(*) FROM rooms WHERE id = ? AND room_number = '101' AND status = 'AVAILABLE'", room.getId()));
    }

    @Test
    void update_shouldRecheckUniqueness_excludingItself() throws Exception {
        Room r101 = newRoom(deluxeA, "101");
        newRoom(deluxeA, "102");
        assertStatus(200, put(URL + "/" + r101.getId(), managerA, roomBody("101", deluxeA.getId())));
        assertStatus(409, put(URL + "/" + r101.getId(), managerA, roomBody("102", deluxeA.getId())));
        assertEquals("101", jdbc.queryForObject("SELECT room_number FROM rooms WHERE id = ?", String.class, r101.getId()));
    }

    @Test
    void update_shouldIgnoreHotelIdInBody_andValidate() throws Exception {
        Room room = newRoom(deluxeA, "101");
        Map<String, Object> body = roomBody("101", deluxeA.getId());
        body.put("hotelId", hotelB.getId());
        assertStatus(200, put(URL + "/" + room.getId(), managerA, body));
        assertEquals(hotelA.getId(), count("SELECT hotel_id FROM rooms WHERE id = ?", room.getId()));

        Map<String, Object> bad = roomBody("1 01", deluxeA.getId());
        bad.put("floor", 999);
        Resp r = put(URL + "/" + room.getId(), managerA, bad);
        assertBadRequest(r, "roomNumber may only contain letters, digits and '-'");
        assertBadRequest(r, "floor must be between -5 and 200");
    }

    // ------------------------------------------------------------------ status

    @Test
    void patchStatus_shouldChangeOnlyStatus() throws Exception {
        Room room = newRoom(deluxeA, "101", seaView);
        Resp r = patch(URL + "/" + room.getId() + "/status", managerA, Map.of("status", "MAINTENANCE"));
        assertStatus(200, r);
        assertEquals("MAINTENANCE", r.data().get("status").asText());
        assertEquals("101", r.data().get("roomNumber").asText());
        assertEquals(List.of(seaView.getId()), ids(r.data().get("views")));

        assertBadRequest(patch(URL + "/" + room.getId() + "/status", managerA, new LinkedHashMap<>()), "status is required");
        assertStatus(400, patch(URL + "/" + room.getId() + "/status", managerA, Map.of("status", "NOPE")));
    }

    // ------------------------------------------------------------------ delete

    @Test
    void delete_shouldDeleteRoomWithoutBookings_andRecalculateAveragePrice() throws Exception {
        Room room = newRoom(deluxeA, "101", seaView);   // 1,000,000
        newRoom(suiteA, "102");                          // 2,000,000
        assertStatus(200, delete(URL + "/" + room.getId(), managerA));
        assertEquals(0, count("SELECT COUNT(*) FROM rooms WHERE id = ?", room.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM room_views WHERE room_id = ?", room.getId()));
        assertEquals(1, count("SELECT COUNT(*) FROM room_types WHERE id = ?", deluxeA.getId()));
        assertEquals(0, new BigDecimal("2000000").compareTo(averagePrice(hotelA)), "only room 102 left");
    }

    @Test
    void delete_shouldReturn409_whenRoomHasUpcomingBooking() throws Exception {
        Room room = newRoom(deluxeA, "101");
        newBooking(room, LocalDate.now().plusDays(5), LocalDate.now().plusDays(7), PaymentStatus.Completed);
        Resp r = delete(URL + "/" + room.getId(), managerA);
        assertStatus(409, r);
        assertTrue(errors(r).stream().anyMatch(e -> e.contains("upcoming")), r.toString());
        assertEquals(1, count("SELECT COUNT(*) FROM rooms WHERE id = ?", room.getId()));
    }

    @Test
    void delete_shouldReturn409_whenStayInProgress_checkOutToday() throws Exception {
        Room room = newRoom(deluxeA, "101");
        newBooking(room, LocalDate.now().minusDays(2), LocalDate.now(), PaymentStatus.Completed);
        Resp r = delete(URL + "/" + room.getId(), managerA);
        assertStatus(409, r);
        assertTrue(errors(r).stream().anyMatch(e -> e.contains("upcoming")), r.toString());
    }

    // Quyết định của Agent 1 (chặt hơn spec): booking_rooms.room_id là khoá
    // ngoại NOT NULL và không còn cascade xoá lịch sử -> mọi booking (kể cả đã
    // qua / đã huỷ) đều chặn 409, gợi ý chuyển MAINTENANCE. Không bao giờ 500.
    @Test
    void delete_shouldReturn409_notServerError_whenRoomOnlyHasPastOrCancelledBookings() throws Exception {
        Room past = newRoom(deluxeA, "101");
        newBooking(past, LocalDate.now().minusDays(10), LocalDate.now().minusDays(8), PaymentStatus.Completed);
        Resp r = delete(URL + "/" + past.getId(), managerA);
        assertStatus(409, r);
        assertTrue(errors(r).stream().anyMatch(e -> e.contains("MAINTENANCE")), r.toString());

        Room cancelled = newRoom(deluxeA, "102");
        newBooking(cancelled, LocalDate.now().plusDays(5), LocalDate.now().plusDays(6), PaymentStatus.Cancelled);
        Resp c = delete(URL + "/" + cancelled.getId(), managerA);
        assertStatus(409, c);
        assertFalse(errors(c).stream().anyMatch(e -> e.contains("upcoming")), "cancelled booking is not upcoming: " + c);
        assertEquals(2, roomsInHotel(hotelA.getId()));
    }

    @Test
    void delete_shouldReturn403_withoutPermission() throws Exception {
        Room room = newRoom(deluxeA, "101");
        assertStatus(403, delete(URL + "/" + room.getId(), readOnlyA));
    }

    // ------------------------------------------------------------------ reads

    @Test
    void managerList_returnsOnlyOwnHotelRooms_andFiltersByRoomType() throws Exception {
        Room a1 = newRoom(deluxeA, "101");
        Room a2 = newRoom(suiteA, "201");
        newRoom(deluxeB, "101");

        Resp all = get(URL, managerA);
        assertStatus(200, all);
        assertEquals(Set.of(a1.getId(), a2.getId()), new HashSet<>(ids(all.data())));

        Resp filtered = get(URL, managerA, Map.of("roomTypeId", String.valueOf(suiteA.getId())));
        assertEquals(List.of(a2.getId()), ids(filtered.data()));

        assertStatus(404, get(URL, managerA, Map.of("roomTypeId", String.valueOf(deluxeB.getId()))));
        assertStatus(200, get(URL + "/" + a1.getId(), managerA));
    }

    @Test
    void roomsMe_returnsRoomDtos() throws Exception {
        Room a1 = newRoom(deluxeA, "101", seaView);
        Resp r = get("/api/v1/rooms/me", managerA);
        assertStatus(200, r);
        assertEquals(List.of(a1.getId()), ids(r.data()));
        assertEquals(uname("Deluxe"), r.data().get(0).get("roomType").get("name").asText());
        assertStatus(403, get("/api/v1/rooms/me", noHotel));
    }

    @Test
    void publicRoomDetail_and_hotelRoomPage_exposeRoomPrice_andRoomTypeMinPrice() throws Exception {
        Room a1 = newRoom(deluxeA, "101", seaView);
        Resp detail = get("/api/v1/rooms/" + a1.getId(), null);
        assertStatus(200, detail);
        JsonNode d = detail.data();
        assertEquals("101", d.get("roomNumber").asText());
        assertMoney("1000000", d.get("price"), "room price");
        assertMoney("1000000", d.get("roomType").get("minPrice"), "roomType.minPrice");
        assertNull(d.get("roomType").get("price"));
        assertTrue(d.get("discounts").isArray());
        assertFalse(d.get("wishlisted").asBoolean());
        assertNotNull(d.get("minDate"));
        assertNull(d.get("roomType").get("hotel"));
        assertEquals(List.of(seaView.getId()), ids(d.get("views")));

        Resp page = get("/api/v1/hotel/" + hotelA.getId() + "/rooms", null, Map.of("page", "1", "size", "10"));
        assertStatus(200, page);
        assertEquals(1, page.data().get("result").size());
        assertMoney("1000000", page.data().get("result").get(0).get("price"), "room price");
    }

    // ?sort= trên trang phòng của hotel: price = giá của phòng, name (tên cũ)
    // được map sang roomNumber; thuộc tính lạ -> 400, không bao giờ 500.
    @Test
    void hotelRoomPage_sortByLegacyPriceAndName_isMapped_unknownPropertyIs400() throws Exception {
        Room cheap = newRoom(deluxeA, "B200");   // 1,000,000
        Room pricey = newRoom(suiteA, "A100");   // 2,000,000
        String url = "/api/v1/hotel/" + hotelA.getId() + "/rooms";

        Resp byPriceDesc = get(url, null, Map.of("page", "1", "size", "10", "sort", "price,desc"));
        assertStatus(200, byPriceDesc);
        assertEquals(List.of(pricey.getId(), cheap.getId()), ids(byPriceDesc.data().get("result")));

        Resp byPriceAsc = get(url, null, Map.of("page", "1", "size", "10", "sort", "price,asc"));
        assertStatus(200, byPriceAsc);
        assertEquals(List.of(cheap.getId(), pricey.getId()), ids(byPriceAsc.data().get("result")));

        Resp byName = get(url, null, Map.of("page", "1", "size", "10", "sort", "name,asc"));
        assertStatus(200, byName);
        assertEquals(List.of(pricey.getId(), cheap.getId()), ids(byName.data().get("result")), "name -> roomNumber");

        Resp byRoomNumberDesc = get(url, null, Map.of("page", "1", "size", "10", "sort", "roomNumber,desc"));
        assertStatus(200, byRoomNumberDesc);
        assertEquals(List.of(cheap.getId(), pricey.getId()), ids(byRoomNumberDesc.data().get("result")));

        Resp unknown = get(url, null, Map.of("page", "1", "size", "10", "sort", "thumbnail,asc"));
        assertBadRequest(unknown, "Unsupported sort property: thumbnail");
    }
}
