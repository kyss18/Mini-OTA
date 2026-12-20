package com.Mini_OTA.rebuild.services.Discount;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.domain.Discounts;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Permission;
import com.Mini_OTA.rebuild.domain.Role;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.User;
import com.Mini_OTA.rebuild.repository.DiscountRepository;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.PermissionsRepository;
import com.Mini_OTA.rebuild.repository.RoleRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import com.Mini_OTA.rebuild.repository.UserRepository;
import com.Mini_OTA.rebuild.util.DiscountPricing;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

// Shared fixture for docs/modules/Discount/DiscountTest.md.
//
// Runs on the REAL MySQL (application.properties / .env) through MockMvc with
// real JWTs (JwtUtils.createAccessToken), so the security filter chain,
// @PreAuthorize, Global_exception and FormatResponse all run. No
// @Transactional: every request commits, everything created is deleted in
// @AfterEach (and leftovers of crashed runs in @BeforeEach).
//
// Fresh per test:
//   Hotel A: A1 (1,000,000/night), A2 (500,000/night)   Hotel B: B1 (1,000,000/night)
//   admin   (hotel 0, all DISCOUNT_*)        ownerA (hotel A, all DISCOUNT_*)
//   staffB  (hotel B, all DISCOUNT_*)        customer (no hotel; BOOKING_READ_OWN, WISHLIST_*)
//   noRead / noCreate / noUpdate / noDelete (hotel A, all DISCOUNT_* but one)
//   D = today(Asia/Ho_Chi_Minh) + 30
// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
@AutoConfigureMockMvc
abstract class DiscountFixture {
    static final String PREFIX = "DSCIT_";
    static final String EMAIL_PREFIX = "dscit.";
    static final List<String> ALL_DISCOUNT = List.of("DISCOUNT_READ", "DISCOUNT_CREATE", "DISCOUNT_UPDATE", "DISCOUNT_DELETE");

    static final ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    @Autowired protected MockMvc mockMvc;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected JwtUtils jwtUtils;
    @Autowired protected HotelRepository hotelRepository;
    @Autowired protected RoomRepository roomRepository;
    @Autowired protected RoomTypeRepository roomTypeRepository;
    @Autowired protected DiscountRepository discountRepository;
    @Autowired protected UserRepository userRepository;
    @Autowired protected RoleRepository roleRepository;
    @Autowired protected PermissionsRepository permissionsRepository;
    @Autowired protected PasswordEncoder passwordEncoder;
    @Autowired protected PlatformTransactionManager transactionManager;

    protected String tag;
    protected LocalDate D;
    protected Hotel hotelA, hotelB;
    protected Room a1, a2, b1;
    protected User admin, ownerA, staffB, customer, noRead, noCreate, noUpdate, noDelete;

    protected final List<Long> hotelIds = new ArrayList<>();
    protected final List<Long> roleIds = new ArrayList<>();
    protected final List<Long> userIds = new ArrayList<>();
    private int seq;

    @BeforeEach
    void buildDiscountFixture() {
        tag = UUID.randomUUID().toString().substring(0, 8);
        seq = 0;
        D = DiscountPricing.today().plusDays(30);
        purgeLeftovers();

        hotelA = newHotel("A");
        hotelB = newHotel("B");
        a1 = newRoom(hotelA, "A1", "1000000");
        a2 = newRoom(hotelA, "A2", "500000");
        b1 = newRoom(hotelB, "B1", "1000000");

        Hotel system = hotelRepository.findById(0L).orElseThrow(() -> new IllegalStateException("hotel 0 not seeded"));
        Role all = newRole("ALL", ALL_DISCOUNT.toArray(new String[0]));
        Role cust = newRole("CUSTOMER", "BOOKING_READ_OWN", "WISHLIST_READ", "WISHLIST_CREATE");
        admin = newUser(all, system);
        ownerA = newUser(all, hotelA);
        staffB = newUser(all, hotelB);
        customer = newUser(cust, null);
        noRead = newUser(newRole("NO_READ", without("DISCOUNT_READ")), hotelA);
        noCreate = newUser(newRole("NO_CREATE", without("DISCOUNT_CREATE")), hotelA);
        noUpdate = newUser(newRole("NO_UPDATE", without("DISCOUNT_UPDATE")), hotelA);
        noDelete = newUser(newRole("NO_DELETE", without("DISCOUNT_DELETE")), hotelA);
    }

    @AfterEach
    void dropDiscountFixture() {
        SecurityContextHolder.clearContext();
        purge(hotelIds, userIds, roleIds);
        hotelIds.clear();
        userIds.clear();
        roleIds.clear();
    }

    private static String[] without(String perm) {
        return ALL_DISCOUNT.stream().filter(p -> !p.equals(perm)).toArray(String[]::new);
    }

    // ------------------------------------------------------------------ cleanup

    private void purgeLeftovers() {
        List<Long> hotels = jdbc.queryForList("SELECT id FROM hotels WHERE name LIKE 'DSCIT\\_%'", Long.class);
        List<Long> users = jdbc.queryForList("SELECT id FROM users WHERE email LIKE 'dscit.%'", Long.class);
        List<Long> roles = jdbc.queryForList("SELECT roleid FROM roles WHERE role_name LIKE 'DSCIT\\_%'", Long.class);
        if (!hotels.isEmpty() || !users.isEmpty() || !roles.isEmpty()) {
            purge(hotels, users, roles);
        }
    }

    protected void purge(List<Long> hotels, List<Long> users, List<Long> roles) {
        new TransactionTemplate(transactionManager).executeWithoutResult(s -> {
            List<Long> rooms = hotels.isEmpty() ? List.of()
                    : jdbc.queryForList("SELECT id FROM rooms WHERE hotel_id IN (" + in(hotels) + ")", Long.class);
            Set<Long> bookings = new HashSet<>();
            if (!rooms.isEmpty()) {
                bookings.addAll(jdbc.queryForList(
                        "SELECT DISTINCT booking_id FROM booking_rooms WHERE room_id IN (" + in(rooms) + ")", Long.class));
            }
            if (!users.isEmpty()) {
                bookings.addAll(jdbc.queryForList("SELECT id FROM bookings WHERE userid IN (" + in(users) + ")", Long.class));
            }
            if (!bookings.isEmpty()) {
                String b = in(bookings);
                jdbc.update("DELETE FROM booking_room_discounts WHERE booking_room_id IN "
                        + "(SELECT id FROM booking_rooms WHERE booking_id IN (" + b + "))");
                jdbc.update("DELETE FROM booking_room_nights WHERE booking_room_id IN "
                        + "(SELECT id FROM booking_rooms WHERE booking_id IN (" + b + "))");
                jdbc.update("DELETE FROM booking_rooms WHERE booking_id IN (" + b + ")");
                jdbc.update("DELETE FROM bookings WHERE id IN (" + b + ")");
            }
            if (!hotels.isEmpty()) {
                List<Long> discounts = jdbc.queryForList(
                        "SELECT discountid FROM discounts WHERE hotel_id IN (" + in(hotels) + ")", Long.class);
                if (!discounts.isEmpty()) {
                    String d = in(discounts);
                    jdbc.update("UPDATE booking_room_discounts SET discount_id = NULL WHERE discount_id IN (" + d + ")");
                    jdbc.update("UPDATE booking_rooms SET discount_id = NULL WHERE discount_id IN (" + d + ")");
                    jdbc.update("DELETE FROM discount_rooms WHERE discount_id IN (" + d + ")");
                    jdbc.update("DELETE FROM discounts WHERE discountid IN (" + d + ")");
                }
            }
            if (!rooms.isEmpty()) {
                jdbc.update("DELETE FROM discount_rooms WHERE room_id IN (" + in(rooms) + ")");
                jdbc.update("DELETE FROM wishlists WHERE room_id IN (" + in(rooms) + ")");
            }
            if (!users.isEmpty()) {
                jdbc.update("DELETE FROM wishlists WHERE user_id IN (" + in(users) + ")");
                jdbc.update("DELETE FROM users WHERE id IN (" + in(users) + ")");
            }
            jdbc.update("DELETE FROM users WHERE email LIKE ?", EMAIL_PREFIX + (tag == null ? "" : tag) + "%");
            if (!roles.isEmpty()) {
                jdbc.update("DELETE FROM users WHERE role_id IN (" + in(roles) + ")");
                jdbc.update("DELETE FROM role_permissions WHERE roleid IN (" + in(roles) + ")");
                jdbc.update("DELETE FROM roles WHERE roleid IN (" + in(roles) + ")");
            }
            if (!rooms.isEmpty()) {
                jdbc.update("DELETE FROM room_images WHERE room_id IN (" + in(rooms) + ")");
                jdbc.update("DELETE FROM room_views WHERE room_id IN (" + in(rooms) + ")");
                jdbc.update("DELETE FROM rooms WHERE id IN (" + in(rooms) + ")");
            }
            if (!hotels.isEmpty()) {
                String h = in(hotels);
                jdbc.update("DELETE FROM room_type_amenities WHERE room_type_id IN (SELECT id FROM room_types WHERE hotel_id IN (" + h + "))");
                jdbc.update("DELETE FROM room_types WHERE hotel_id IN (" + h + ")");
                jdbc.update("DELETE FROM hotel_amenities WHERE hotel_id IN (" + h + ")");
                jdbc.update("DELETE FROM hotels WHERE id IN (" + h + ")");
            }
        });
    }

    static String in(Collection<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    // ------------------------------------------------------------------ builders

    protected Hotel newHotel(String label) {
        Hotel hotel = new Hotel();
        hotel.setName(PREFIX + tag + "_Hotel_" + label);
        hotel.setAddress("Discount IT " + label);
        hotel = hotelRepository.save(hotel);
        hotelIds.add(hotel.getId());
        return hotel;
    }

    // Mỗi phòng fixture có 1 RoomType riêng, cùng hotel; giá/đêm nằm ở Room.
    protected Room newRoom(Hotel hotel, String label, String price) {
        RoomType type = new RoomType();
        type.setName(PREFIX + tag + "_" + label);
        type.setCapacity(2);
        type.setThumbnail("https://example.com/dscit.jpg");
        type.setDescription("discount integration test room type");
        type.setAllowSmoking(false);
        type.setAllowPets(false);
        type.setCancellationPolicy(true);
        type.setHotel(hotel);
        type = roomTypeRepository.save(type);

        Room room = new Room();
        room.setRoomNumber(label);
        room.setRoomType(type);
        room.setHotel(hotel);
        room.setPrice(new BigDecimal(price));
        return roomRepository.save(room);
    }

    protected Role newRole(String name, String... permissionNames) {
        Map<String, Permission> byName = permissionsRepository.findAll().stream()
                .collect(Collectors.toMap(Permission::getPermissionName, p -> p, (x, y) -> x));
        Set<Permission> perms = new HashSet<>();
        for (String n : permissionNames) {
            Permission p = byName.get(n);
            if (p == null) throw new IllegalStateException("Permission not seeded: " + n);
            perms.add(p);
        }
        Role role = new Role();
        role.setRoleName(PREFIX + name + "_" + tag);
        role.setLevel(50);
        role.setActive(true);
        role.setIsDefault(false);
        role.setDescription("DiscountTest fixture");
        role.setPermissions(perms);
        Role saved = roleRepository.save(role);
        roleIds.add(saved.getId());
        return saved;
    }

    protected User newUser(Role role, Hotel hotel) {
        seq++;
        User user = new User();
        user.setEmail(EMAIL_PREFIX + tag + "." + seq + "@miniota.com");
        user.setFullName("Discount IT " + seq);
        user.setPhone("0900000000");
        user.setUserName("dscit_" + tag + "_" + seq);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setRoleEntity(role);
        user.setHotel(hotel);
        User saved = userRepository.save(user);
        userIds.add(saved.getId());
        return saved;
    }

    // Expired discounts can't go through POST (endDate in the past) -> insert directly.
    protected Discounts insertDiscount(Hotel hotel, String name, DiscountUnit unit, String value,
                                       LocalDate start, LocalDate end, boolean active, Room... rooms) {
        Discounts d = new Discounts();
        d.setHotel(hotel);
        d.setName(name);
        d.setDiscountUnit(unit);
        d.setDiscountValue(new BigDecimal(value));
        d.setStartDate(start);
        d.setEndDate(end);
        d.setActive(active);
        d.setRooms(new HashSet<>(Arrays.asList(rooms)));
        return discountRepository.save(d);
    }

    // ------------------------------------------------------------------ HTTP

    record Resp(int status, JsonNode body, String raw) {
        JsonNode data() {
            return body.get("data");
        }

        @Override
        public String toString() {
            return status + " " + raw;
        }
    }

    protected String bearer(User user) {
        return "Bearer " + jwtUtils.createAccessToken(user);
    }

    protected Resp send(HttpMethod method, String url, User as, Object body, Map<String, String> params) throws Exception {
        MockHttpServletRequestBuilder req = request(method, url).characterEncoding(StandardCharsets.UTF_8);
        if (as != null) {
            req.header("Authorization", bearer(as));
        }
        if (params != null) {
            params.forEach(req::param);
        }
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON)
                    .content(body instanceof String s ? s : JSON.writeValueAsString(body));
        }
        return perform(req);
    }

    protected Resp perform(MockHttpServletRequestBuilder req) throws Exception {
        MvcResult result = mockMvc.perform(req).andReturn();
        String raw = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode node = raw == null || raw.isBlank() ? JSON.nullNode() : JSON.readTree(raw);
        return new Resp(result.getResponse().getStatus(), node, raw);
    }

    protected Resp get(String url, User as) throws Exception {
        return send(HttpMethod.GET, url, as, null, null);
    }

    protected Resp get(String url, User as, Map<String, String> params) throws Exception {
        return send(HttpMethod.GET, url, as, null, params);
    }

    protected Resp post(String url, User as, Object body) throws Exception {
        return send(HttpMethod.POST, url, as, body, null);
    }

    protected Resp put(String url, User as, Object body) throws Exception {
        return send(HttpMethod.PUT, url, as, body, null);
    }

    protected Resp delete(String url, User as) throws Exception {
        return send(HttpMethod.DELETE, url, as, null, null);
    }

    // ------------------------------------------------------------------ discount API helpers

    protected String uname(String label) {
        return PREFIX + tag + " " + label;
    }

    // Body for POST/PUT. hotelId may be null (omitted).
    protected Map<String, Object> body(Long hotelId, String name, Object value, String unit,
                                       LocalDate start, LocalDate end, List<Long> roomIds, Boolean active) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (hotelId != null) m.put("hotelId", hotelId);
        m.put("name", name);
        m.put("discountValue", value);
        m.put("discountUnit", unit);
        m.put("startDate", start == null ? null : start.toString());
        m.put("endDate", end == null ? null : end.toString());
        m.put("roomIds", roomIds);
        m.put("active", active);
        return m;
    }

    protected Map<String, Object> percent(Hotel hotel, String label, int value, LocalDate start, LocalDate end, Room... rooms) {
        return body(hotel.getId(), uname(label), value, "PERCENT", start, end, ids(rooms), true);
    }

    protected Map<String, Object> fixed(Hotel hotel, String label, long value, LocalDate start, LocalDate end, Room... rooms) {
        return body(hotel.getId(), uname(label), value, "FIXED_AMOUNT", start, end, ids(rooms), true);
    }

    protected static List<Long> ids(Room... rooms) {
        return Arrays.stream(rooms).map(Room::getId).toList();
    }

    // POST as admin, expect 201, return the id.
    protected long create(Map<String, Object> body) throws Exception {
        return create(admin, body);
    }

    protected long create(User as, Map<String, Object> body) throws Exception {
        Resp r = post("/api/v1/discounts", as, body);
        assertEquals(201, r.status(), "create discount failed: " + r);
        return r.data().get("id").asLong();
    }

    protected Resp update(User as, long id, Map<String, Object> body) throws Exception {
        return put("/api/v1/discounts/" + id, as, body);
    }

    // ------------------------------------------------------------------ booking helpers

    // POST /bookings as `as` (null = guest). Expects 201 and returns data.
    protected JsonNode book(User as, LocalDate checkIn, LocalDate checkOut, Room... rooms) throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("roomIds", ids(rooms));
        m.put("checkIn", checkIn.toString());
        m.put("checkOut", checkOut.toString());
        if (as == null) {
            m.put("guestFullName", "Discount IT Guest");
            m.put("guestEmail", EMAIL_PREFIX + tag + ".guest@miniota.com");
            m.put("guestPhone", "0900000000");
        }
        MockHttpServletRequestBuilder req = request(HttpMethod.POST, "/api/v1/bookings")
                .characterEncoding(StandardCharsets.UTF_8)
                .header("Idempotency-Key", "dscit-" + UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .content(JSON.writeValueAsString(m));
        if (as != null) {
            req.header("Authorization", bearer(as));
        }
        Resp r = perform(req);
        assertEquals(201, r.status(), "create booking failed: " + r);
        return r.data();
    }

    protected JsonNode book(LocalDate checkIn, LocalDate checkOut, Room... rooms) throws Exception {
        return book(customer, checkIn, checkOut, rooms);
    }

    protected JsonNode lookup(long bookingId) throws Exception {
        Resp r = get("/api/v1/bookings/lookup", null,
                Map.of("id", String.valueOf(bookingId), "email", customer.getEmail()));
        assertEquals(200, r.status(), "lookup failed: " + r);
        return r.data();
    }

    // ------------------------------------------------------------------ payment helpers

    // POST /payment/create-payment-intent as the booking owner (customer).
    protected Resp createPayment(long bookingId, String provider) throws Exception {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("bookingId", bookingId);
        m.put("paymentProvider", provider);
        return post("/api/v1/payment/create-payment-intent", customer, m);
    }

    record StripeCall(Resp response, com.stripe.param.PaymentIntentCreateParams params) {
    }

    // Stripe SDK is mocked at the narrowest point the gateway uses: the static
    // PaymentIntent.create(params, options). Returns the params the gateway sent.
    protected StripeCall createStripePayment(long bookingId) throws Exception {
        com.stripe.model.PaymentIntent intent = new com.stripe.model.PaymentIntent();
        intent.setId("pi_dscit_" + UUID.randomUUID().toString().replace("-", ""));
        intent.setStatus("requires_payment_method");
        intent.setClientSecret("secret_dscit");
        try (org.mockito.MockedStatic<com.stripe.model.PaymentIntent> mocked =
                     org.mockito.Mockito.mockStatic(com.stripe.model.PaymentIntent.class)) {
            mocked.when(() -> com.stripe.model.PaymentIntent.create(
                    org.mockito.ArgumentMatchers.any(com.stripe.param.PaymentIntentCreateParams.class),
                    org.mockito.ArgumentMatchers.any(com.stripe.net.RequestOptions.class))).thenReturn(intent);
            Resp r = createPayment(bookingId, "STRIPE");
            org.mockito.ArgumentCaptor<com.stripe.param.PaymentIntentCreateParams> captor =
                    org.mockito.ArgumentCaptor.forClass(com.stripe.param.PaymentIntentCreateParams.class);
            mocked.verify(() -> com.stripe.model.PaymentIntent.create(captor.capture(),
                    org.mockito.ArgumentMatchers.any(com.stripe.net.RequestOptions.class)));
            return new StripeCall(r, captor.getValue());
        }
    }

    // Stripe: PaymentIntent.amount must equal payableAmount in VND, currency vnd.
    protected void assertStripeAmount(long bookingId, long expectedVnd) throws Exception {
        StripeCall call = createStripePayment(bookingId);
        assertEquals(200, call.response().status(), call.response().toString());
        assertEquals("vnd", call.params().getCurrency());
        assertEquals(Long.valueOf(expectedVnd), call.params().getAmount(),
                "PaymentIntent.amount must be payableAmount in VND");
    }

    // SePay: provider SEPAY, response amount and QR amount = expected.
    protected void assertSePayAmount(long bookingId, String expected) throws Exception {
        Resp r = createPayment(bookingId, "SEPAY");
        assertEquals(200, r.status(), r.toString());
        JsonNode d = r.data();
        assertEquals("SEPAY", d.get("paymentProvider").asText(), r.raw());
        assertMoney(expected, d.get("amount"), "SePay amount");
        String qr = d.get("qrImageUrl").asText();
        assertTrue(qr.contains("amount=" + new BigDecimal(expected).toBigIntegerExact() + "&")
                || qr.endsWith("amount=" + new BigDecimal(expected).toBigIntegerExact()), "QR amount wrong: " + qr);
    }

    // ------------------------------------------------------------------ assertions

    static BigDecimal money(JsonNode node) {
        assertNotNull(node, "money field missing");
        assertFalse(node.isNull(), "money field is null");
        return new BigDecimal(node.asText());
    }

    static void assertMoney(String expected, JsonNode node, String what) {
        BigDecimal actual = money(node);
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                what + ": expected " + expected + " but was " + actual.toPlainString());
    }

    static void assertMoney(String expected, BigDecimal actual, String what) {
        assertNotNull(actual, what + " is null");
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                what + ": expected " + expected + " but was " + actual.toPlainString());
    }

    // subtotal / discount / payable on a booking response.
    static void assertTotals(JsonNode booking, String subtotal, String discount, String payable) {
        assertAll("booking totals " + booking,
                () -> assertMoney(subtotal, booking.get("subtotalAmount"), "subtotalAmount"),
                () -> assertMoney(discount, booking.get("discountAmount"), "discountAmount"),
                () -> assertMoney(payable, booking.get("payableAmount"), "payableAmount"));
    }

    static JsonNode roomLine(JsonNode booking, Room room) {
        for (JsonNode r : booking.get("rooms")) {
            if (r.get("roomId").asLong() == room.getId()) {
                return r;
            }
        }
        fail("room " + room.getId() + " not in booking " + booking);
        return null;
    }

    static JsonNode appliedLine(JsonNode roomLine, long discountId) {
        for (JsonNode d : roomLine.get("discounts")) {
            if (d.get("discountId").asLong() == discountId) {
                return d;
            }
        }
        fail("discount " + discountId + " not applied in " + roomLine);
        return null;
    }

    static void assertApplied(JsonNode roomLine, long discountId, String name, String value, String unit,
                              int nights, String amount) {
        JsonNode d = appliedLine(roomLine, discountId);
        assertAll("applied discount " + d,
                () -> assertEquals(name, d.get("name").asText()),
                () -> assertMoney(value, d.get("discountValue"), "discountValue"),
                () -> assertEquals(unit, d.get("discountUnit").asText()),
                () -> assertEquals(nights, d.get("nights").asInt()),
                () -> assertMoney(amount, d.get("amount"), "amount"));
    }

    // ------------------------------------------------------------------ DB state (committed)

    // Full persisted state of a discount, for "unchanged" assertions.
    protected String dbState(long discountId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT hotel_id, name, discount_value, discount_unit, start_date, end_date, active, updated_at "
                        + "FROM discounts WHERE discountid = ?", discountId);
        if (rows.isEmpty()) {
            return "<deleted>";
        }
        List<Long> rooms = jdbc.queryForList(
                "SELECT room_id FROM discount_rooms WHERE discount_id = ? ORDER BY room_id", Long.class, discountId);
        return new TreeMap<>(rows.get(0)) + " rooms=" + rooms;
    }

    protected boolean discountExists(long id) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM discounts WHERE discountid = ?", Long.class, id) == 1L;
    }

    protected long countDiscounts(Hotel hotel) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM discounts WHERE hotel_id = ?", Long.class, hotel.getId());
    }

    protected long countAllFixtureDiscounts() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM discounts WHERE hotel_id IN (" + in(hotelIds) + ")", Long.class);
    }

    protected String bookingState(long bookingId) {
        Map<String, Object> b = jdbc.queryForMap(
                "SELECT amount, subtotal_amount, discount_amount, payable_amount, payment_status FROM bookings WHERE id = ?",
                bookingId);
        List<Map<String, Object>> lines = jdbc.queryForList(
                "SELECT brd.original_discount_id, brd.name, brd.discount_value, brd.discount_unit, brd.nights, brd.amount "
                        + "FROM booking_room_discounts brd JOIN booking_rooms br ON br.id = brd.booking_room_id "
                        + "WHERE br.booking_id = ? ORDER BY brd.id", bookingId);
        return new TreeMap<>(b) + " lines=" + lines;
    }

    protected static void assertErrorArrayContains(Resp r, String message) {
        assertEquals(400, r.status(), "expected 400: " + r);
        assertEquals(400, r.body().get("statuscode").asInt(), r.toString());
        JsonNode error = r.body().get("error");
        assertNotNull(error, "no error field: " + r);
        assertTrue(error.isArray(), "error must be an array: " + r);
        List<String> messages = new ArrayList<>();
        error.forEach(e -> messages.add(e.asText()));
        assertTrue(messages.contains(message), "expected error '" + message + "' in " + messages);
    }

    protected static List<Long> idList(JsonNode array) {
        List<Long> out = new ArrayList<>();
        array.forEach(n -> out.add(n.isObject() ? n.get("id").asLong() : n.asLong()));
        return out;
    }
}
