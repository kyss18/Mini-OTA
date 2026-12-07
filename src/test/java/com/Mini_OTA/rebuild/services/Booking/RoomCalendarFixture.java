package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.Booking;
import com.Mini_OTA.rebuild.domain.BookingRoom;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import com.Mini_OTA.rebuild.search.repository.HotelSearchRepository;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.service.CaptureTransactionService;
import com.Mini_OTA.rebuild.service.RoomCalendarService;
import com.Mini_OTA.rebuild.service.StripePaymentService;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import com.Mini_OTA.rebuild.util.constant.RoomStatus;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

// Shared fixture for docs/modules/Booking/RoomCalendarTest.md (DB tests).
//
// Real MySQL (application.properties / .env), MockMvc for the public endpoints
// (POST /api/v1/bookings, GET /api/v1/rooms/{id}, POST /api/v1/rooms/unavailable-ranges)
// so HTTP codes are the real ones. NOT @Transactional: every request commits,
// everything is deleted in @AfterEach (and leftovers of crashed runs in @BeforeEach).
//
// Stripe is mocked. Elasticsearch is not needed by this feature: its repository
// and the startup connection check are mocked so the context starts without
// an Elasticsearch server on :9200.
//
// Fresh per test: hotel H with one room type T (1,000,000/night) and rooms a, b, c;
// hotel H2 with room x. D = today + 20 (inside the [now+36h, now+2 months] window).
@SpringBootTest
@AutoConfigureMockMvc
@Tag("mysql")
abstract class RoomCalendarFixture {
    static final String PREFIX = "RCALIT_";
    static final String EMAIL_PREFIX = "rcalit.";
    static final BigDecimal PRICE = new BigDecimal("1000000");
    static final ObjectMapper JSON = new ObjectMapper().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);

    @MockitoBean
    protected StripePaymentService stripePaymentService;
    @MockitoBean
    protected HotelSearchRepository hotelSearchRepository;
    @MockitoBean(name = "checkElasticsearch")
    protected CommandLineRunner checkElasticsearch;

    @Autowired protected MockMvc mockMvc;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected PlatformTransactionManager transactionManager;
    @Autowired protected HotelRepository hotelRepository;
    @Autowired protected RoomTypeRepository roomTypeRepository;
    @Autowired protected RoomRepository roomRepository;
    @Autowired protected BookingRepository bookingRepository;
    @Autowired protected BookingService bookingService;
    @Autowired protected RoomCalendarService roomCalendarService;
    @Autowired protected CaptureTransactionService captureTransactionService;

    protected String tag;
    protected LocalDate D;
    protected Hotel hotel, hotel2;
    protected RoomType type;
    protected Room a, b, c, x;
    protected final List<Long> hotelIds = new ArrayList<>();

    @BeforeEach
    void buildRoomCalendarFixture() {
        tag = UUID.randomUUID().toString().substring(0, 8);
        D = LocalDate.now().plusDays(20);
        purgeLeftovers();
        hotel = newHotel("H");
        hotel2 = newHotel("H2");
        type = newType(hotel, "T");
        a = newRoom(type, "A");
        b = newRoom(type, "B");
        c = newRoom(type, "C");
        x = newRoom(newType(hotel2, "X"), "X");
    }

    @AfterEach
    void dropRoomCalendarFixture() {
        SecurityContextHolder.clearContext();
        purge(hotelIds);
        hotelIds.clear();
    }

    // ------------------------------------------------------------------ cleanup

    private void purgeLeftovers() {
        List<Long> hotels = jdbc.queryForList("SELECT id FROM hotels WHERE name LIKE 'RCALIT\\_%'", Long.class);
        if (!hotels.isEmpty()) {
            purge(hotels);
        }
        jdbc.update("DELETE FROM users WHERE email LIKE ?", EMAIL_PREFIX + "%");
    }

    // Only rows of this fixture's hotels (RCALIT_ prefix) are touched.
    protected void purge(List<Long> hotels) {
        if (hotels.isEmpty()) {
            return;
        }
        new TransactionTemplate(transactionManager).executeWithoutResult(s -> {
            String h = in(hotels);
            List<Long> rooms = jdbc.queryForList("SELECT id FROM rooms WHERE hotel_id IN (" + h + ")", Long.class);
            if (!rooms.isEmpty()) {
                String r = in(rooms);
                Set<Long> bookings = new HashSet<>(jdbc.queryForList(
                        "SELECT DISTINCT booking_id FROM booking_rooms WHERE room_id IN (" + r + ")", Long.class));
                jdbc.update("DELETE FROM room_calendar WHERE room_id IN (" + r + ")");
                if (!bookings.isEmpty()) {
                    String bk = in(bookings);
                    String brs = "(SELECT id FROM booking_rooms WHERE booking_id IN (" + bk + "))";
                    jdbc.update("DELETE FROM room_calendar WHERE booking_room_id IN " + brs);
                    jdbc.update("DELETE FROM booking_room_discounts WHERE booking_room_id IN " + brs);
                    jdbc.update("DELETE FROM booking_room_nights WHERE booking_room_id IN " + brs);
                    jdbc.update("DELETE FROM booking_rooms WHERE booking_id IN (" + bk + ")");
                    jdbc.update("DELETE FROM bookings WHERE id IN (" + bk + ")");
                }
                List<Long> discounts = jdbc.queryForList(
                        "SELECT discountid FROM discounts WHERE hotel_id IN (" + h + ")", Long.class);
                if (!discounts.isEmpty()) {
                    String d = in(discounts);
                    jdbc.update("DELETE FROM discount_rooms WHERE discount_id IN (" + d + ")");
                    jdbc.update("DELETE FROM discounts WHERE discountid IN (" + d + ")");
                }
                jdbc.update("DELETE FROM discount_rooms WHERE room_id IN (" + r + ")");
                jdbc.update("DELETE FROM wishlists WHERE room_id IN (" + r + ")");
                jdbc.update("DELETE FROM room_views WHERE room_id IN (" + r + ")");
                jdbc.update("DELETE FROM rooms WHERE id IN (" + r + ")");
            }
            jdbc.update("DELETE FROM users WHERE hotel_id IN (" + h + ")");
            jdbc.update("DELETE FROM room_type_amenities WHERE room_type_id IN (SELECT id FROM room_types WHERE hotel_id IN (" + h + "))");
            jdbc.update("DELETE FROM room_type_images WHERE room_type_id IN (SELECT id FROM room_types WHERE hotel_id IN (" + h + "))");
            jdbc.update("DELETE FROM room_types WHERE hotel_id IN (" + h + ")");
            jdbc.update("DELETE FROM hotel_amenities WHERE hotel_id IN (" + h + ")");
            jdbc.update("DELETE FROM hotels WHERE id IN (" + h + ")");
        });
    }

    static String in(Collection<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    // ------------------------------------------------------------------ builders

    protected Hotel newHotel(String label) {
        Hotel h = new Hotel();
        h.setName(PREFIX + tag + "_" + label);
        h.setAddress("Room calendar IT " + label);
        h = hotelRepository.save(h);
        hotelIds.add(h.getId());
        return h;
    }

    protected RoomType newType(Hotel h, String label) {
        RoomType t = new RoomType();
        t.setName(PREFIX + tag + "_" + label);
        t.setPrice(PRICE);
        t.setCapacity(2);
        t.setThumbnail("https://example.com/rcalit.jpg");
        t.setDescription("room calendar integration test room type");
        t.setAllowSmoking(false);
        t.setAllowPets(false);
        t.setCancellationPolicy(true);
        t.setHotel(h);
        return roomTypeRepository.save(t);
    }

    protected Room newRoom(RoomType t, String label) {
        Room room = new Room();
        room.setRoomNumber(label);
        room.setRoomType(t);
        room.setHotel(t.getHotel());
        room.setStatus(RoomStatus.AVAILABLE);
        return roomRepository.save(room);
    }

    // Booking inserted directly (no BookingService, no calendar rows, no
    // booking_room_nights) — legacy data for the backfill.
    protected Booking insertLegacyBooking(LocalDate in, LocalDate out, PaymentStatus status,
                                          LocalDateTime expirationTime, Room... rooms) {
        Booking booking = new Booking();
        booking.setCheckIn(in);
        booking.setCheckOut(out);
        booking.setAmount(PRICE);
        booking.setBookingDate(LocalDateTime.now());
        booking.setExpirationTime(expirationTime);
        booking.setPaymentStatus(status);
        booking.setGuestFullName("Legacy");
        booking.setGuestEmail("legacy@example.com");
        booking.setGuestPhone("0123456789");
        List<BookingRoom> brs = new ArrayList<>();
        for (Room room : rooms) {
            BookingRoom br = new BookingRoom();
            br.setBooking(booking);
            br.setRoom(room);
            br.setPricePerNight(PRICE);
            brs.add(br);
        }
        booking.setBookingRooms(brs);
        return bookingRepository.save(booking);
    }

    // ------------------------------------------------------------------ HTTP

    record Resp(int status, JsonNode body, String raw) {
        JsonNode data() {
            return body.get("data");
        }

        Long bookingId() {
            return data().get("bookingId").asLong();
        }

        String error() {
            JsonNode e = body.get("error");
            return e == null ? null : e.toString();
        }

        @Override
        public String toString() {
            return status + " " + raw;
        }
    }

    protected Map<String, Object> bookingBody(LocalDate in, LocalDate out, Room... rooms) {
        return bookingBody(in, out, Arrays.stream(rooms).map(Room::getId).toList());
    }

    protected Map<String, Object> bookingBody(LocalDate in, LocalDate out, List<Long> roomIds) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("roomIds", roomIds);
        body.put("checkIn", in.toString());
        body.put("checkOut", out.toString());
        body.put("guestFullName", "RCal Guest");
        body.put("guestEmail", "rcal-guest@example.com");
        body.put("guestPhone", "0123456789");
        return body;
    }

    protected Resp postBooking(String key, Map<String, Object> body) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/bookings")
                        .characterEncoding(StandardCharsets.UTF_8)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.writeValueAsString(body)))
                .andReturn();
        return toResp(result);
    }

    protected Resp postBooking(LocalDate in, LocalDate out, Room... rooms) throws Exception {
        return postBooking(newKey(), bookingBody(in, out, rooms));
    }

    // Creates a booking that must succeed (201) and returns its id.
    protected Long book(LocalDate in, LocalDate out, Room... rooms) throws Exception {
        Resp resp = postBooking(in, out, rooms);
        assertEquals(201, resp.status(), "booking must be created: " + resp);
        return resp.bookingId();
    }

    protected Resp getRoom(Long roomId) throws Exception {
        return toResp(mockMvc.perform(get("/api/v1/rooms/" + roomId).characterEncoding(StandardCharsets.UTF_8)).andReturn());
    }

    protected Resp postUnavailableRanges(List<Long> roomIds) throws Exception {
        return toResp(mockMvc.perform(post("/api/v1/rooms/unavailable-ranges")
                        .characterEncoding(StandardCharsets.UTF_8)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.writeValueAsString(Map.of("roomIds", roomIds))))
                .andReturn());
    }

    private Resp toResp(MvcResult result) throws Exception {
        String raw = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode node = raw == null || raw.isBlank() ? JSON.nullNode() : JSON.readTree(raw);
        return new Resp(result.getResponse().getStatus(), node, raw);
    }

    protected String newKey() {
        return "rcalit-" + UUID.randomUUID();
    }

    // ------------------------------------------------------------------ calendar (JDBC)

    record Cal(long roomId, LocalDate night, long bookingRoomId, LocalDateTime expiresAt) {
    }

    private List<Cal> queryCal(String where, Object... args) {
        return jdbc.query("SELECT room_id, night_date, booking_room_id, expires_at FROM room_calendar WHERE "
                        + where + " ORDER BY room_id, night_date",
                (rs, i) -> {
                    Timestamp ts = rs.getTimestamp("expires_at");
                    return new Cal(rs.getLong("room_id"), rs.getDate("night_date").toLocalDate(),
                            rs.getLong("booking_room_id"), ts == null ? null : ts.toLocalDateTime());
                }, args);
    }

    protected List<Cal> calOfRooms(Room... rooms) {
        return queryCal("room_id IN (" + in(Arrays.stream(rooms).map(Room::getId).toList()) + ")");
    }

    protected List<Cal> calOfBooking(Long bookingId) {
        return queryCal("booking_room_id IN (SELECT id FROM booking_rooms WHERE booking_id = ?)", bookingId);
    }

    protected List<Cal> calOfBookingRoom(Long bookingId, Room room) {
        return queryCal("booking_room_id IN (SELECT id FROM booking_rooms WHERE booking_id = ? AND room_id = ?)",
                bookingId, room.getId());
    }

    protected Long bookingRoomId(Long bookingId, Room room) {
        return jdbc.queryForObject("SELECT id FROM booking_rooms WHERE booking_id = ? AND room_id = ?",
                Long.class, bookingId, room.getId());
    }

    protected List<LocalDate> nights(List<Cal> rows) {
        return rows.stream().map(Cal::night).toList();
    }

    protected static List<LocalDate> range(LocalDate from, LocalDate to) {
        List<LocalDate> out = new ArrayList<>();
        for (LocalDate d = from; d.isBefore(to); d = d.plusDays(1)) {
            out.add(d);
        }
        return out;
    }

    // Make a Pending booking expired: bookings.expiration_time AND its calendar
    // rows' expires_at (the calendar is what blocks rooms) = now - 1 minute.
    // 1 minute < BookingExpirationService.NO_INTENT_GRACE_MINUTES (2), so the
    // real 30s cron running in this context does not cancel it meanwhile.
    protected LocalDateTime expire(Long bookingId) {
        LocalDateTime past = LocalDateTime.now().minusMinutes(1).withNano(0);
        Timestamp ts = Timestamp.valueOf(past);
        jdbc.update("UPDATE bookings SET expiration_time = ? WHERE id = ?", ts, bookingId);
        jdbc.update("UPDATE room_calendar SET expires_at = ? WHERE booking_room_id IN "
                + "(SELECT id FROM booking_rooms WHERE booking_id = ?)", ts, bookingId);
        return past;
    }

    protected void setStripeIntent(Long bookingId, String intentId) {
        jdbc.update("UPDATE bookings SET stripe_payment_id = ? WHERE id = ?", intentId, bookingId);
    }

    protected Booking reload(Long bookingId) {
        return bookingRepository.findById(bookingId).orElseThrow();
    }

    protected PaymentStatus statusOf(Long bookingId) {
        return reload(bookingId).getPaymentStatus();
    }

    protected LocalDateTime expirationOf(Long bookingId) {
        Timestamp ts = jdbc.queryForObject("SELECT expiration_time FROM bookings WHERE id = ?", Timestamp.class, bookingId);
        return ts == null ? null : ts.toLocalDateTime();
    }

    protected BigDecimal payableOf(Long bookingId) {
        return reload(bookingId).resolvePayableAmount();
    }

    protected long bookingCountForRoom(Room room) {
        Long n = jdbc.queryForObject("SELECT COUNT(DISTINCT booking_id) FROM booking_rooms WHERE room_id = ?",
                Long.class, room.getId());
        return n == null ? 0 : n;
    }
}
