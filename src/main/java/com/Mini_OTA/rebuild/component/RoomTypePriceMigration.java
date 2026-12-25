package com.Mini_OTA.rebuild.component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RoomTypePriceMigration {
    private static final Logger log = LoggerFactory.getLogger(RoomTypePriceMigration.class);
    private static final List<String> OLD_ROOM_COLUMNS = List.of("price", "description", "image", "thumbnail");

    private final JdbcTemplate jdbcTemplate;

    public RoomTypePriceMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void run() {
        for (String column : OLD_ROOM_COLUMNS) {
            if (columnExists("rooms", column)) {
                jdbcTemplate.execute("ALTER TABLE rooms DROP COLUMN " + column);
                log.info("RoomTypePriceMigration: dropped column rooms.{}", column);
            }
        }
        if (tableExists("room_images")) {
            jdbcTemplate.execute("DROP TABLE room_images");
            log.info("RoomTypePriceMigration: dropped table room_images");
        }
    }

    private boolean tableExists(String table) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = ?",
                Long.class, table);
        return count != null && count > 0;
    }

    private boolean columnExists(String table, String column) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() "
                        + "AND LOWER(TABLE_NAME) = ? AND LOWER(COLUMN_NAME) = ?",
                Long.class, table, column);
        return count != null && count > 0;
    }
}
