package com.Mini_OTA.rebuild.services.Room;

import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

// RemakeRelationshipApi.md mục 1 (RoomType) + RemakeRelationShipTest.md mục 6:
// mọi quy tắc trong bảng field, 409 trùng tên, 404 khác hotel, 400 sai scope,
// hotelId trong body bị bỏ qua, averagePrice, response DTO.
@Tag("mysql")
class RoomTypeApiIntegrationTest extends RoomFixture {

    private static final String URL = "/api/manager/room-types";

    private Map<String, Object> fullBody(String label) {
        Map<String, Object> m = typeBody(label, 1500000, 2);
        m.put("allowSmoking", true);
        m.put("allowPets", false);
        m.put("cancellationPolicy", true);
        m.put("description", "Phòng 35m², giường king, ban công");
        m.put("thumbnail", "https://example.com/deluxe.jpg");
        m.put("images", List.of("https://example.com/1.jpg", "https://example.com/2.jpg"));
        m.put("amenityIds", List.of(roomWifi.getId(), roomMinibar.getId()));
        return m;
    }

    // ------------------------------------------------------------------ create

    @Test
    void create_shouldReturn201_withFullDto_andHotelFromLoggedInManager() throws Exception {
        JsonNode d = createType(managerA, fullBody("Deluxe"));

        assertEquals(uname("Deluxe"), d.get("name").asText());
        assertMoney("1500000", d.get("price"), "price");
        assertEquals(2, d.get("capacity").asInt());
        assertTrue(d.get("allowSmoking").asBoolean());
        assertFalse(d.get("allowPets").asBoolean());
        assertTrue(d.get("cancellationPolicy").asBoolean());
        assertEquals("Phòng 35m², giường king, ban công", d.get("description").asText());
        assertEquals("https://example.com/deluxe.jpg", d.get("thumbnail").asText());
        assertEquals(List.of("https://example.com/1.jpg", "https://example.com/2.jpg"),
                JSON.convertValue(d.get("images"), List.class));
        assertEquals(List.of(roomWifi.getId(), roomMinibar.getId()), ids(d.get("amenities")));
        assertEquals("ROOM", d.get("amenities").get(0).get("scope").asText());
        assertTrue(d.get("views").isArray());
        assertEquals(0, d.get("views").size());
        assertEquals(0, d.get("totalRooms").asLong());
        assertTrue(d.get("availableRooms").isNull(), "availableRooms only with dates");
        assertTrue(d.get("discounts").isArray());
        assertNull(d.get("hotel"), "no hotel back-reference");
        assertNull(d.get("rooms"), "no rooms back-reference");

        long hotelId = count("SELECT hotel_id FROM room_types WHERE id = ?", d.get("id").asLong());
        assertEquals(hotelA.getId(), hotelId);
    }

    @Test
    void create_shouldIgnoreHotelIdAndForbiddenFieldsInBody() throws Exception {
        Map<String, Object> body = typeBody("Ignore", 1000000, 2);
        body.put("hotelId", hotelB.getId());
        body.put("id", 999999);
        body.put("averagePrice", 1);
        body.put("createdBy", "hacker");

        JsonNode d = createType(managerA, body);

        assertNotEquals(999999L, d.get("id").asLong());
        assertEquals(hotelA.getId(),
                count("SELECT hotel_id FROM room_types WHERE id = ?", d.get("id").asLong()));
        assertEquals(0, count("SELECT COUNT(*) FROM room_types WHERE hotel_id = ?", hotelB.getId()));
        assertMoney("1000000", JSON.valueToTree(averagePrice(hotelA)), "averagePrice");
    }

    @Test
    void create_shouldDefaultBooleansToFalse_andEmptyListsWhenOmitted() throws Exception {
        JsonNode d = createType(managerA, typeBody("Plain", 500000, 1));
        assertFalse(d.get("allowSmoking").asBoolean());
        assertFalse(d.get("allowPets").asBoolean());
        assertFalse(d.get("cancellationPolicy").asBoolean());
        assertEquals(0, d.get("images").size());
        assertEquals(0, d.get("amenities").size());
    }

    @Test
    void create_shouldTrimStrings_andDeduplicateAmenityIds() throws Exception {
        Map<String, Object> body = typeBody(null, 500000, 2);
        body.put("name", "   " + uname("Trim") + "   ");
        body.put("description", "  mô tả  ");
        body.put("amenityIds", List.of(roomWifi.getId(), roomWifi.getId()));
        JsonNode d = createType(managerA, body);
        assertEquals(uname("Trim"), d.get("name").asText());
        assertEquals("mô tả", d.get("description").asText());
        assertEquals(List.of(roomWifi.getId()), ids(d.get("amenities")));
    }

    @Test
    void create_shouldReturn400_whenRequiredFieldsMissing() throws Exception {
        Resp r = post(URL, managerA, new LinkedHashMap<>());
        assertBadRequest(r, "name is required");
        assertBadRequest(r, "price is required");
        assertBadRequest(r, "capacity is required");
    }

    @Test
    void create_shouldReturn400_whenNameBlankAfterTrim() throws Exception {
        Map<String, Object> body = typeBody(null, 500000, 2);
        body.put("name", "    ");
        assertBadRequest(post(URL, managerA, body), "name is required");
    }

    @Test
    void create_shouldReturn400_whenNameLongerThan100() throws Exception {
        Map<String, Object> body = typeBody(null, 500000, 2);
        body.put("name", "N".repeat(101));
        assertBadRequest(post(URL, managerA, body), "name must be at most 100 characters");

        body.put("name", PREFIX + "N".repeat(100 - PREFIX.length()));
        assertStatus(201, post(URL, managerA, body));
    }

    @Test
    void create_shouldReturn400_whenPriceZeroOrNegative() throws Exception {
        assertBadRequest(post(URL, managerA, typeBody("P0", 0, 2)), "price must be greater than 0");
        assertBadRequest(post(URL, managerA, typeBody("Pneg", -1, 2)), "price must be greater than 0");
    }

    @Test
    void create_shouldReturn400_whenPriceHasMoreThanTwoDecimals() throws Exception {
        assertBadRequest(post(URL, managerA, typeBody("P3", new BigDecimal("100.123"), 2)),
                "price must have at most 2 decimal places");
        JsonNode ok = createType(managerA, typeBody("P2", new BigDecimal("100.12"), 2));
        assertMoney("100.12", ok.get("price"), "price");
    }

    @Test
    void create_shouldReturn400_whenCapacityOutOfRange() throws Exception {
        assertBadRequest(post(URL, managerA, typeBody("C0", 100000, 0)), "capacity must be between 1 and 20");
        assertBadRequest(post(URL, managerA, typeBody("C21", 100000, 21)), "capacity must be between 1 and 20");
        assertStatus(201, post(URL, managerA, typeBody("C1", 100000, 1)));
        assertStatus(201, post(URL, managerA, typeBody("C20", 100000, 20)));
    }

    @Test
    void create_shouldReturn400_whenDescriptionOrThumbnailTooLong() throws Exception {
        Map<String, Object> body = typeBody("Long", 100000, 2);
        body.put("description", "d".repeat(2001));
        assertBadRequest(post(URL, managerA, body), "description must be at most 2000 characters");

        body.put("description", "d".repeat(2000));
        body.put("thumbnail", "t".repeat(501));
        assertBadRequest(post(URL, managerA, body), "thumbnail must be at most 500 characters");

        body.put("thumbnail", "t".repeat(500));
        assertStatus(201, post(URL, managerA, body));
    }

    @Test
    void create_shouldReturn400_whenImagesTooManyOrTooLong() throws Exception {
        Map<String, Object> body = typeBody("Img", 100000, 2);
        List<String> many = new ArrayList<>();
        for (int i = 0; i < 21; i++) many.add("https://example.com/" + i + ".jpg");
        body.put("images", many);
        assertBadRequest(post(URL, managerA, body), "images must have at most 20 items");

        body.put("images", List.of("i".repeat(501)));
        assertBadRequest(post(URL, managerA, body), "each image must be at most 500 characters");

        body.put("images", many.subList(0, 20));
        JsonNode d = createType(managerA, body);
        assertEquals(20, d.get("images").size());
    }

    @Test
    void create_shouldReturn409_whenNameDuplicateInSameHotelIgnoringCase() throws Exception {
        createType(managerA, typeBody("Deluxe", 100000, 2));
        Map<String, Object> dup = typeBody(null, 200000, 2);
        dup.put("name", uname("Deluxe").toUpperCase(Locale.ROOT));
        Resp r = post(URL, managerA, dup);
        assertStatus(409, r);
        assertEquals(1, count("SELECT COUNT(*) FROM room_types WHERE hotel_id = ?", hotelA.getId()));
    }

    // Collation MySQL (utf8mb4_0900_ai_ci) coi "Phong Doi" và "Phòng Đôi" là
    // trùng ở UNIQUE(hotel_id, name) -> API phải trả 409, không được 500.
    @Test
    void create_shouldReturn409_notServerError_whenNameDiffersOnlyByAccents() throws Exception {
        createType(managerA, typeBody("Phong Doi", 100000, 2));
        Map<String, Object> dup = typeBody("Phòng Đôi", 100000, 2);
        Resp r = post(URL, managerA, dup);
        assertStatus(409, r);
        assertEquals(1, count("SELECT COUNT(*) FROM room_types WHERE hotel_id = ?", hotelA.getId()));
    }

    @Test
    void update_shouldReturn409_notServerError_whenRenamedToAccentVariantOfAnotherType() throws Exception {
        createType(managerA, typeBody("Phong Doi", 100000, 2));
        long id = createType(managerA, typeBody("Suite", 100000, 2)).get("id").asLong();
        assertStatus(409, put(URL + "/" + id, managerA, typeBody("Phòng Đôi", 100000, 2)));
    }

    @Test
    void create_shouldAllowSameNameInAnotherHotel() throws Exception {
        createType(managerA, typeBody("Deluxe", 100000, 2));
        createType(managerB, typeBody("Deluxe", 100000, 2));
    }

    @Test
    void create_shouldReturn400_whenAmenityIsHotelScope() throws Exception {
        Map<String, Object> body = typeBody("Scope", 100000, 2);
        body.put("amenityIds", List.of(roomWifi.getId(), hotelPool.getId()));
        Resp r = post(URL, managerA, body);
        assertBadRequest(r, String.valueOf(hotelPool.getId()));
        assertEquals(0, count("SELECT COUNT(*) FROM room_types WHERE hotel_id = ?", hotelA.getId()));
    }

    @Test
    void create_shouldReturn400_whenAmenityIdDoesNotExist() throws Exception {
        Map<String, Object> body = typeBody("Missing", 100000, 2);
        body.put("amenityIds", List.of(987654321L));
        assertBadRequest(post(URL, managerA, body), "987654321");
    }

    @Test
    void create_shouldRecalculateAveragePrice() throws Exception {
        assertNull(averagePrice(hotelA));
        createType(managerA, typeBody("T1", 1000000, 2));
        createType(managerA, typeBody("T2", 2000000, 2));
        assertEquals(0, new BigDecimal("1500000").compareTo(averagePrice(hotelA)));
    }

    // ------------------------------------------------------------------ security

    @Test
    void managerEndpoints_shouldReturn401_whenAnonymous() throws Exception {
        assertStatus(401, get(URL, null));
        assertStatus(401, post(URL, null, typeBody("Anon", 100000, 2)));
        assertStatus(401, put(URL + "/1", null, typeBody("Anon", 100000, 2)));
        assertStatus(401, delete(URL + "/1", null));
    }

    @Test
    void create_shouldReturn403_withoutRoomTypeCreatePermission() throws Exception {
        assertStatus(403, post(URL, readOnlyA, typeBody("NoPerm", 100000, 2)));
    }

    @Test
    void managerEndpoints_shouldReturn403_whenUserHasNoHotelOrIsSystemAdmin() throws Exception {
        assertStatus(403, post(URL, noHotel, typeBody("NoHotel", 100000, 2)));
        assertStatus(403, get(URL, noHotel));
        assertStatus(403, post(URL, admin, typeBody("Admin", 100000, 2)));
    }

    // ------------------------------------------------------------------ update

    @Test
    void update_shouldReplaceAllFields_imagesAndAmenities() throws Exception {
        JsonNode created = createType(managerA, fullBody("Deluxe"));
        long id = created.get("id").asLong();

        Map<String, Object> body = typeBody("Deluxe2", 1500000, 3);
        body.put("images", List.of("https://example.com/new.jpg"));
        body.put("amenityIds", List.of(roomMinibar.getId()));
        Resp r = put(URL + "/" + id, managerA, body);
        assertStatus(200, r);

        JsonNode d = r.data();
        assertEquals(uname("Deluxe2"), d.get("name").asText());
        assertEquals(3, d.get("capacity").asInt());
        assertFalse(d.get("allowSmoking").asBoolean(), "full replace: omitted boolean = false");
        assertFalse(d.get("cancellationPolicy").asBoolean());
        assertTrue(d.get("description").isNull());
        assertTrue(d.get("thumbnail").isNull());
        assertEquals(List.of("https://example.com/new.jpg"), JSON.convertValue(d.get("images"), List.class));
        assertEquals(List.of(roomMinibar.getId()), ids(d.get("amenities")));
        assertEquals(1, count("SELECT COUNT(*) FROM room_type_images WHERE room_type_id = ?", id));
        assertEquals(1, count("SELECT COUNT(*) FROM room_type_amenities WHERE room_type_id = ?", id));
    }

    @Test
    void update_withEmptyListsClearsImagesAndAmenities() throws Exception {
        long id = createType(managerA, fullBody("Deluxe")).get("id").asLong();
        Map<String, Object> body = typeBody("Deluxe", 1500000, 2);
        body.put("images", List.of());
        body.put("amenityIds", null);
        assertStatus(200, put(URL + "/" + id, managerA, body));
        assertEquals(0, count("SELECT COUNT(*) FROM room_type_images WHERE room_type_id = ?", id));
        assertEquals(0, count("SELECT COUNT(*) FROM room_type_amenities WHERE room_type_id = ?", id));
    }

    @Test
    void update_shouldReturn404_whenRoomTypeBelongsToAnotherHotel() throws Exception {
        long id = createType(managerA, typeBody("Deluxe", 100000, 2)).get("id").asLong();
        Resp r = put(URL + "/" + id, managerB, typeBody("Hacked", 1, 2));
        assertStatus(404, r);
        assertEquals(uname("Deluxe"), jdbc.queryForObject("SELECT name FROM room_types WHERE id = ?", String.class, id));
    }

    @Test
    void update_shouldReturn409_whenRenamingToAnotherTypesName_butAllowKeepingOwnName() throws Exception {
        createType(managerA, typeBody("Deluxe", 100000, 2));
        long id = createType(managerA, typeBody("Suite", 100000, 2)).get("id").asLong();

        Map<String, Object> clash = typeBody(null, 100000, 2);
        clash.put("name", uname("deluxe"));
        assertStatus(409, put(URL + "/" + id, managerA, clash));

        Map<String, Object> ownName = typeBody(null, 100000, 2);
        ownName.put("name", uname("SUITE"));
        assertStatus(200, put(URL + "/" + id, managerA, ownName));
    }

    @Test
    void update_shouldReturn400_whenAmenityWrongScope_andValidateBody() throws Exception {
        long id = createType(managerA, typeBody("Deluxe", 100000, 2)).get("id").asLong();
        Map<String, Object> body = typeBody("Deluxe", 100000, 2);
        body.put("amenityIds", List.of(hotelParking.getId()));
        assertBadRequest(put(URL + "/" + id, managerA, body), String.valueOf(hotelParking.getId()));
        assertBadRequest(put(URL + "/" + id, managerA, typeBody("Deluxe", -5, 2)), "price must be greater than 0");
    }

    @Test
    void update_priceChange_shouldRecalculateAveragePrice() throws Exception {
        long id = createType(managerA, typeBody("T1", 1000000, 2)).get("id").asLong();
        createType(managerA, typeBody("T2", 2000000, 2));
        assertStatus(200, put(URL + "/" + id, managerA, typeBody("T1", 3000000, 2)));
        assertEquals(0, new BigDecimal("2500000").compareTo(averagePrice(hotelA)));
    }

    @Test
    void update_shouldIgnoreHotelIdInBody() throws Exception {
        long id = createType(managerA, typeBody("Deluxe", 100000, 2)).get("id").asLong();
        Map<String, Object> body = typeBody("Deluxe", 100000, 2);
        body.put("hotelId", hotelB.getId());
        assertStatus(200, put(URL + "/" + id, managerA, body));
        assertEquals(hotelA.getId(), count("SELECT hotel_id FROM room_types WHERE id = ?", id));
    }

    // ------------------------------------------------------------------ delete

    @Test
    void delete_emptyRoomType_shouldDelete_andSetAveragePriceNull() throws Exception {
        long id = createType(managerA, fullBody("Deluxe")).get("id").asLong();
        assertNotNull(averagePrice(hotelA));
        assertStatus(200, delete(URL + "/" + id, managerA));
        assertEquals(0, count("SELECT COUNT(*) FROM room_types WHERE id = ?", id));
        assertEquals(0, count("SELECT COUNT(*) FROM room_type_images WHERE room_type_id = ?", id));
        assertEquals(0, count("SELECT COUNT(*) FROM room_type_amenities WHERE room_type_id = ?", id));
        assertNull(averagePrice(hotelA), "no RoomType left -> averagePrice null, not 0");
    }

    @Test
    void delete_shouldReturn409_whenRoomTypeHasRooms_andKeepRooms() throws Exception {
        RoomType type = newType(hotelA, "Deluxe", "100000");
        Room room = newRoom(type, "101");
        assertStatus(409, delete(URL + "/" + type.getId(), managerA));
        assertEquals(1, count("SELECT COUNT(*) FROM room_types WHERE id = ?", type.getId()));
        assertEquals(1, count("SELECT COUNT(*) FROM rooms WHERE id = ?", room.getId()));
    }

    @Test
    void delete_shouldReturn409_whenRoomTypeHasBookings_andKeepThem() throws Exception {
        RoomType type = newType(hotelA, "Deluxe", "100000");
        Room room = newRoom(type, "101");
        newBooking(room, LocalDate.now().minusDays(10), LocalDate.now().minusDays(8), PaymentStatus.Completed);
        Resp r = delete(URL + "/" + type.getId(), managerA);
        assertStatus(409, r);
        assertTrue(errors(r).stream().anyMatch(e -> e.contains("booking")), r.toString());
        assertEquals(1, count("SELECT COUNT(*) FROM booking_rooms WHERE room_id = ?", room.getId()));
    }

    @Test
    void delete_shouldReturn404_whenRoomTypeBelongsToAnotherHotel() throws Exception {
        long id = createType(managerA, typeBody("Deluxe", 100000, 2)).get("id").asLong();
        assertStatus(404, delete(URL + "/" + id, managerB));
        assertEquals(1, count("SELECT COUNT(*) FROM room_types WHERE id = ?", id));
    }

    @Test
    void delete_shouldReturn403_withoutPermission() throws Exception {
        long id = createType(managerA, typeBody("Deluxe", 100000, 2)).get("id").asLong();
        assertStatus(403, delete(URL + "/" + id, readOnlyA));
    }

    // ------------------------------------------------------------------ manager reads

    @Test
    void managerList_shouldReturnOnlyOwnHotelTypes() throws Exception {
        long a = createType(managerA, typeBody("A", 100000, 2)).get("id").asLong();
        long b = createType(managerB, typeBody("B", 100000, 2)).get("id").asLong();

        Resp listA = get(URL, managerA);
        assertStatus(200, listA);
        assertEquals(List.of(a), ids(listA.data()));

        assertStatus(200, get(URL + "/" + a, managerA));
        assertStatus(404, get(URL + "/" + b, managerA), "no data leak across hotels");
    }

    private static void assertStatus(int expected, Resp r, String why) {
        assertEquals(expected, r.status(), why + ": " + r);
    }

    // ------------------------------------------------------------------ public

    @Test
    void publicList_shouldReturnDtos_withAggregatedViews_availability_andDiscountsArray() throws Exception {
        RoomType deluxe = newType(hotelA, "Deluxe", "1500000", roomWifi, roomMinibar);
        RoomType suite = newType(hotelA, "Suite", "3000000");
        Room r101 = newRoom(deluxe, "101", seaView, cityView);
        Room r102 = newRoom(deluxe, "102", seaView);
        newRoom(deluxe, "103", com.Mini_OTA.rebuild.util.constant.RoomStatus.MAINTENANCE, gardenView);
        newRoom(suite, "201");

        LocalDate in = LocalDate.now().plusDays(20);
        LocalDate out = in.plusDays(2);
        newBooking(r101, in.minusDays(1), in.plusDays(1), PaymentStatus.Completed); // overlaps -> busy
        newBooking(r102, in.minusDays(2), in, PaymentStatus.Completed);             // ends on checkIn -> free

        Resp r = get("/api/v1/hotels/" + hotelA.getId() + "/room-types", null,
                Map.of("checkIn", in.toString(), "checkOut", out.toString()));
        assertStatus(200, r);
        JsonNode list = r.data();
        assertEquals(List.of(deluxe.getId(), suite.getId()), ids(list));

        JsonNode d = list.get(0);
        assertNull(d.get("hotel"));
        assertNull(d.get("rooms"));
        assertEquals(List.of(roomWifi.getId(), roomMinibar.getId()), ids(d.get("amenities")));
        assertEquals(List.of(seaView.getId(), cityView.getId(), gardenView.getId()), ids(d.get("views")),
                "DISTINCT views over the type's rooms");
        assertEquals(3, d.get("totalRooms").asLong());
        assertEquals(1, d.get("availableRooms").asLong(), "101 booked, 103 maintenance -> only 102 free");
        assertTrue(d.get("discounts").isArray());
        assertEquals(0, d.get("discounts").size());

        JsonNode s = list.get(1);
        assertEquals(1, s.get("availableRooms").asLong());
        assertEquals(0, s.get("amenities").size());
        assertEquals(0, s.get("views").size());
    }

    @Test
    void publicList_withoutDates_hasNullAvailableRooms_andIsPublic() throws Exception {
        RoomType deluxe = newType(hotelA, "Deluxe", "1500000");
        newRoom(deluxe, "101");
        Resp r = get("/api/v1/hotels/" + hotelA.getId() + "/room-types", null);
        assertStatus(200, r);
        assertTrue(r.data().get(0).get("availableRooms").isNull());
        assertEquals(1, r.data().get(0).get("totalRooms").asLong());
    }

    @Test
    void publicList_shouldReturn400_whenCheckOutNotAfterCheckIn_orOnlyOneDate() throws Exception {
        String url = "/api/v1/hotels/" + hotelA.getId() + "/room-types";
        LocalDate d = LocalDate.now().plusDays(5);
        assertStatus(400, get(url, null, Map.of("checkIn", d.toString(), "checkOut", d.toString())));
        assertStatus(400, get(url, null, Map.of("checkIn", d.toString(), "checkOut", d.minusDays(1).toString())));
        assertStatus(400, get(url, null, Map.of("checkIn", d.toString())));
        assertStatus(400, get(url, null, Map.of("checkIn", "not-a-date", "checkOut", d.toString())));
    }

    @Test
    void publicList_shouldReturn404_forUnknownHotel() throws Exception {
        assertStatus(404, get("/api/v1/hotels/987654321/room-types", null));
    }

    @Test
    void publicDetail_shouldReturnDto_and404WhenMissing() throws Exception {
        RoomType deluxe = newType(hotelA, "Deluxe", "1500000", roomWifi);
        newRoom(deluxe, "101", seaView);
        LocalDate in = LocalDate.now().plusDays(3);
        Resp r = get("/api/v1/room-types/" + deluxe.getId(), null,
                Map.of("checkIn", in.toString(), "checkOut", in.plusDays(1).toString()));
        assertStatus(200, r);
        assertEquals(deluxe.getId(), r.data().get("id").asLong());
        assertEquals(1, r.data().get("availableRooms").asLong());
        assertEquals(List.of(seaView.getId()), ids(r.data().get("views")));

        assertStatus(404, get("/api/v1/room-types/987654321", null));
    }

    @Test
    void hotelDetail_averagePriceIsNull_whenHotelHasNoRoomType() throws Exception {
        Resp r = get("/api/v1/hotels/" + hotelB.getId(), null);
        assertStatus(200, r);
        assertTrue(r.data().has("averagePrice"));
        assertTrue(r.data().get("averagePrice").isNull(), "averagePrice must be null, not 0: " + r.raw());
    }

    @Test
    void hotelDetail_returnsRoomDtos_withDiscountsArray_andHotelAmenities() throws Exception {
        RoomType deluxe = newType(hotelA, "Deluxe", "1500000");
        Room room = newRoom(deluxe, "101", seaView);
        assertStatus(200, put("/api/manager/hotel/amenities", managerA, Map.of("amenityIds", List.of(hotelPool.getId()))));
        // Tạo qua API -> tính lại averagePrice trên MỌI RoomType của hotel: AVG(1500000, 500000).
        createType(managerA, typeBody("Other", 500000, 2));

        Resp r = get("/api/v1/hotels/" + hotelA.getId(), null);
        assertStatus(200, r);
        JsonNode rooms = r.data().get("rooms");
        assertEquals(1, rooms.size());
        JsonNode rr = rooms.get(0);
        assertEquals(room.getId(), rr.get("id").asLong());
        assertEquals("101", rr.get("roomNumber").asText());
        assertEquals(deluxe.getId(), rr.get("roomType").get("id").asLong());
        assertEquals(uname("Deluxe"), rr.get("roomType").get("name").asText());
        assertEquals(List.of(seaView.getId()), ids(rr.get("views")));
        assertTrue(rr.get("discounts").isArray(), "rooms shown to guests carry discount tags: " + rr);
        assertNull(rr.get("price"));
        assertNull(rr.get("hotel"));
        assertEquals(List.of(hotelPool.getId()), ids(r.data().get("amenities")));
        // averagePrice = AVG of every RoomType of the hotel (recalculated on API create).
        assertEquals(0, new BigDecimal("1000000").compareTo(new BigDecimal(r.data().get("averagePrice").asText())));
    }
}
