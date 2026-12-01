package com.Mini_OTA.rebuild.component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

// Dọn schema cũ của Discount sau khi đổi sang mô hình 1 lớp
// (docs/modules/Discount/DISCOUNT_API.md mục 7). ddl-auto=update chỉ THÊM
// bảng/cột, không bao giờ xoá cột/bảng/khoá ngoại và không đổi ON DELETE của
// khoá ngoại đã có — nên phần đó làm tay ở đây. Gọi từ StartupRunner.run (sau
// khi Hibernate đã cập nhật schema). Idempotent: mỗi bước kiểm tra
// information_schema trước, chạy lại bao nhiêu lần cũng được. Câu lệnh MySQL
// riêng (giống StartupRunner.seedSystemHotel / ensureSingleDefaultRoleGuard).
// Tên bảng/cột ở đây là tên vật lý sau CamelCaseToUnderscoresNamingStrategy.
@Component
public class DiscountSchemaCleanup {
    private static final Logger log = LoggerFactory.getLogger(DiscountSchemaCleanup.class);

    private final JdbcTemplate jdbcTemplate;

    public DiscountSchemaCleanup(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void run() {
        // 1. booking_rooms.discount_detail_id (FK -> discount_details) — bỏ.
        dropColumnWithForeignKeys("booking_rooms", "discount_detail_id");
        // 2. Bảng discount_details — bỏ (khoá ngoại của chính nó đi theo bảng).
        if (tableExists("discount_details")) {
            jdbcTemplate.execute("DROP TABLE discount_details");
            log.info("DiscountSchemaCleanup: dropped table discount_details");
        }
        // 3. discounts.user_id — discount giờ thuộc hotel, không thuộc user.
        dropColumnWithForeignKeys("discounts", "user_id");
        // 4. Discount cũ không có hotel không dùng được trong mô hình mới (không
        //    tên, không ngày, không phạm vi) — xoá. Discount tạo qua API luôn có hotel.
        if (columnExists("discounts", "hotel_id")) {
            int removed = jdbcTemplate.update("DELETE FROM discounts WHERE hotel_id IS NULL");
            if (removed > 0) {
                log.info("DiscountSchemaCleanup: removed {} legacy discounts without hotel", removed);
            }
        }
        // 5. Xoá phòng/hotel/discount không bị chặn bởi bảng discount, booking cũ giữ snapshot.
        ensureForeignKeyRule("discount_rooms", "room_id", "CASCADE");
        ensureForeignKeyRule("discount_rooms", "discount_id", "CASCADE");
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

    // Khoá ngoại trên đúng 1 cột: tên constraint, bảng + cột được tham chiếu, ON DELETE hiện tại.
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

    // Đặt lại ON DELETE của khoá ngoại table.column nếu đang khác rule mong muốn.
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
