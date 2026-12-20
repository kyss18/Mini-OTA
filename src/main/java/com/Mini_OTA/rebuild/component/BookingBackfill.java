package com.Mini_OTA.rebuild.component;

import com.Mini_OTA.rebuild.domain.Booking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

// Điền dữ liệu cho booking tạo trước khi có các cột mới (ddl-auto=update chỉ
// thêm cột, dòng cũ = NULL). Gọi từ StartupRunner.run. Idempotent: chỉ đụng
// dòng còn NULL. Câu lệnh MySQL riêng.
//  1. hotel_id (Booking.hotel, Hotel 1 — Booking n): lấy từ phòng đầu tiên
//     của booking (mọi phòng trong 1 booking cùng 1 hotel).
//  2. created_at / created_by (audit): created_at = BookingDate, created_by =
//     email tài khoản đặt, không có thì guest email, không có nữa thì "System".
@Component
public class BookingBackfill {
    private static final Logger log = LoggerFactory.getLogger(BookingBackfill.class);

    private final JdbcTemplate jdbcTemplate;

    public BookingBackfill(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void run() {
        if (!columnExists("bookings", "hotel_id") || !columnExists("booking_rooms", "room_id")) {
            return;
        }
        int updated = jdbcTemplate.update(
                "UPDATE bookings b SET b.hotel_id = ("
                        + "SELECT r.hotel_id FROM booking_rooms br JOIN rooms r ON r.id = br.room_id "
                        + "WHERE br.booking_id = b.id ORDER BY br.id LIMIT 1) "
                        + "WHERE b.hotel_id IS NULL "
                        + "AND EXISTS (SELECT 1 FROM booking_rooms br2 WHERE br2.booking_id = b.id)");
        if (updated > 0) {
            log.info("BookingBackfill: set hotel_id on {} booking(s)", updated);
        }
        if (columnExists("bookings", "created_at") && columnExists("bookings", "created_by")) {
            int audited = jdbcTemplate.update(
                    "UPDATE bookings b LEFT JOIN users u ON u.id = b.userid "
                            + "SET b.created_at = COALESCE(b.created_at, b.booking_date), "
                            + "b.created_by = COALESCE(b.created_by, u.email, NULLIF(b.guest_email, ''), ?) "
                            + "WHERE b.created_at IS NULL OR b.created_by IS NULL",
                    Booking.SYSTEM_ACTOR);
            if (audited > 0) {
                log.info("BookingBackfill: set created_at/created_by on {} booking(s)", audited);
            }
        }
    }

    private boolean columnExists(String table, String column) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
                        + "AND LOWER(TABLE_NAME) = ? AND LOWER(COLUMN_NAME) = ?",
                Long.class, table, column);
        return count != null && count > 0;
    }
}
