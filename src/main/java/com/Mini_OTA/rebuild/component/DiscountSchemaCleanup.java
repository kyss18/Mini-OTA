package com.Mini_OTA.rebuild.component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DiscountSchemaCleanup {
    private static final Logger log = LoggerFactory.getLogger(DiscountSchemaCleanup.class);

    private final JdbcTemplate jdbcTemplate;

    public DiscountSchemaCleanup(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void run() {
        dropColumnWithForeignKeys("booking_rooms", "discount_detail_id");
        if (tableExists("discount_details")) {
            jdbcTemplate.execute("DROP TABLE discount_details");
            log.info("DiscountSchemaCleanup: dropped table discount_details");
        }
        dropColumnWithForeignKeys("discounts", "user_id");
        if (columnExists("discounts", "hotel_id")) {
            int removed = jdbcTemplate.update("DELETE FROM discounts WHERE hotel_id IS NULL");
            if (removed > 0) {
                log.info("DiscountSchemaCleanup: removed {} legacy discounts without hotel", removed);
            }
        }
        ensureForeignKeyRule("discount_room_types", "room_type_id", "CASCADE");
        ensureForeignKeyRule("discount_room_types", "discount_id", "CASCADE");
        ensureForeignKeyRule("discounts", "hotel_id", "CASCADE");
        ensureForeignKeyRule("booking_rooms", "discount_id", "SET NULL");
        ensureForeignKeyRule("booking_room_discounts", "discount_id", "SET NULL");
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

    private List<Map<String, Object>> foreignKeys(String table, String column) {
        return jdbcTemplate.queryForList(
                "SELECT k.CONSTRAINT_NAME AS name, k.TABLE_NAME AS tbl, k.COLUMN_NAME AS col, "
                        + "k.REFERENCED_TABLE_NAME AS refTable, k.REFERENCED_COLUMN_NAME AS refColumn, "
                        + "r.DELETE_RULE AS deleteRule "
                        + "FROM information_schema.KEY_COLUMN_USAGE k "
                        + "JOIN information_schema.REFERENTIAL_CONSTRAINTS r "
                        + "  ON r.CONSTRAINT_SCHEMA = k.CONSTRAINT_SCHEMA AND r.CONSTRAINT_NAME = k.CONSTRAINT_NAME "
                        + "  AND r.TABLE_NAME = k.TABLE_NAME "
                        + "WHERE k.TABLE_SCHEMA = DATABASE() AND LOWER(k.TABLE_NAME) = ? AND LOWER(k.COLUMN_NAME) = ? "
                        + "AND k.REFERENCED_TABLE_NAME IS NOT NULL",
                table, column);
    }

    private void dropColumnWithForeignKeys(String table, String column) {
        if (!columnExists(table, column)) {
            return;
        }
        for (Map<String, Object> fk : foreignKeys(table, column)) {
            jdbcTemplate.execute("ALTER TABLE `" + fk.get("tbl") + "` DROP FOREIGN KEY `" + fk.get("name") + "`");
        }
        jdbcTemplate.execute("ALTER TABLE `" + table + "` DROP COLUMN `" + column + "`");
        log.info("DiscountSchemaCleanup: dropped column {}.{}", table, column);
    }

    private void ensureForeignKeyRule(String table, String column, String rule) {
        if (!columnExists(table, column)) {
            return;
        }
        for (Map<String, Object> fk : foreignKeys(table, column)) {
            if (rule.equalsIgnoreCase(String.valueOf(fk.get("deleteRule")))) {
                continue;
            }
            String name = String.valueOf(fk.get("name"));
            String tbl = String.valueOf(fk.get("tbl"));
            jdbcTemplate.execute("ALTER TABLE `" + tbl + "` DROP FOREIGN KEY `" + name + "`");
            jdbcTemplate.execute("ALTER TABLE `" + tbl + "` ADD CONSTRAINT `" + name + "` FOREIGN KEY (`"
                    + fk.get("col") + "`) REFERENCES `" + fk.get("refTable") + "` (`" + fk.get("refColumn")
                    + "`) ON DELETE " + rule);
            log.info("DiscountSchemaCleanup: {}.{} foreign key {} now ON DELETE {}", tbl, column, name, rule);
        }
    }
}
