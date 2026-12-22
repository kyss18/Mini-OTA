package com.Mini_OTA.rebuild.services.Crud;

import com.Mini_OTA.rebuild.cache.AuthCacheService;
import com.Mini_OTA.rebuild.domain.*;
import com.Mini_OTA.rebuild.repository.*;
import com.Mini_OTA.rebuild.search.repository.HotelSearchRepository;
import com.Mini_OTA.rebuild.service.MediaService;
import com.Mini_OTA.rebuild.service.RoomCalendarService;
import com.Mini_OTA.rebuild.util.JwtUtils;
import com.Mini_OTA.rebuild.util.constant.AmenityScope;
import com.Mini_OTA.rebuild.util.constant.DiscountUnit;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

// Shared fixture for docs/modules/Refactor/CrudServicesTest.md (9 CRUD services + CM-*).
//
// Real MySQL (application.properties / .env) + Redis, MockMvc with real JWTs
// (JwtUtils.createAccessToken): security filter chain, @PreAuthorize,
// Global_exception and FormatResponse all run. No @Transactional: every request
// commits; everything this fixture (or the API under test) creates carries the
// CRUDIT_ / crudit. prefix and is purged before and after each test.
//
// External systems are mocked and verified:
//   - Elasticsearch: HotelSearchRepository (+ the startup ES check)
//   - media / R2 storage: MediaService
//   - auth cache (Redis): AuthCacheService is a SPY (real behaviour, calls verifiable)
//
// Per test:
//   hotelA, hotelB, system (id 0)
//   managerA (hotel A), managerB (hotel B): MANAGER perms (rooms, room types, own hotel, discounts, reviews)
//   admin (hotel 0, level 2): every permission
//   customer (no hotel, level 50): reviews, wishlist, own profile
@Tag("mysql")
@SpringBootTest
@AutoConfigureMockMvc
public abstract class CrudFixture {
    static final String PREFIX = "CRUDIT_";
    static final String EMAIL_PREFIX = "crudit.";
    static final List<String> MANAGER_PERMS = List.of(
            "ROOM_CREATE", "ROOM_READ", "ROOM_UPDATE_OWN", "ROOM_DELETE_OWN",
            "ROOM_TYPE_CREATE", "ROOM_TYPE_READ", "ROOM_TYPE_UPDATE", "ROOM_TYPE_DELETE",
            "HOTEL_UPDATE_OWN", "HOTEL_DELETE_OWN",
            "DISCOUNT_READ", "DISCOUNT_CREATE", "DISCOUNT_UPDATE", "DISCOUNT_DELETE",
            "REVIEW_CREATE", "REVIEW_READ", "REVIEW_UPDATE", "REVIEW_DELETE",
            "USER_READ_OWN", "USER_UPDATE_OWN");
    static final List<String> CUSTOMER_PERMS = List.of(
            "WISHLIST_CREATE", "WISHLIST_READ", "WISHLIST_DELETE",
            "REVIEW_CREATE", "REVIEW_READ", "REVIEW_UPDATE", "REVIEW_DELETE",
            "USER_READ_OWN", "USER_UPDATE_OWN", "BOOKING_READ_OWN");

    static final ObjectMapper JSON = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    // ---- external systems ----
    @MockitoBean
    protected HotelSearchRepository hotelSearchRepository;
    @MockitoBean(name = "checkElasticsearch")
    protected CommandLineRunner checkElasticsearch;
    @MockitoBean
    protected MediaService mediaService;
    @MockitoSpyBean
    protected AuthCacheService authCacheService;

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
    @Autowired protected DiscountRepository discountRepository;
    @Autowired protected ReviewRepository reviewRepository;
    @Autowired protected WishlistRepository wishlistRepository;
    @Autowired protected RoomCalendarService roomCalendarService;
    @Autowired protected PasswordEncoder passwordEncoder;
    @Autowired protected PlatformTransactionManager transactionManager;

    protected String tag;
    protected Hotel hotelA, hotelB, system;
    protected Role managerRole, adminRole, customerRole;
    protected User managerA, managerB, admin, customer;
    private int seq;
    private final Map<Long, BigDecimal> roomPriceByType = new HashMap<>();

    @BeforeEach
    void buildCrudFixture() {
        tag = UUID.randomUUID().toString().substring(0, 8);
        seq = 0;
        SecurityContextHolder.clearContext();
        purgeAll();

        hotelA = newHotel("A");
        hotelB = newHotel("B");
        system = hotelRepository.findById(0L).orElseThrow(() -> new IllegalStateException("hotel 0 not seeded"));

        managerRole = newRole("MANAGER", 10, MANAGER_PERMS);
        adminRole = newRole("ADMIN", 2, allPermissionNames());
        customerRole = newRole("CUSTOMER", 50, CUSTOMER_PERMS);

        managerA = newUser(managerRole, hotelA);
        managerB = newUser(managerRole, hotelB);
        admin = newUser(adminRole, system);
        customer = newUser(customerRole, null);
    }

    @AfterEach
    void dropCrudFixture() {
        SecurityContextHolder.clearContext();
        purgeAll();
    }

    // ------------------------------------------------------------------ cleanup

    protected TransactionTemplate tx() {
        return new TransactionTemplate(transactionManager);
    }

    // Deletes every row carrying the fixture prefix (this run and crashed runs).
    protected void purgeAll() {
        List<Long> hotels = jdbc.queryForList("SELECT id FROM hotels WHERE name LIKE 'CRUDIT\\_%'", Long.class);
        List<Long> users = jdbc.queryForList("SELECT id FROM users WHERE email LIKE 'crudit.%'", Long.class);
        List<Long> roles = jdbc.queryForList("SELECT roleid FROM roles WHERE role_name LIKE 'CRUDIT\\_%'", Long.class);
        tx().executeWithoutResult(s -> {
            List<Long> rooms = hotels.isEmpty() ? List.of()
                    : jdbc.queryForList("SELECT id FROM rooms WHERE hotel_id IN (" + in(hotels) + ")", Long.class);
            Set<Long> bookings = new HashSet<>(jdbc.queryForList(
                    "SELECT id FROM bookings WHERE guest_email LIKE 'crudit.%'", Long.class));
            if (!rooms.isEmpty()) {
                bookings.addAll(jdbc.queryForList(
                        "SELECT DISTINCT booking_id FROM booking_rooms WHERE room_id IN (" + in(rooms) + ")", Long.class));
            }
            if (!users.isEmpty()) {
                bookings.addAll(jdbc.queryForList("SELECT id FROM bookings WHERE userid IN (" + in(users) + ")", Long.class));
            }
            if (!rooms.isEmpty()) {
                jdbc.update("DELETE FROM room_calendar WHERE room_id IN (" + in(rooms) + ")");
            }
            if (!bookings.isEmpty()) {
                String b = in(bookings);
                jdbc.update("DELETE FROM room_calendar WHERE booking_room_id IN (SELECT id FROM booking_rooms WHERE booking_id IN (" + b + "))");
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
            // Legacy discounts without hotel created by this fixture.
            List<Long> orphanDiscounts = jdbc.queryForList(
                    "SELECT discountid FROM discounts WHERE name LIKE 'CRUDIT\\_%'", Long.class);
            if (!orphanDiscounts.isEmpty()) {
                String d = in(orphanDiscounts);
                jdbc.update("UPDATE booking_room_discounts SET discount_id = NULL WHERE discount_id IN (" + d + ")");
                jdbc.update("UPDATE booking_rooms SET discount_id = NULL WHERE discount_id IN (" + d + ")");
                jdbc.update("DELETE FROM discount_rooms WHERE discount_id IN (" + d + ")");
                jdbc.update("DELETE FROM discounts WHERE discountid IN (" + d + ")");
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
                String u = in(users);
                jdbc.update("DELETE FROM wishlists WHERE user_id IN (" + u + ")");
                jdbc.update("DELETE FROM reviews WHERE user_id IN (" + u + ")");
                jdbc.update("DELETE FROM users WHERE id IN (" + u + ")");
            }
            if (!roles.isEmpty()) {
                String r = in(roles);
                jdbc.update("DELETE FROM users WHERE role_id IN (" + r + ") AND email LIKE 'crudit.%'");
                jdbc.update("DELETE FROM role_permissions WHERE roleid IN (" + r + ")");
                jdbc.update("DELETE FROM roles WHERE roleid IN (" + r + ")");
            }
            if (!hotels.isEmpty()) {
                String h = in(hotels);
                jdbc.update("DELETE FROM reviews WHERE hotel_id IN (" + h + ")");
                jdbc.update("DELETE FROM room_type_amenities WHERE room_type_id IN (SELECT id FROM room_types WHERE hotel_id IN (" + h + "))");
                jdbc.update("DELETE FROM room_types WHERE hotel_id IN (" + h + ")");
                jdbc.update("DELETE FROM hotel_amenities WHERE hotel_id IN (" + h + ")");
                jdbc.update("DELETE FROM hotels WHERE id IN (" + h + ")");
            }
            jdbc.update("DELETE FROM room_type_amenities WHERE amenity_id IN (SELECT id FROM amenities WHERE name LIKE 'CRUDIT\\_%')");
            jdbc.update("DELETE FROM hotel_amenities WHERE amenity_id IN (SELECT id FROM amenities WHERE name LIKE 'CRUDIT\\_%')");
            jdbc.update("DELETE FROM amenities WHERE name LIKE 'CRUDIT\\_%'");
            jdbc.update("DELETE FROM room_views WHERE view_id IN (SELECT id FROM views WHERE name LIKE 'CRUDIT\\_%')");
            jdbc.update("DELETE FROM views WHERE name LIKE 'CRUDIT\\_%'");
        });
    }

    static String in(Collection<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    // ------------------------------------------------------------------ builders

    protected String uname(String label) {
        return PREFIX + tag + "_" + label;
    }

    protected String nextEmail() {
        seq++;
        return EMAIL_PREFIX + tag + "." + seq + "@miniota.com";
    }

    protected List<String> allPermissionNames() {
        return permissionsRepository.findAll().stream().map(Permission::getPermissionName).toList();
    }

    protected Hotel newHotel(String label) {
        Hotel hotel = new Hotel();
        hotel.setName(uname("Hotel_" + label));
        hotel.setAddress("Crud IT " + label);
        hotel.setImage("https://example.com/hotel-" + label + ".jpg");
        return hotelRepository.save(hotel);
    }

    protected Role newRole(String name, int level, Collection<String> permissionNames) {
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
        role.setLevel(level);
        role.setActive(true);
        role.setIsDefault(false);
        role.setDescription("CrudServicesTest fixture");
        role.setPermissions(perms);
        return roleRepository.save(role);
    }

    protected Role newRole(String name, int level, String... permissionNames) {
        return newRole(name, level, Arrays.asList(permissionNames));
    }

    protected User newUser(Role role, Hotel hotel) {
        User user = new User();
        user.setEmail(nextEmail());
        user.setFullName("Crud IT " + seq);
        user.setPhone("0900000000");
        user.setUserName("crudit_" + tag + "_" + seq);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setRoleEntity(role);
        user.setHotel(hotel);
        return userRepository.save(user);
    }

    protected Role seededRole(String name) {
        return roleRepository.findByRoleName(name).orElseThrow(() -> new IllegalStateException(name + " not seeded"));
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

    protected RoomType newType(Hotel hotel, String label, Amenities... amenities) {
        return newType(hotel, label, "1000000", amenities);
    }

    protected Room newRoom(RoomType type, String number, View... views) {
        Room room = new Room();
        room.setRoomNumber(number);
        room.setRoomType(type);
        room.setHotel(type.getHotel());
        room.setStatus(RoomStatus.AVAILABLE);
        room.setViews(new HashSet<>(Arrays.asList(views)));
        room.setPrice(roomPriceByType.getOrDefault(type.getId(), new BigDecimal("1000000")));
        return roomRepository.save(room);
    }

    // Booking (guest) of one room in [checkIn, checkOut); hold = also write room_calendar nights.
    protected Booking newBooking(Room room, LocalDate checkIn, LocalDate checkOut, PaymentStatus status, boolean hold) {
        return tx().execute(s -> {
            Booking booking = new Booking();
            booking.setCheckIn(checkIn);
            booking.setCheckOut(checkOut);
            booking.setAmount(new BigDecimal("1000000"));
            booking.setBookingDate(LocalDateTime.now());
            booking.setExpirationTime(LocalDateTime.now().plusHours(1));
            booking.setPaymentStatus(status);
            booking.setGuestFullName("Crud IT Guest");
            booking.setGuestEmail(EMAIL_PREFIX + tag + ".guest@miniota.com");
            booking.setGuestPhone("0900000000");
            BookingRoom bookingRoom = new BookingRoom();
            bookingRoom.setBooking(booking);
            bookingRoom.setRoom(room);
            bookingRoom.setPricePerNight(new BigDecimal("1000000"));
            booking.setBookingRooms(new ArrayList<>(List.of(bookingRoom)));
            Booking saved = bookingRepository.saveAndFlush(booking);
            if (hold) {
                roomCalendarService.hold(saved);
            }
            return saved;
        });
    }

    protected Discounts newDiscount(Hotel hotel, String label, LocalDate start, LocalDate end, Room... rooms) {
        Discounts d = new Discounts();
        d.setHotel(hotel);
        d.setName(uname(label));
        d.setDiscountUnit(DiscountUnit.PERCENT);
        d.setDiscountValue(new BigDecimal("10"));
        d.setStartDate(start);
        d.setEndDate(end);
        d.setActive(true);
        d.setRooms(new HashSet<>(Arrays.asList(rooms)));
        return discountRepository.save(d);
    }

    protected Wishlist newWishlist(User user, Room room) {
        Wishlist w = new Wishlist();
        w.setUser(user);
        w.setRoom(room);
        return wishlistRepository.save(w);
    }

    protected Review newReview(User author, Hotel hotel, Room room, int rating, String comment) {
        Review r = new Review();
        r.setUser(author);
        r.setHotel(hotel);
        r.setRoom(room);
        r.setRating(rating);
        r.setComment(comment);
        return reviewRepository.save(r);
    }

    // ------------------------------------------------------------------ dates

    protected static LocalDate today() {
        return LocalDate.now();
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
        return sendRaw(req, body, params);
    }

    protected Resp sendWithToken(HttpMethod method, String url, String bearerToken, Object body) throws Exception {
        MockHttpServletRequestBuilder req = request(method, url).characterEncoding(StandardCharsets.UTF_8);
        if (bearerToken != null) {
            req.header("Authorization", bearerToken);
        }
        return sendRaw(req, body, null);
    }

    private Resp sendRaw(MockHttpServletRequestBuilder req, Object body, Map<String, String> params) throws Exception {
        if (params != null) {
            params.forEach(req::param);
        }
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON)
                    .content(body instanceof String s ? s : JSON.writeValueAsString(body));
        }
        MvcResult result;
        try {
            result = mockMvc.perform(req).andReturn();
        } catch (Exception e) {
            // Unhandled exception (no @ExceptionHandler): MockMvc rethrows it; the real
            // server would answer 500.
            Throwable root = e;
            while (root.getCause() != null && root.getCause() != root) {
                root = root.getCause();
            }
            return new Resp(500, JSON.nullNode(), "UNHANDLED " + root);
        }
        String raw = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode node;
        try {
            node = raw == null || raw.isBlank() ? JSON.nullNode() : JSON.readTree(raw);
        } catch (Exception e) {
            node = JSON.nullNode();
        }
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

    protected Resp delete(String url, User as, Map<String, String> params) throws Exception {
        return send(HttpMethod.DELETE, url, as, null, params);
    }

    // ------------------------------------------------------------------ service-level auth

    // Service calls read the caller via JwtUtils (SecurityContext) — set it like the
    // resource server does (JwtAuthenticationToken, "user.id" claim, subject = email).
    protected static void loginAs(User user, String... authorities) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "HS512")
                .subject(user.getEmail())
                .claim("user", Map.of("id", user.getId()))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(600))
                .build();
        List<SimpleGrantedAuthority> auths = Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, auths));
    }

    // Runs the tasks at the same moment, each on its own thread. Returns the results
    // (or the exception's simple name).
    protected List<Object> race(List<Callable<?>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch ready = new CountDownLatch(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Object>> futures = new ArrayList<>();
            for (Callable<?> task : tasks) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    try {
                        return task.call();
                    } catch (Throwable t) {
                        return t.getClass().getSimpleName();
                    } finally {
                        SecurityContextHolder.clearContext();
                    }
                }));
            }
            ready.await(10, TimeUnit.SECONDS);
            start.countDown();
            List<Object> results = new ArrayList<>();
            for (Future<Object> f : futures) {
                results.add(f.get(60, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    // ------------------------------------------------------------------ assertions

    // "error" (string or array) -> list of messages.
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

    static void assertError(int expectedStatus, String messagePart, Resp r) {
        assertEquals(expectedStatus, r.status(), "unexpected status: " + r);
        List<String> errs = errors(r);
        assertTrue(errs.stream().anyMatch(e -> e.contains(messagePart)),
                "expected an error containing '" + messagePart + "' in " + errs + " / " + r);
    }

    static void assertMoney(String expected, Object actual, String what) {
        assertNotNull(actual, what + " is null");
        String text = actual instanceof JsonNode n ? n.asText() : actual.toString();
        assertEquals(0, new BigDecimal(expected).compareTo(new BigDecimal(text)),
                what + ": expected " + expected + " but was " + text);
    }

    static List<Long> ids(JsonNode array) {
        List<Long> out = new ArrayList<>();
        array.forEach(n -> out.add(n.isObject() ? n.get("id").asLong() : n.asLong()));
        return out;
    }

    protected long count(String sql, Object... args) {
        Long v = jdbc.queryForObject(sql, Long.class, args);
        return v == null ? 0 : v;
    }

    protected BigDecimal averagePrice(Hotel hotel) {
        return jdbc.queryForObject("SELECT average_price FROM hotels WHERE id = ?", BigDecimal.class, hotel.getId());
    }

    protected Map<String, Object> row(String sql, Object... args) {
        return jdbc.queryForMap(sql, args);
    }
}
