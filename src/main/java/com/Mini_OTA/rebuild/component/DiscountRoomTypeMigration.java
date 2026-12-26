package com.Mini_OTA.rebuild.component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;

@Component
public class DiscountRoomTypeMigration {
    private static final Logger log = LoggerFactory.getLogger(DiscountRoomTypeMigration.class);

    private final JdbcTemplate jdbcTemplate;
    private final PlatformTransactionManager transactionManager;

    public DiscountRoomTypeMigration(JdbcTemplate jdbcTemplate, PlatformTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.transactionManager = transactionManager;
    }

    public void run() {
        if (!tableExists("discount_rooms")) {
            return;
        }
        if (!tableExists("discount_room_types")) {
            log.warn("DiscountRoomTypeMigration: table discount_room_types does not exist, skipped");
            return;
        }
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> moveRows());
        dropOldTableWhenEmpty();
    }

    private void moveRows() {
        warnAboutPartlyCoveredRoomTypes();
        int inserted = jdbcTemplate.update("""
                INSERT INTO discount_room_types (discount_id, room_type_id)
                SELECT DISTINCT dr.discount_id, r.room_type_id
                FROM discount_rooms dr
                JOIN rooms r ON r.id = dr.room_id
                WHERE NOT EXISTS (SELECT 1 FROM discount_room_types existing
                                  WHERE existing.discount_id = dr.discount_id
                                    AND existing.room_type_id = r.room_type_id)
                """);
        int removed = jdbcTemplate.update("""
                DELETE dr FROM discount_rooms dr
                JOIN rooms r ON r.id = dr.room_id
                JOIN discount_room_types drt ON drt.discount_id = dr.discount_id
                                            AND drt.room_type_id = r.room_type_id
                """);
        log.info("DiscountRoomTypeMigration: inserted {} discount_room_types rows, removed {} discount_rooms rows",
                inserted, removed);
    }

    private void warnAboutPartlyCoveredRoomTypes() {
        List<Map<String, Object>> partlyCovered = jdbcTemplate.queryForList("""
                SELECT covered.discount_id AS discountId, covered.room_type_id AS roomTypeId,
                       covered.rooms AS coveredRooms, totals.rooms AS totalRooms
                FROM (SELECT dr.discount_id, r.room_type_id, COUNT(DISTINCT r.id) AS rooms
                      FROM discount_rooms dr
                      JOIN rooms r ON r.id = dr.room_id
                      GROUP BY dr.discount_id, r.room_type_id) covered
                JOIN (SELECT room_type_id, COUNT(*) AS rooms FROM rooms GROUP BY room_type_id) totals
                  ON totals.room_type_id = covered.room_type_id
                WHERE covered.rooms < totals.rooms
                ORDER BY covered.discount_id, covered.room_type_id
                """);
        for (Map<String, Object> row : partlyCovered) {
            log.warn("DiscountRoomTypeMigration: discount {} covered only {} of {} rooms of room type {}, "
                            + "it now applies to the whole room type",
                    row.get("discountId"), row.get("coveredRooms"), row.get("totalRooms"), row.get("roomTypeId"));
        }
    }

    private void dropOldTableWhenEmpty() {
        Long left = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM discount_rooms", Long.class);
        if (left != null && left > 0) {
            log.warn("DiscountRoomTypeMigration: {} discount_rooms rows could not be migrated, table kept", left);
            return;
        }
        jdbcTemplate.execute("DROP TABLE discount_rooms");
        log.info("DiscountRoomTypeMigration: dropped table discount_rooms");
    }

    private boolean tableExists(String table) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = ?",
                Long.class, table);
        return count != null && count > 0;
    }
}
