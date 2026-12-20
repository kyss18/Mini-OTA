package com.Mini_OTA.rebuild.component;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

// Chuyển giá + ảnh từ loại phòng sang từng phòng (docs/modules/Room/remake-entity.md).
// ddl-auto=update đã thêm rooms.price và bảng room_images nhưng không bao giờ
// xoá cột cũ — room_types.price NOT NULL còn lại sẽ làm mọi lệnh tạo RoomType
// mới lỗi, nên dọn tay ở đây. Gọi từ StartupRunner.run trước khi tính lại
// averagePrice. Idempotent: mỗi bước kiểm tra information_schema / dữ liệu
// trước, chạy lại bao nhiêu lần cũng được. Câu lệnh MySQL riêng.
@Component
public class RoomPriceMigration {
    private static final Logger log = LoggerFactory.getLogger(RoomPriceMigration.class);

    private final JdbcTemplate jdbcTemplate;

    public RoomPriceMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void run() {
        if (!tableExists("rooms") || !tableExists("room_types")) {
            return;
        }
        boolean typeHasPrice = columnExists("room_types", "price");
        // 1. Phòng chưa có giá -> lấy giá cũ của loại phòng.
        if (typeHasPrice && columnExists("rooms", "price")) {
            int updated = jdbcTemplate.update(
                    "UPDATE rooms r JOIN room_types rt ON rt.id = r.room_type_id "
                            + "SET r.price = rt.price WHERE r.price IS NULL");
            if (updated > 0) {
                log.info("RoomPriceMigration: copied room type price to {} room(s)", updated);
            }
        }
        // 2. Ảnh của loại phòng -> mỗi phòng thuộc loại đó (chỉ phòng chưa có ảnh nào).
        if (tableExists("room_type_images") && tableExists("room_images")) {
            int copied = jdbcTemplate.update(
                    "INSERT INTO room_images (image, room_id, created_at, created_by) "
                            + "SELECT rti.image, r.id, rti.created_at, rti.created_by "
                            + "FROM room_type_images rti JOIN rooms r ON r.room_type_id = rti.room_type_id "
                            + "WHERE NOT EXISTS (SELECT 1 FROM room_images ri WHERE ri.room_id = r.id) "
                            + "ORDER BY r.id, rti.id");
            if (copied > 0) {
                log.info("RoomPriceMigration: copied {} room type image(s) to rooms", copied);
            }
            jdbcTemplate.execute("DROP TABLE room_type_images");
            log.info("RoomPriceMigration: dropped table room_type_images");
        }
        // 3. Bỏ room_types.price (NOT NULL, entity không còn field này).
        if (typeHasPrice) {
            jdbcTemplate.execute("ALTER TABLE room_types DROP COLUMN price");
            log.info("RoomPriceMigration: dropped column room_types.price");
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
