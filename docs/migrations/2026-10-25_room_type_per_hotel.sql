-- Loại phòng theo từng khách sạn (wen-go/docs/ROOM_TYPE_API.md).
-- Sức chứa, chính sách, tiện nghi, hướng nhìn chuyển từ rooms lên room_types.
--
-- spring.jpa.hibernate.ddl-auto=update tự THÊM cột/bảng mới (room_types.hotel_id,
-- capacity..., room_type_amenities, room_type_views) nhưng KHÔNG xoá cái cũ. Chạy
-- script này 1 lần, SAU 2026-10-25_room_type_per_hotel_convert.sql (script đó đọc các
-- cột/bảng cũ để chuyển dữ liệu). Bắt buộc: 2 bảng nối cũ còn khoá ngoại tới rooms,
-- chưa xoá thì không xoá được phòng (kể cả khi seed lại với APP_SEED_RESET=true).

-- 1. Bảng nối cũ: tiện nghi / hướng nhìn gắn theo từng phòng.
DROP TABLE IF EXISTS amenities_rooms;
DROP TABLE IF EXISTS room_views;

-- 2. Cột đã chuyển lên room_types.
ALTER TABLE rooms
    DROP COLUMN capacity,
    DROP COLUMN allow_smoking,
    DROP COLUMN allow_pets,
    DROP COLUMN cancellation_policy;
