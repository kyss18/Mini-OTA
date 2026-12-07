package com.Mini_OTA.rebuild.services.Booking;

import com.Mini_OTA.rebuild.domain.Confict;
import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Room;
import com.Mini_OTA.rebuild.domain.RoomType;
import com.Mini_OTA.rebuild.domain.UnprocessableEntity;
import com.Mini_OTA.rebuild.domain.request.Booking.ReqCreateBookingDTO;
import com.Mini_OTA.rebuild.repository.BookingRepository;
import com.Mini_OTA.rebuild.repository.HotelRepository;
import com.Mini_OTA.rebuild.repository.RoomRepository;
import com.Mini_OTA.rebuild.repository.RoomTypeRepository;
import com.Mini_OTA.rebuild.service.BookingService;
import com.Mini_OTA.rebuild.util.constant.PaymentStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

// docs/modules/Booking/Idempotency.md trên MySQL thật: khoá room FOR UPDATE,
// UNIQUE idempotency_key và các request song song (mỗi request 1 thread + 1
// transaction commit thật). Không @Transactional — tự xoá dữ liệu ở @AfterEach.
// Thread không có JWT -> đi luồng khách vãng lai.
@SpringBootTest
@Tag("mysql")
public class BookingIdempotencyIntegrationTest {
    private static final int WORKERS = 5;

    @Autowired
    private BookingService bookingService;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private HotelRepository hotelRepository;

    @Autowired
    private RoomTypeRepository roomTypeRepository;
    @Autowired
    private JdbcTemplate jdbc;

    // Elasticsearch is not used by booking; mocked so the context starts
    // without a search server on :9200 (same as RoomCalendarFixture).
    @MockitoBean
    private com.Mini_OTA.rebuild.search.repository.HotelSearchRepository hotelSearchRepository;
    @MockitoBean(name = "checkElasticsearch")
    private CommandLineRunner checkElasticsearch;

    private final List<Long> roomIds = new ArrayList<>();
    private final List<Long> roomTypeIds = new ArrayList<>();
    private final List<Long> hotelIds = new ArrayList<>();
    private final List<String> keys = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        // room_calendar rows reference booking_rooms (docs/modules/Booking/RoomCalendar.md).
        for (Long roomId : roomIds) {
            jdbc.update("DELETE FROM room_calendar WHERE room_id = ?", roomId);
        }
        for (String key : keys) {
            bookingRepository.findByIdempotencyKey(key).ifPresent(bookingRepository::delete);
        }
        roomRepository.deleteAllById(roomIds);
        roomTypeRepository.deleteAllById(roomTypeIds);
        hotelRepository.deleteAllById(hotelIds);
        roomTypeIds.clear();
        keys.clear();
        roomIds.clear();
        hotelIds.clear();
    }

    private Room newRoom() {
        Hotel hotel = new Hotel();
        hotel.setName("IT Hotel " + UUID.randomUUID());
        hotel = hotelRepository.save(hotel);
        hotelIds.add(hotel.getId());

        // Giá/sức chứa/chính sách nằm ở RoomType (thuộc hotel); Room chỉ là phòng vật lý.
        RoomType type = new RoomType();
        type.setName("IT Type " + UUID.randomUUID());
        type.setPrice(new BigDecimal("1000000"));
        type.setCapacity(2);
        type.setThumbnail("https://example.com/it-room.jpg");
        type.setDescription("idempotency integration test room type");
        type.setCancellationPolicy(true);
        type.setHotel(hotel);
        type = roomTypeRepository.save(type);
        roomTypeIds.add(type.getId());

        Room room = new Room();
        room.setRoomNumber("IT-101");
        room.setRoomType(type);
        room.setHotel(hotel);
        room = roomRepository.save(room);
        roomIds.add(room.getId());
        return room;
    }

    private String newKey() {
        String key = "it-" + UUID.randomUUID();
        keys.add(key);
        return key;
    }

    private ReqCreateBookingDTO request(Room room) {
        ReqCreateBookingDTO dto = new ReqCreateBookingDTO();
        dto.setRoomIds(List.of(room.getId()));
        dto.setCheckIn(LocalDate.now().plusDays(40));
        dto.setCheckOut(LocalDate.now().plusDays(42));
        dto.setGuestFullName("IT Guest");
        dto.setGuestEmail("it-guest@example.com");
        dto.setGuestPhone("0123456789");
        return dto;
    }

    // Chạy các task cùng lúc, trả về kết quả hoặc exception của từng task.
    private List<Object> race(List<Callable<Object>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Object>> futures = new ArrayList<>();
            for (Callable<Object> task : tasks) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return task.call();
                }));
            }
            start.countDown();
            List<Object> results = new ArrayList<>();
            for (Future<Object> future : futures) {
                try {
                    results.add(future.get(30, TimeUnit.SECONDS));
                } catch (ExecutionException e) {
                    results.add(e.getCause());
                }
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    // Double-click / retry song song cùng key -> đúng 1 booking (201), các
    // request còn lại nhận lại chính booking đó (200), không có 409.
    @Test
    void sameKeyConcurrently_createsOneBookingAndReplaysIt() throws Exception {
        Room room = newRoom();
        String key = newKey();
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < WORKERS; i++) {
            tasks.add(() -> bookingService.create(key, request(room)));
        }

        List<Object> results = race(tasks);

        long created = 0;
        Long bookingId = null;
        for (Object result : results) {
            BookingService.CreateResult createResult = assertInstanceOf(BookingService.CreateResult.class, result,
                    "every same-key request must succeed, got " + result);
            if (createResult.created()) {
                created++;
            }
            if (bookingId == null) {
                bookingId = createResult.booking().getBookingId();
            }
            assertEquals(bookingId, createResult.booking().getBookingId());
        }
        assertEquals(1, created);
        assertTrue(bookingRepository.findByIdempotencyKey(key).isPresent());
        // Replays never add calendar rows: one set of nights (40, 41).
        assertEquals(2, calendarRows(room));
    }

    private long calendarRows(Room room) {
        Long n = jdbc.queryForObject("SELECT COUNT(*) FROM room_calendar WHERE room_id = ?", Long.class, room.getId());
        return n == null ? 0 : n;
    }

    // Khác key, cùng phòng/ngày -> khoá room xếp hàng: 1 thắng (201), còn lại 409.
    @Test
    void differentKeysSameRoomConcurrently_onlyOneBooks() throws Exception {
        Room room = newRoom();
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < WORKERS; i++) {
            String key = newKey();
            tasks.add(() -> bookingService.create(key, request(room)));
        }

        List<Object> results = race(tasks);

        long created = results.stream().filter(r -> r instanceof BookingService.CreateResult).count();
        long conflicts = results.stream().filter(r -> r instanceof Confict).count();
        assertEquals(1, created, "results: " + results);
        assertEquals(WORKERS - 1, conflicts, "results: " + results);
    }

    // Cùng key nhưng khác phòng (bug FE) chạy song song: không tranh cùng
    // khoá room -> 1 insert thắng, cái còn lại đụng UNIQUE -> đọc lại -> 422.
    @Test
    void sameKeyDifferentRoomsConcurrently_secondGets422() throws Exception {
        Room roomA = newRoom();
        Room roomB = newRoom();
        String key = newKey();

        List<Object> results = race(List.of(
                () -> bookingService.create(key, request(roomA)),
                () -> bookingService.create(key, request(roomB))));

        assertEquals(1, results.stream().filter(r -> r instanceof BookingService.CreateResult).count(), "results: " + results);
        assertEquals(1, results.stream().filter(r -> r instanceof UnprocessableEntity).count(), "results: " + results);
    }

    // Pending đã hết hạn (cron chưa kịp huỷ) không chặn booking mới. Lịch phòng
    // (room_calendar.expires_at) là thứ chặn ngày nên hết hạn cả ở đó; booking
    // mới thu hồi các đêm đó (RoomCalendar.md mục 3).
    @Test
    void expiredPendingDoesNotBlockNewBooking() {
        Room room = newRoom();
        String firstKey = newKey();
        bookingService.create(firstKey, request(room));
        var first = bookingRepository.findByIdempotencyKey(firstKey).orElseThrow();
        LocalDateTime past = LocalDateTime.now().minusMinutes(1);
        first.setExpirationTime(past);
        bookingRepository.save(first);
        jdbc.update("UPDATE room_calendar SET expires_at = ? WHERE room_id = ?",
                java.sql.Timestamp.valueOf(past), room.getId());

        BookingService.CreateResult second = bookingService.create(newKey(), request(room));

        assertTrue(second.created());
        assertEquals(PaymentStatus.Pending, second.booking().getPaymentStatus());
    }

    @Test
    void replayAfterCommit_returnsSameBookingNotCreated() {
        Room room = newRoom();
        String key = newKey();

        BookingService.CreateResult first = bookingService.create(key, request(room));
        BookingService.CreateResult second = bookingService.create(key, request(room));

        assertTrue(first.created());
        assertFalse(second.created());
        assertEquals(first.booking().getBookingId(), second.booking().getBookingId());
        // Replay does not add calendar rows.
        assertEquals(2, calendarRows(room));
    }
}
