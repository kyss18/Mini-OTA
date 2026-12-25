package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.domain.Amenities;
import com.Mini_OTA.rebuild.domain.Review;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.View;
import com.Mini_OTA.rebuild.util.DiscountPricing;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

// CrudServicesTest.md §10 — CM-01..06 (shared contract of the 9 services).
@Tag("mysql")
class CommonApiTest extends CrudFixture {

    // ------------------------------------------------------------------ helpers

    private static Set<String> keys(JsonNode node) {
        Set<String> out = new TreeSet<>();
        node.fieldNames().forEachRemaining(out::add);
        return out;
    }

    private static void assertKeys(JsonNode node, Set<String> expected, String what) {
        assertNotNull(node, what + " missing");
        assertEquals(new TreeSet<>(expected), keys(node), what + " keys");
    }

    private static void assertType(JsonNode node, String field, Predicate<JsonNode> ok, String type) {
        JsonNode v = node.get(field);
        assertNotNull(v, field + " missing in " + node);
        assertTrue(v.isNull() || ok.test(v), field + " must be " + type + " (or null) but was " + v);
    }

    private static void assertEnvelope(Resp r, int status) {
        assertEquals(status, r.status(), r.toString());
        assertKeys(r.body(), Set.of("statuscode", "error", "message", "data"), "success envelope");
        assertEquals(status, r.body().get("statuscode").asInt());
        assertTrue(r.body().get("error").isNull());
        assertTrue(r.body().get("message").isTextual());
    }

    private static final Set<String> AUDIT = Set.of("createdAt", "createdBy", "updatedAt", "updatedBy");

    private static Set<String> with(Set<String> base, String... extra) {
        Set<String> s = new TreeSet<>(base);
        s.addAll(Arrays.asList(extra));
        return s;
    }

    // ------------------------------------------------------------------ CM-01

    @Test
    void CM_01_jsonStructure_ofEachEndpoint() throws Exception {
        // RoomType
        Amenities wifi = newAmenity("Wifi", AmenityScope.ROOM);
        Map<String, Object> type = new LinkedHashMap<>(Map.of("name", uname("Type"), "price", 500000, "capacity", 2, "amenityIds", List.of(wifi.getId())));
        Resp rt = post("/api/manager/room-types", managerA, type);
        assertEnvelope(rt, 201);
        assertKeys(rt.data(), Set.of("id", "name", "price", "capacity", "allowSmoking", "allowPets", "cancellationPolicy",
                "description", "thumbnail", "amenities", "views", "totalRooms", "availableRooms", "discounts"), "room type");
        assertType(rt.data(), "id", JsonNode::isIntegralNumber, "integer");
        assertType(rt.data(), "capacity", JsonNode::isIntegralNumber, "integer");
        assertType(rt.data(), "allowSmoking", JsonNode::isBoolean, "boolean");
        assertType(rt.data(), "amenities", JsonNode::isArray, "array");
        assertKeys(rt.data().get("amenities").get(0), Set.of("id", "name", "icon", "scope"), "room type amenity");

        // Room
        long typeId = rt.data().get("id").asLong();
        Resp rm = post("/api/manager/rooms", managerA, Map.of("roomNumber", "CM1", "roomTypeId", typeId));
        assertEnvelope(rm, 201);
        assertTrue(keys(rm.data()).containsAll(Set.of("id", "roomNumber", "floor", "status", "roomType", "views")),
                "room keys: " + keys(rm.data()));
        assertType(rm.data().get("roomType"), "price", JsonNode::isNumber, "number");
        assertType(rm.data(), "status", JsonNode::isTextual, "string");
        assertKeys(rm.data().get("roomType"), Set.of("id", "name", "price"), "room.roomType");

        // Room public detail
        Resp rd = get("/api/v1/rooms/" + rm.data().get("id").asLong(), null);
        assertEnvelope(rd, 200);
        assertKeys(rd.data(), with(AUDIT, "id", "roomNumber", "floor", "status", "roomType", "views",
                "discounts", "wishlisted", "minDate", "maxDate", "unavailableRanges"), "room detail");
        assertType(rd.data(), "wishlisted", JsonNode::isBoolean, "boolean");
        assertType(rd.data(), "minDate", JsonNode::isTextual, "date string");

        // Discount
        Map<String, Object> disc = new LinkedHashMap<>();
        disc.put("name", uname("Disc"));
        disc.put("discountValue", 10);
        disc.put("discountUnit", "PERCENT");
        disc.put("startDate", DiscountPricing.today().plusDays(1).toString());
        disc.put("endDate", DiscountPricing.today().plusDays(5).toString());
        disc.put("roomIds", List.of());
        Resp dc = post("/api/v1/discounts", managerA, disc);
        assertEnvelope(dc, 201);
        assertKeys(dc.data(), Set.of("id", "hotelId", "hotelName", "name", "discountValue", "discountUnit", "startDate",
                "endDate", "active", "roomIds", "createdAt", "updatedAt", "createdBy"), "discount");
        assertType(dc.data(), "discountValue", JsonNode::isNumber, "number");
        assertType(dc.data(), "roomIds", JsonNode::isArray, "array");

        // Amenity (entity JSON; audit keys added by BaseAuditEntity)
        Resp am = post("/api/v1/amenity", admin, Map.of("name", uname("Am"), "icon", "i", "scope", "HOTEL"));
        assertEnvelope(am, 201);
        assertKeys(am.data(), with(AUDIT, "id", "name", "icon", "scope"), "amenity");

        // View
        Resp vw = post("/api/v1/view", admin, Map.of("name", uname("Vw"), "icon", "i"));
        assertEnvelope(vw, 200);
        assertKeys(vw.data(), with(AUDIT, "id", "name", "icon"), "view");

        // Role
        Long permId = permissionsRepository.findAll().stream().filter(p -> p.getPermissionName().equals("WISHLIST_READ"))
                .findFirst().orElseThrow().getId();
        Resp ro = post("/api/v1/roles", admin, Map.of("roleName", uname("Role"), "level", 30, "permissionIds", List.of(permId)));
        assertEnvelope(ro, 200);
        assertKeys(ro.data(), with(AUDIT, "id", "roleName", "description", "active", "isDefault", "level", "permissions"), "role");
        assertType(ro.data(), "level", JsonNode::isIntegralNumber, "integer");
        assertType(ro.data(), "permissions", JsonNode::isArray, "array");

        // User (sign-up)
        Resp us = post("/api/v1/users", null, Map.of("fullName", "CM", "username", "crudit_cm_" + tag,
                "email", nextEmail(), "password", "secret123", "phone", "0912345678"));
        assertEnvelope(us, 200);
        assertKeys(us.data(), with(AUDIT, "id", "email", "fullName", "username", "phone", "roleId", "roleName", "hotelId"), "user");

        // Hotel (create returns the entity, read returns ResHotelDTo)
        Resp ht = post("/api/v1/hotels", admin, Map.of("name", uname("Hotel"), "address", "1 St", "image", "https://e.com/i.jpg",
                "latitude", "1", "longitude", "2", "wardId", "00004"));
        assertEnvelope(ht, 201);
        assertTrue(keys(ht.data()).containsAll(with(AUDIT, "id", "name", "address", "image", "latitude", "longitude",
                "averagePrice", "ward")), "hotel keys: " + keys(ht.data()));
        Resp hr = get("/api/v1/hotels/" + ht.data().get("id").asLong(), null);
        assertEnvelope(hr, 200);
        assertKeys(hr.data(), Set.of("id", "name", "address", "image", "latitude", "longitude", "ward", "rooms",
                "averagePrice", "amenities"), "hotel detail");

        // Review
        Resp rv = post("/api/v1/hotels/" + hotelA.getId() + "/reviews", customer, Map.of("rating", 5, "comment", "x"));
        assertEnvelope(rv, 200);
        assertTrue(keys(rv.data()).containsAll(with(AUDIT, "id", "rating", "comment", "user")), "review keys: " + keys(rv.data()));
        assertType(rv.data(), "rating", JsonNode::isIntegralNumber, "integer");
    }

    // ------------------------------------------------------------------ CM-02

    private static void assertErrorEnvelope(Resp r, int status, String message) {
        assertEquals(status, r.status(), r.toString());
        assertKeys(r.body(), Set.of("statuscode", "error", "message", "data"), "error envelope");
        assertEquals(status, r.body().get("statuscode").asInt());
        assertTrue(r.body().get("error").isTextual() || r.body().get("error").isArray(), "error string|array: " + r);
        assertEquals(message, r.body().get("message").asText(), "message of " + r);
        assertTrue(r.body().get("data").isNull());
    }

    @Test
    void CM_02_errorFormat_400_403_404_409() throws Exception {
        // 400: Bean Validation -> string when one field, array when several
        Resp v1 = post("/api/manager/room-types", managerA, Map.of("capacity", 2, "price", 1000));
        assertErrorEnvelope(v1, 400, "Call API failed");
        assertTrue(v1.body().get("error").isTextual());
        Resp v2 = post("/api/manager/room-types", managerA, Map.of());
        assertErrorEnvelope(v2, 400, "Call API failed");
        assertTrue(v2.body().get("error").isArray());
        // 400: legacy ExceptMessage (string)
        Resp bad = get("/api/v1/rooms/987654321", null);
        assertErrorEnvelope(bad, 400, "Call API failed");
        assertTrue(bad.body().get("error").isTextual());
        // 400: legacy ExceptionMessageArrayList with ONE error, no alwaysArray -> string, message "Call API success"
        Resp one = post("/api/manager/room-types", managerA, Map.of("name", uname("X"), "price", 1000, "capacity", 2, "amenityIds", List.of(987654321L)));
        assertErrorEnvelope(one, 400, "Call API success");
        assertTrue(one.body().get("error").isTextual(), one.toString());
        // 400: ExceptionMessageArrayList with alwaysArray (Discount validation) -> array even for one error
        Map<String, Object> disc = new LinkedHashMap<>();
        disc.put("name", uname("CM02"));
        disc.put("discountValue", 10);
        disc.put("startDate", DiscountPricing.today().plusDays(1).toString());
        disc.put("endDate", DiscountPricing.today().plusDays(2).toString());
        disc.put("roomIds", List.of());
        Resp arr = post("/api/v1/discounts", managerA, disc); // only "Discount unit is required"
        assertErrorEnvelope(arr, 400, "Call API success");
        assertTrue(arr.body().get("error").isArray(), arr.toString());
        assertEquals(1, arr.body().get("error").size(), arr.toString());
        // 403: @PreAuthorize
        assertErrorEnvelope(post("/api/v1/amenity", customer, Map.of("name", uname("N"), "icon", "i")), 403, "Call API failed");
        // 403: service Forbidden
        Role l1 = newRole("CM_L1", 1, "WISHLIST_READ");
        assertErrorEnvelope(delete("/api/v1/roles/" + l1.getId(), admin), 403, "Call API failed");
        // 404: NotFound
        assertErrorEnvelope(get("/api/manager/room-types/987654321", managerA), 404, "Call API failed");
        // 409: legacy Confict (message "Call API success")
        RoomType t = newType(hotelA, "Dup");
        assertErrorEnvelope(post("/api/manager/room-types", managerA, Map.of("name", t.getName(), "price", 1000, "capacity", 2)), 409, "Call API success");
        // 409: ConflictException (View duplicate, new class)
        View v = newView("DupV");
        assertErrorEnvelope(post("/api/v1/view", admin, Map.of("name", v.getName(), "icon", v.getIcon())), 409, "Call API failed");
    }

    // ------------------------------------------------------------------ CM-03

    @Test
    void CM_03_protectedEndpointWithoutToken_returns401() throws Exception {
        List<Object[]> calls = List.of(
                new Object[]{HttpMethod.POST, "/api/manager/room-types", Map.of("name", "x", "capacity", 1)},
                new Object[]{HttpMethod.GET, "/api/manager/room-types", null},
                new Object[]{HttpMethod.POST, "/api/manager/rooms", Map.of("roomNumber", "1", "roomTypeId", 1)},
                new Object[]{HttpMethod.GET, "/api/v1/discounts", null},
                new Object[]{HttpMethod.POST, "/api/v1/discounts", Map.of()},
                new Object[]{HttpMethod.GET, "/api/v1/roles", null},
                new Object[]{HttpMethod.DELETE, "/api/v1/roles/1", null},
                new Object[]{HttpMethod.POST, "/api/v1/amenity", Map.of("name", "x", "icon", "y")},
                new Object[]{HttpMethod.POST, "/api/v1/view", Map.of("name", "x", "icon", "y")},
                new Object[]{HttpMethod.POST, "/api/v1/hotels", Map.of()},
                new Object[]{HttpMethod.DELETE, "/api/v1/hotels/" + hotelA.getId(), null},
                new Object[]{HttpMethod.PATCH, "/api/v1/reviews/1", Map.of("rating", 1)},
                new Object[]{HttpMethod.GET, "/api/v1/admin/users/1", null},
                new Object[]{HttpMethod.GET, "/api/v1/users/me", null});
        for (Object[] c : calls) {
            Resp r = sendWithToken((HttpMethod) c[0], (String) c[1], null, c[2]);
            assertEquals(401, r.status(), c[0] + " " + c[1] + " -> " + r);
        }
        assertEquals(1, count("SELECT COUNT(*) FROM hotels WHERE id = ?", hotelA.getId()));
    }

    // ------------------------------------------------------------------ CM-04 / CM-05

    private void assertAuditFilled(String table, String idColumn, long id, String expectedActor) {
        Map<String, Object> row = row("SELECT created_at, created_by, updated_at, updated_by FROM " + table
                + " WHERE " + idColumn + " = ?", id);
        assertNotNull(row.get("created_at"), table + ".created_at");
        assertNotNull(row.get("updated_at"), table + ".updated_at");
        assertEquals(expectedActor, row.get("created_by"), table + ".created_by");
        assertEquals(expectedActor, row.get("updated_by"), table + ".updated_by");
    }

    @Test
    void CM_04_create_allAuditFieldsFilled() throws Exception {
        String mgr = managerA.getEmail();
        String adm = admin.getEmail();

        long typeId = post("/api/manager/room-types", managerA, Map.of("name", uname("AT"), "price", 1000, "capacity", 2)).data().get("id").asLong();
        assertAuditFilled("room_types", "id", typeId, mgr);

        long roomId = post("/api/manager/rooms", managerA, Map.of("roomNumber", "AU1", "roomTypeId", typeId))
                .data().get("id").asLong();
        assertAuditFilled("rooms", "id", roomId, mgr);

        Map<String, Object> disc = new LinkedHashMap<>();
        disc.put("name", uname("AD"));
        disc.put("discountValue", 10);
        disc.put("discountUnit", "PERCENT");
        disc.put("startDate", DiscountPricing.today().toString());
        disc.put("endDate", DiscountPricing.today().plusDays(1).toString());
        disc.put("roomIds", List.of());
        long discId = post("/api/v1/discounts", managerA, disc).data().get("id").asLong();
        assertAuditFilled("discounts", "discountid", discId, mgr);

        long amId = post("/api/v1/amenity", admin, Map.of("name", uname("AA"), "icon", "i")).data().get("id").asLong();
        assertAuditFilled("amenities", "id", amId, adm);

        long vwId = post("/api/v1/view", admin, Map.of("name", uname("AV"), "icon", "i")).data().get("id").asLong();
        assertAuditFilled("views", "id", vwId, adm);

        Long permId = permissionsRepository.findAll().stream().filter(p -> p.getPermissionName().equals("WISHLIST_READ"))
                .findFirst().orElseThrow().getId();
        long roleId = post("/api/v1/roles", admin, Map.of("roleName", uname("AR"), "level", 30, "permissionIds", List.of(permId)))
                .data().get("id").asLong();
        assertAuditFilled("roles", "roleid", roleId, adm);

        long hotelId = post("/api/v1/hotels", admin, Map.of("name", uname("AH"), "address", "1", "image", "https://e.com/i.jpg",
                "latitude", "1", "longitude", "2", "wardId", "00004")).data().get("id").asLong();
        assertAuditFilled("hotels", "id", hotelId, adm);

        long reviewId = post("/api/v1/hotels/" + hotelA.getId() + "/reviews", customer, Map.of("rating", 4))
                .data().get("id").asLong();
        assertAuditFilled("reviews", "id", reviewId, customer.getEmail());

        // Anonymous sign-up: nobody logged in -> actor fallback "SYSTEM".
        String email = nextEmail();
        long userId = post("/api/v1/users", null, Map.of("fullName", "A", "username", "crudit_au_" + tag, "email", email,
                "password", "secret123", "phone", "0912345678")).data().get("id").asLong();
        assertAuditFilled("users", "id", userId, "SYSTEM");
    }

    private void backdate(String table, String idColumn, long id) {
        jdbc.update("UPDATE " + table + " SET created_at = '2020-01-01 00:00:00', created_by = 'creator@old', "
                + "updated_at = '2020-01-01 00:00:00', updated_by = 'creator@old' WHERE " + idColumn + " = ?", id);
    }

    private LocalDateTime column(String table, String column, String idColumn, long id) {
        return jdbc.queryForObject("SELECT " + column + " FROM " + table + " WHERE " + idColumn + " = ?", LocalDateTime.class, id);
    }

    private void assertCreatedKeptUpdatedBumped(String table, String idColumn, long id, String updater) {
        LocalDateTime old = LocalDateTime.of(2020, 1, 1, 0, 0);
        assertEquals(old, column(table, "created_at", idColumn, id), table + ".created_at changed");
        assertEquals("creator@old", jdbc.queryForObject("SELECT created_by FROM " + table + " WHERE " + idColumn + " = ?",
                String.class, id), table + ".created_by changed");
        LocalDateTime updatedAt = column(table, "updated_at", idColumn, id);
        assertNotNull(updatedAt, table + ".updated_at");
        assertTrue(updatedAt.isAfter(old.plusDays(1)), table + ".updated_at not bumped: " + updatedAt);
        assertEquals(updater, jdbc.queryForObject("SELECT updated_by FROM " + table + " WHERE " + idColumn + " = ?",
                String.class, id), table + ".updated_by");
    }

    @Test
    void CM_05_update_createdAtAndCreatedByUnchanged() throws Exception {
        RoomType type = newType(hotelA, "U5");
        backdate("room_types", "id", type.getId());
        assertStatus(200, put("/api/manager/room-types/" + type.getId(), managerA, Map.of("name", uname("U5b"), "price", 1000, "capacity", 3)));
        assertCreatedKeptUpdatedBumped("room_types", "id", type.getId(), managerA.getEmail());

        Room room = newRoom(type, "U5R");
        backdate("rooms", "id", room.getId());
        assertStatus(200, put("/api/manager/rooms/" + room.getId(), managerA,
                Map.of("roomNumber", "U5R", "floor", 3, "roomTypeId", type.getId())));
        assertCreatedKeptUpdatedBumped("rooms", "id", room.getId(), managerA.getEmail());

        Amenities am = newAmenity("U5A", AmenityScope.ROOM);
        backdate("amenities", "id", am.getId());
        assertStatus(200, put("/api/v1/amenity", admin, Map.of("id", am.getId(), "name", uname("U5A2"), "icon", "x")));
        assertCreatedKeptUpdatedBumped("amenities", "id", am.getId(), admin.getEmail());

        View vw = newView("U5V");
        backdate("views", "id", vw.getId());
        assertStatus(200, put("/api/v1/view", admin, Map.of("id", vw.getId(), "name", uname("U5V2"), "icon", "x")));
        assertCreatedKeptUpdatedBumped("views", "id", vw.getId(), admin.getEmail());

        Role role = newRole("U5ROLE", 30, "WISHLIST_READ");
        backdate("roles", "roleid", role.getId());
        assertStatus(200, patch("/api/v1/roles/" + role.getId(), admin, Map.of("description", "changed")));
        assertCreatedKeptUpdatedBumped("roles", "roleid", role.getId(), admin.getEmail());

        Review review = newReview(customer, hotelA, null, 3, "c");
        backdate("reviews", "id", review.getId());
        assertStatus(200, patch("/api/v1/reviews/" + review.getId(), customer, Map.of("comment", "changed")));
        assertCreatedKeptUpdatedBumped("reviews", "id", review.getId(), customer.getEmail());

        var disc = newDiscount(hotelA, "U5D", DiscountPricing.today(), DiscountPricing.today().plusDays(3));
        backdate("discounts", "discountid", disc.getId());
        Map<String, Object> db = new LinkedHashMap<>();
        db.put("name", uname("U5D2"));
        db.put("discountValue", 15);
        db.put("discountUnit", "PERCENT");
        db.put("startDate", DiscountPricing.today().toString());
        db.put("endDate", DiscountPricing.today().plusDays(3).toString());
        db.put("roomIds", List.of());
        db.put("active", true);
        assertStatus(200, put("/api/v1/discounts/" + disc.getId(), managerA, db));
        assertCreatedKeptUpdatedBumped("discounts", "discountid", disc.getId(), managerA.getEmail());

        backdate("hotels", "id", hotelA.getId());
        assertStatus(200, put("/api/v1/hotels", managerA, Map.of("id", hotelA.getId(), "name", uname("U5H"), "address", "a",
                "latitude", "1", "longitude", "2", "image", "https://e.com/i.jpg", "wardId", "00004")));
        assertCreatedKeptUpdatedBumped("hotels", "id", hotelA.getId(), managerA.getEmail());

        backdate("users", "id", customer.getId());
        assertStatus(200, put("/api/v1/users/me/oauth", customer, Map.of("id", customer.getId(), "fullName", "New",
                "username", customer.getUserName(), "email", customer.getEmail(), "phone", "0911111111")));
        assertCreatedKeptUpdatedBumped("users", "id", customer.getId(), customer.getEmail());
    }

    // ------------------------------------------------------------------ CM-06

    @Test
    void CM_06_concurrentCreateSameName_onlyOneSucceeds() throws Exception {
        // amenities: UNIQUE(name, scope); room_types: UNIQUE(name, hotel_id)
        String amenityName = uname("Race");
        List<Callable<?>> amenityTasks = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            amenityTasks.add(() -> post("/api/v1/amenity", admin, Map.of("name", amenityName, "icon", "i", "scope", "ROOM")).status());
        }
        List<Object> a = race(amenityTasks);
        assertEquals(1, a.stream().filter(s -> Integer.valueOf(201).equals(s)).count(), "amenity results: " + a);
        assertEquals(1, count("SELECT COUNT(*) FROM amenities WHERE name = ? AND scope = 'ROOM'", amenityName));

        String typeName = uname("RaceType");
        List<Callable<?>> typeTasks = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            typeTasks.add(() -> post("/api/manager/room-types", managerA, Map.of("name", typeName, "price", 1000, "capacity", 2)).status());
        }
        List<Object> t = race(typeTasks);
        assertEquals(1, t.stream().filter(s -> Integer.valueOf(201).equals(s)).count(), "room type results: " + t);
        assertEquals(1, count("SELECT COUNT(*) FROM room_types WHERE name = ? AND hotel_id = ?", typeName, hotelA.getId()));
    }
}
