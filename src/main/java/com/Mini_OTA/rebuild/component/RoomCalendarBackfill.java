package com.Mini_OTA.rebuild.component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

// Backfill room_calendar from bookings created before the table existed
// (docs/modules/Booking/RoomCalendar.md section 7). Called from StartupRunner.run
// after Hibernate has created the table (like DiscountSchemaCleanup). Idempotent:
// rows already owned by the same booking_room are skipped, and INSERT IGNORE
// never overwrites a row of another booking. MySQL-specific SQL, one transaction.
// "now" comes from the JVM clock so it matches every other expires_at comparison.
@Component
public class RoomCalendarBackfill {
    private static final Logger log = LoggerFactory.getLogger(RoomCalendarBackfill.class);

    // Bookings that still hold their rooms: PROCESSING / Completed, or Pending not expired yet.
    private static final String ACTIVE_BOOKING = """
            (b.payment_status IN ('PROCESSING','Completed')
               OR (b.payment_status = 'Pending' AND b.expiration_time > ?))
            """;

    private final JdbcTemplate jdbcTemplate;
    private final PlatformTransactionManager transactionManager;

    public RoomCalendarBackfill(JdbcTemplate jdbcTemplate, PlatformTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.transactionManager = transactionManager;
    }

    private record Row(Long roomId, LocalDate night, Long bookingRoomId, LocalDateTime expiresAt) {
    }

    public void run() {
        if (!tableExists("room_calendar")) {
            log.warn("RoomCalendarBackfill: table room_calendar does not exist, skipped");
            return;
        }
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> backfill(LocalDateTime.now()));
    }

    private void backfill(LocalDateTime now) {
        Timestamp nowTs = Timestamp.valueOf(now);
        List<Row> rows = new ArrayList<>();

        // 1. Bookings with per-night snapshots (booking_room_nights).
        for (Map<String, Object> r : jdbcTemplate.queryForList("""
                SELECT br.room_id AS roomId, n.night_date AS night, br.id AS bookingRoomId,
                       CASE WHEN b.payment_status = 'Pending' THEN b.expiration_time ELSE NULL END AS expiresAt
                FROM booking_room_nights n
                JOIN booking_rooms br ON br.id = n.booking_room_id
                JOIN bookings b ON b.id = br.booking_id
                WHERE """ + ACTIVE_BOOKING + """
                  AND NOT EXISTS (SELECT 1 FROM room_calendar rc
                                  WHERE rc.room_id = br.room_id AND rc.night_date = n.night_date
                                    AND rc.booking_room_id = br.id)
                """, nowTs)) {
            rows.add(new Row(toLong(r.get("roomId")), toLocalDate(r.get("night")),
                    toLong(r.get("bookingRoomId")), toLocalDateTime(r.get("expiresAt"))));
        }

        // 2. Legacy bookings without booking_room_nights: nights generated from
        //    check_in .. check_out - 1. Only booking_rooms with no calendar row yet.
        for (Map<String, Object> r : jdbcTemplate.queryForList("""
                SELECT br.room_id AS roomId, br.id AS bookingRoomId, b.check_in AS checkIn, b.check_out AS checkOut,
                       CASE WHEN b.payment_status = 'Pending' THEN b.expiration_time ELSE NULL END AS expiresAt
                FROM booking_rooms br
                JOIN bookings b ON b.id = br.booking_id
                WHERE """ + ACTIVE_BOOKING + """
                  AND NOT EXISTS (SELECT 1 FROM booking_room_nights n WHERE n.booking_room_id = br.id)
                  AND NOT EXISTS (SELECT 1 FROM room_calendar rc WHERE rc.booking_room_id = br.id)
                """, nowTs)) {
            LocalDate checkOut = toLocalDate(r.get("checkOut"));
            for (LocalDate night = toLocalDate(r.get("checkIn")); night.isBefore(checkOut); night = night.plusDays(1)) {
                rows.add(new Row(toLong(r.get("roomId")), night,
                        toLong(r.get("bookingRoomId")), toLocalDateTime(r.get("expiresAt"))));
            }
        }

        if (rows.isEmpty()) {
            return;
        }
        // Same (room_id, night_date) order as RoomCalendarService.hold.
        rows.sort(Comparator.comparing(Row::roomId).thenComparing(Row::night));

        int[] counts = jdbcTemplate.batchUpdate(
                "INSERT IGNORE INTO room_calendar (room_id, night_date, booking_room_id, expires_at) VALUES (?, ?, ?, ?)",
                rows, rows.size(), (ps, row) -> {
                    ps.setLong(1, row.roomId());
                    ps.setDate(2, Date.valueOf(row.night()));
                    ps.setLong(3, row.bookingRoomId());
                    ps.setTimestamp(4, row.expiresAt() == null ? null : Timestamp.valueOf(row.expiresAt()));
                })[0];

        int inserted = 0;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] == 0) {
                // Already held by another booking (pre-existing double booking): keep the first one.
                Row row = rows.get(i);
                log.warn("RoomCalendarBackfill: room {} night {} already held by another booking, skipped booking_room {}",
                        row.roomId(), row.night(), row.bookingRoomId());
            } else {
                inserted++;
            }
        }
        log.info("RoomCalendarBackfill: inserted {} of {} room nights", inserted, rows.size());
    }

    private boolean tableExists(String table) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = ?",
                Long.class, table);
        return count != null && count > 0;
    }

    private static Long toLong(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    private static LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate d) {
            return d;
        }
        if (value instanceof java.sql.Date d) {
            return d.toLocalDate();
        }
        if (value instanceof LocalDateTime dt) {
            return dt.toLocalDate();
        }
        if (value instanceof Timestamp ts) {
            return ts.toLocalDateTime().toLocalDate();
        }
        return LocalDate.parse(String.valueOf(value));
    }

    private static LocalDateTime toLocalDateTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDateTime dt) {
            return dt;
        }
        if (value instanceof Timestamp ts) {
            return ts.toLocalDateTime();
        }
        return LocalDateTime.parse(String.valueOf(value).replace(' ', 'T'));
    }
}
