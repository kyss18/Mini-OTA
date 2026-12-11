package com.Mini_OTA.rebuild.services.Room;

import org.junit.jupiter.api.Tag;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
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
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

// Fixture chung cho test API Hotel / RoomType / Room / Amenity
// (docs/modules/Room/RemakeRelationshipApi.md, RemakeRelationShipTest.md mục 5-6).
//
// Chạy trên MySQL THẬT qua MockMvc với JWT thật (JwtUtils.createAccessToken) —
// filter security, @PreAuthorize, Global_exception, FormatResponse đều chạy.
// Không @Transactional: mỗi request commit thật, @AfterEach xoá sạch mọi thứ
// fixture tạo (và @BeforeEach dọn rác của lần chạy bị crash), theo prefix RMIT_.
//
// Mỗi test có sẵn:
//   hotelA, hotelB
//   managerA (hotel A), managerB (hotel B): quyền ROOM_* + ROOM_TYPE_* + HOTEL_UPDATE_OWN
//   admin (hotel 0 "Hệ thống"): AMENITY_*, VIEW_CREATE/DELETE, HOTEL_DELETE_ALL + quyền manager
//   noHotel: quyền manager nhưng không thuộc hotel nào
//   readOnlyA (hotel A): chỉ ROOM_READ + ROOM_TYPE_READ
//   customer (không hotel): WISHLIST_*, BOOKING_READ_OWN, REVIEW_READ
//   amenities: roomWifi, roomMinibar (ROOM), hotelPool, hotelParking (HOTEL)
//   views: seaView, cityView, gardenView
// Boots the whole app (MySQL, Redis, env secrets) — skipped in CI (-PunitOnly).
@Tag("mysql")
@SpringBootTest
@AutoConfigureMockMvc
abstract class RoomFixture {
    static final String PREFIX = "RMIT_";
    static final String EMAIL_PREFIX = "rmit.";
    static final List<String> MANAGER_PERMS = List.of(
            "ROOM_CREATE", "ROOM_READ", "ROOM_UPDATE_OWN", "ROOM_DELETE_OWN",
            "ROOM_TYPE_CREATE", "ROOM_TYPE_READ", "ROOM_TYPE_UPDATE", "ROOM_TYPE_DELETE",
            "HOTEL_UPDATE_OWN");
    static final List<String> ADMIN_EXTRA = List.of(
            "AMENITY_CREATE", "AMENITY_READ", "AMENITY_UPDATE", "AMENITY_DELETE",
            "VIEW_CREATE", "VIEW_DELETE", "HOTEL_DELETE_ALL");

    static final ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    @Autowired protected MockMvc mockMvc;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected JwtUtils jwtUtils;
    @Autowired protected HotelRepository hotelRepository;
    @Autowired protected RoomRepository roomRepository;
    @Autowired protected RoomTypeRepository roomTypeRepository;
    @Autowired protected AmenityRepository amenityRepository;
    @Autowired protected ViewRepository viewRepository;
    @Autowired protected BookingRepository bookingRepository;
    @Autowired protected UserRepository userRepository;
    @Autowired protected RoleRepository roleRepository;
    @Autowired protected PermissionsRepository permissionsRepository;
    @Autowired protected PasswordEncoder passwordEncoder;
    @Autowired protected PlatformTransactionManager transactionManager;

    protected String tag;
    protected Hotel hotelA, hotelB;
    protected User managerA, managerB, admin, noHotel, readOnlyA, customer;
    protected Amenities roomWifi, roomMinibar, hotelPool, hotelParking;
    protected View seaView, cityView, gardenView;

    protected final List<Long> hotelIds = new ArrayList<>();
    protected final List<Long> roleIds = new ArrayList<>();
    protected final List<Long> userIds = new ArrayList<>();
    private int seq;

    @BeforeEach
    void buildRoomFixture() {
        tag = UUID.randomUUID().toString().substring(0, 8);
        seq = 0;
        purgeLeftovers();

        hotelA = newHotel("A");
        hotelB = newHotel("B");

        Role manager = newRole("MANAGER", MANAGER_PERMS);
        List<String> adminPerms = new ArrayList<>(MANAGER_PERMS);
        adminPerms.addAll(ADMIN_EXTRA);
        Role adminRole = newRole("ADMIN", adminPerms);
        Role readOnly = newRole("READONLY", List.of("ROOM_READ", "ROOM_TYPE_READ"));
        Hotel system = hotelRepository.findById(0L).orElseThrow(() -> new IllegalStateException("hotel 0 not seeded"));

        managerA = newUser(manager, hotelA);
        managerB = newUser(manager, hotelB);
        admin = newUser(adminRole, system);
        noHotel = newUser(manager, null);
        readOnlyA = newUser(readOnly, hotelA);
        customer = newUser(newRole("CUSTOMER", List.of("WISHLIST_CREATE", "WISHLIST_READ", "WISHLIST_DELETE",
                "BOOKING_READ_OWN", "REVIEW_READ")), null);

        roomWifi = newAmenity("Wifi", AmenityScope.ROOM);
        roomMinibar = newAmenity("Minibar", AmenityScope.ROOM);
        hotelPool = newAmenity("Pool", AmenityScope.HOTEL);
        hotelParking = newAmenity("Parking", AmenityScope.HOTEL);

        seaView = newView("Sea");
        cityView = newView("City");
        gardenView = newView("Garden");
    }

    @AfterEach
    void dropRoomFixture() {
        SecurityContextHolder.clearContext();
        purge(hotelIds, userIds, roleIds);
        hotelIds.clear();
        userIds.clear();
        roleIds.clear();
    }

    // ------------------------------------------------------------------ cleanup

    private void purgeLeftovers() {
        List<Long> hotels = jdbc.queryForList("SELECT id FROM hotels WHERE name LIKE 'RMIT\\_%'", Long.class);
        List<Long> users = jdbc.queryForList("SELECT id FROM users WHERE email LIKE 'rmit.%'", Long.class);
        List<Long> roles = jdbc.queryForList("SELECT roleid FROM roles WHERE role_name LIKE 'RMIT\\_%'", Long.class);
        purge(hotels, users, roles);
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
            if (!rooms.isEmpty()) {
                String r = in(rooms);
                jdbc.update("DELETE FROM discount_rooms WHERE room_id IN (" + r + ")");
                jdbc.update("DELETE FROM wishlists WHERE room_id IN (" + r + ")");
                jdbc.update("DELETE FROM reviews WHERE room_id IN (" + r + ")");
                jdbc.update("DELETE FROM room_images WHERE room_id IN (" + r + ")");
                jdbc.update("DELETE FROM room_views WHERE room_id IN (" + r + ")");
                jdbc.update("DELETE FROM rooms WHERE id IN (" + r + ")");
            }
            if (!users.isEmpty()) {
                jdbc.update("DELETE FROM wishlists WHERE user_id IN (" + in(users) + ")");
                jdbc.update("DELETE FROM reviews WHERE user_id IN (" + in(users) + ")");
                jdbc.update("DELETE FROM users WHERE id IN (" + in(users) + ")");
            }
            jdbc.update("DELETE FROM users WHERE email LIKE ?", EMAIL_PREFIX + "%");
            if (!roles.isEmpty()) {
                jdbc.update("DELETE FROM role_permissions WHERE roleid IN (" + in(roles) + ")");
                jdbc.update("DELETE FROM roles WHERE roleid IN (" + in(roles) + ")");
            }
            if (!hotels.isEmpty()) {
                String h = in(hotels);
                jdbc.update("DELETE FROM discounts WHERE hotel_id IN (" + h + ")");
                jdbc.update("DELETE FROM reviews WHERE hotel_id IN (" + h + ")");
                jdbc.update("DELETE FROM room_type_amenities WHERE room_type_id IN (SELECT id FROM room_types WHERE hotel_id IN (" + h + "))");
                jdbc.update("DELETE FROM room_types WHERE hotel_id IN (" + h + ")");
                jdbc.update("DELETE FROM hotel_amenities WHERE hotel_id IN (" + h + ")");
                jdbc.update("DELETE FROM hotels WHERE id IN (" + h + ")");
            }
            // Tiện nghi / view của fixture (tên có prefix) — gỡ liên kết còn sót rồi xoá.
            jdbc.update("DELETE FROM room_type_amenities WHERE amenity_id IN (SELECT id FROM amenities WHERE name LIKE 'RMIT\\_%')");
            jdbc.update("DELETE FROM hotel_amenities WHERE amenity_id IN (SELECT id FROM amenities WHERE name LIKE 'RMIT\\_%')");
            jdbc.update("DELETE FROM amenities WHERE name LIKE 'RMIT\\_%'");
            jdbc.update("DELETE FROM room_views WHERE view_id IN (SELECT id FROM views WHERE name LIKE 'RMIT\\_%')");
            jdbc.update("DELETE FROM views WHERE name LIKE 'RMIT\\_%'");
        });
    }

    static String in(Collection<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    // ------------------------------------------------------------------ builders

    protected String uname(String label) {
        return PREFIX + tag + "_" + label;
    }

    protected Hotel newHotel(String label) {
        Hotel hotel = new Hotel();
        hotel.setName(PREFIX + tag + "_Hotel_" + label);
        hotel.setAddress("Room IT " + label);
        hotel = hotelRepository.save(hotel);
        hotelIds.add(hotel.getId());
        return hotel;
    }

    protected Role newRole(String name, Collection<String> permissionNames) {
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
        role.setDescription("RoomTest fixture");
        role.setPermissions(perms);
        Role saved = roleRepository.save(role);
        roleIds.add(saved.getId());
        return saved;
    }

    protected User newUser(Role role, Hotel hotel) {
        seq++;
        User user = new User();
        user.setEmail(EMAIL_PREFIX + tag + "." + seq + "@miniota.com");
        user.setFullName("Room IT " + seq);
        user.setPhone("0900000000");
        user.setUserName("rmit_" + tag + "_" + seq);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setRoleEntity(role);
        user.setHotel(hotel);
        User saved = userRepository.save(user);
        userIds.add(saved.getId());
        return saved;
    }

    protected Amenities newAmenity(String label, AmenityScope scope) {
        Amenities a = new Amenities();
        a.setName(uname(label));
        a.setIcon("icon-" + label.toLowerCase(Locale.ROOT));
        a.setScope(scope);
        return amenityRepository.save(a);
    }

    protected View newView(String label) {
        View v = new View();
        v.setName(uname(label));
        v.setIcon("icon-" + label.toLowerCase(Locale.ROOT));
        return viewRepository.save(v);
    }

    // Giá/đêm mặc định cho phòng tạo bằng newRoom, theo id loại phòng.
    private final Map<Long, BigDecimal> roomPriceByType = new HashMap<>();

    // RoomType thẳng qua repository (không qua API) — dùng để dựng dữ liệu.
    // roomPrice: giá/đêm gán cho mọi phòng tạo sau đó bằng newRoom(type, ...)
    // (giá nằm ở Room, RoomType không có giá).
    protected RoomType newType(Hotel hotel, String label, String roomPrice, Amenities... amenities) {
        RoomType type = new RoomType();
        type.setName(uname(label));
        type.setCapacity(2);
        type.setHotel(hotel);
        type.setAmenities(new HashSet<>(Arrays.asList(amenities)));
        type = roomTypeRepository.save(type);
        roomPriceByType.put(type.getId(), new BigDecimal(roomPrice));
        return type;
    }

    protected Room newRoom(RoomType type, String number, RoomStatus status, View... views) {
        Room room = new Room();
        room.setRoomNumber(number);
        room.setRoomType(type);
        room.setHotel(type.getHotel());
        room.setStatus(status);
        room.setViews(new HashSet<>(Arrays.asList(views)));
        room.setPrice(roomPriceByType.getOrDefault(type.getId(), new BigDecimal("1000000")));
        return roomRepository.save(room);
    }

    protected Room newRoom(RoomType type, String number, View... views) {
        return newRoom(type, number, RoomStatus.AVAILABLE, views);
    }

    // Booking (khách vãng lai) giữ 1 phòng trong [checkIn, checkOut).
    protected Booking newBooking(Room room, LocalDate checkIn, LocalDate checkOut, PaymentStatus status) {
        Booking booking = new Booking();
        booking.setCheckIn(checkIn);
        booking.setCheckOut(checkOut);
        booking.setAmount(new BigDecimal("1000000"));
        booking.setBookingDate(LocalDateTime.now());
        booking.setExpirationTime(LocalDateTime.now().plusHours(1));
        booking.setPaymentStatus(status);
        booking.setGuestFullName("Room IT Guest");
        booking.setGuestEmail(EMAIL_PREFIX + tag + ".guest@miniota.com");
        booking.setGuestPhone("0900000000");

        BookingRoom bookingRoom = new BookingRoom();
        bookingRoom.setBooking(booking);
        bookingRoom.setRoom(room);
        bookingRoom.setPricePerNight(new BigDecimal("1000000"));
        booking.setBookingRooms(new ArrayList<>(List.of(bookingRoom)));
        return bookingRepository.save(booking);
    }

    // ------------------------------------------------------------------ request bodies

    protected Map<String, Object> typeBody(String label, Object capacity) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", label == null ? null : uname(label));
        m.put("capacity", capacity);
        return m;
    }

    // Giá mặc định 1.000.000 — giá/đêm nằm ở Room (bắt buộc).
    protected Map<String, Object> roomBody(String number, Long roomTypeId) {
        return roomBody(number, roomTypeId, 1000000);
    }

    protected Map<String, Object> roomBody(String number, Long roomTypeId, Object price) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("roomNumber", number);
        m.put("roomTypeId", roomTypeId);
        m.put("price", price);
        return m;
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

    protected Resp patch(String url, User as, Object body) throws Exception {
        return send(HttpMethod.PATCH, url, as, body, null);
    }

    protected Resp delete(String url, User as) throws Exception {
        return send(HttpMethod.DELETE, url, as, null, null);
    }

    // POST /api/manager/room-types, kỳ vọng 201, trả data.
    protected JsonNode createType(User as, Map<String, Object> body) throws Exception {
        Resp r = post("/api/manager/room-types", as, body);
        assertEquals(201, r.status(), "create room type failed: " + r);
        return r.data();
    }

    protected JsonNode createRoom(User as, Map<String, Object> body) throws Exception {
        Resp r = post("/api/manager/rooms", as, body);
        assertEquals(201, r.status(), "create room failed: " + r);
        return r.data();
    }

    // ------------------------------------------------------------------ assertions

    // Lỗi trả về (string hoặc mảng string) -> danh sách message.
    static List<String> errors(Resp r) {
        JsonNode error = r.body().get("error");
        List<String> out = new ArrayList<>();
        if (error == null || error.isNull()) {
            return out;
        }
        if (error.isArray()) {
            error.forEach(e -> out.add(e.asText()));
        } else {
            out.add(error.asText());
        }
        return out;
    }

    static void assertStatus(int expected, Resp r) {
        assertEquals(expected, r.status(), "unexpected status: " + r);
    }

    // 400 có đúng message (chứa chuỗi) trong danh sách lỗi.
    static void assertBadRequest(Resp r, String messagePart) {
        assertEquals(400, r.status(), "expected 400: " + r);
        List<String> errs = errors(r);
        assertTrue(errs.stream().anyMatch(e -> e.contains(messagePart)),
                "expected an error containing '" + messagePart + "' in " + errs);
    }

    static void assertMoney(String expected, JsonNode node, String what) {
        assertNotNull(node, what + " missing");
        assertFalse(node.isNull(), what + " is null");
        assertEquals(0, new BigDecimal(expected).compareTo(new BigDecimal(node.asText())),
                what + ": expected " + expected + " but was " + node.asText());
    }

    static List<Long> ids(JsonNode array) {
        List<Long> out = new ArrayList<>();
        array.forEach(n -> out.add(n.isObject() ? n.get("id").asLong() : n.asLong()));
        return out;
    }

    protected long count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    protected BigDecimal averagePrice(Hotel hotel) {
        return jdbc.queryForObject("SELECT average_price FROM hotels WHERE id = ?", BigDecimal.class, hotel.getId());
    }
}
