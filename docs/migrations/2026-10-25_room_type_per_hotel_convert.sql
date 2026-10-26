-- Chuyển dữ liệu sang mô hình "loại phòng theo từng khách sạn" — giữ nguyên id phòng,
-- booking, wishlist, ảnh, panorama. Chạy TRƯỚC 2026-10-25_room_type_per_hotel.sql (file đó
-- xoá các cột/bảng cũ mà script này cần đọc).
--
-- Cần backend bản mới đã khởi động ít nhất 1 lần (Hibernate đã thêm cột hotel_id, capacity...
-- vào room_types và tạo room_type_amenities / room_type_views).
--
-- Cách chuyển:
--   mỗi nhóm (khách sạn, loại dùng chung cũ) -> 1 loại phòng mới của khách sạn đó, cùng tên;
--   sức chứa / chính sách = giá trị phổ biến nhất trong nhóm (hoà -> sức chứa lớn hơn);
--   tiện nghi / hướng nhìn = hợp của mọi phòng trong nhóm;
--   phòng trỏ sang loại mới; xoá các loại dùng chung cũ (hotel_id NULL) không còn phòng nào.
-- Chạy lại nhiều lần vẫn an toàn: nhóm nào đã có loại mới thì không tạo thêm.

START TRANSACTION;

-- Nhóm cần chuyển: phòng đang trỏ vào loại dùng chung cũ.
CREATE TEMPORARY TABLE rt_groups AS
SELECT DISTINCT r.hotel_id, r.room_type_id AS old_type_id, t.room_type_name
FROM rooms r
JOIN room_types t ON t.id = r.room_type_id AND t.hotel_id IS NULL;

-- Sức chứa phổ biến nhất của mỗi nhóm.
CREATE TEMPORARY TABLE rt_capacity AS
SELECT hotel_id, old_type_id, capacity
FROM (
    SELECT hotel_id, room_type_id AS old_type_id, capacity,
           ROW_NUMBER() OVER (PARTITION BY hotel_id, room_type_id ORDER BY COUNT(*) DESC, capacity DESC) AS rn
    FROM rooms
    GROUP BY hotel_id, room_type_id, capacity
) x
WHERE rn = 1;

-- Bộ chính sách phổ biến nhất của mỗi nhóm.
CREATE TEMPORARY TABLE rt_policy AS
SELECT hotel_id, old_type_id, allow_smoking, allow_pets, cancellation_policy
FROM (
    SELECT hotel_id, room_type_id AS old_type_id, allow_smoking, allow_pets, cancellation_policy,
           ROW_NUMBER() OVER (PARTITION BY hotel_id, room_type_id ORDER BY COUNT(*) DESC) AS rn
    FROM rooms
    GROUP BY hotel_id, room_type_id, allow_smoking, allow_pets, cancellation_policy
) x
WHERE rn = 1;

-- 1. Tạo loại phòng mới cho từng khách sạn.
INSERT INTO room_types (hotel_id, room_type_name, capacity, allow_smoking, allow_pets, cancellation_policy)
SELECT g.hotel_id, g.room_type_name, c.capacity,
       COALESCE(p.allow_smoking, 0), COALESCE(p.allow_pets, 0), COALESCE(p.cancellation_policy, 0)
FROM rt_groups g
JOIN rt_capacity c ON c.hotel_id = g.hotel_id AND c.old_type_id = g.old_type_id
JOIN rt_policy p ON p.hotel_id = g.hotel_id AND p.old_type_id = g.old_type_id
WHERE NOT EXISTS (
    SELECT 1 FROM room_types x WHERE x.hotel_id = g.hotel_id AND x.room_type_name = g.room_type_name
)
ORDER BY g.hotel_id, g.old_type_id;

-- Bảng đối chiếu (hotel, loại cũ) -> loại mới.
CREATE TEMPORARY TABLE rt_map AS
SELECT g.hotel_id, g.old_type_id, n.id AS new_type_id
FROM rt_groups g
JOIN room_types n ON n.hotel_id = g.hotel_id AND n.room_type_name = g.room_type_name;

-- 2. Tiện nghi / hướng nhìn = hợp của các phòng trong nhóm.
INSERT IGNORE INTO room_type_amenities (room_type_id, amenity_id)
SELECT DISTINCT m.new_type_id, ar.amenities_id
FROM rooms r
JOIN rt_map m ON m.hotel_id = r.hotel_id AND m.old_type_id = r.room_type_id
JOIN amenities_rooms ar ON ar.room_id = r.id;

INSERT IGNORE INTO room_type_views (room_type_id, view_id)
SELECT DISTINCT m.new_type_id, rv.view_id
FROM rooms r
JOIN rt_map m ON m.hotel_id = r.hotel_id AND m.old_type_id = r.room_type_id
JOIN room_views rv ON rv.room_id = r.id;

-- 3. Trỏ phòng sang loại mới.
UPDATE rooms r
JOIN rt_map m ON m.hotel_id = r.hotel_id AND m.old_type_id = r.room_type_id
SET r.room_type_id = m.new_type_id;

-- 4. Xoá loại dùng chung cũ không còn phòng nào trỏ tới.
DELETE FROM room_type_amenities
WHERE room_type_id IN (SELECT id FROM (SELECT id FROM room_types WHERE hotel_id IS NULL) t)
  AND room_type_id NOT IN (SELECT room_type_id FROM rooms WHERE room_type_id IS NOT NULL);
DELETE FROM room_type_views
WHERE room_type_id IN (SELECT id FROM (SELECT id FROM room_types WHERE hotel_id IS NULL) t)
  AND room_type_id NOT IN (SELECT room_type_id FROM rooms WHERE room_type_id IS NOT NULL);
DELETE FROM room_types
WHERE hotel_id IS NULL
  AND id NOT IN (SELECT room_type_id FROM rooms WHERE room_type_id IS NOT NULL);

-- Kiểm tra trước khi COMMIT: 3 số đầu phải bằng 0.
SELECT
    (SELECT COUNT(*) FROM rooms r JOIN room_types t ON t.id = r.room_type_id WHERE t.hotel_id IS NULL) AS rooms_on_global_type,
    (SELECT COUNT(*) FROM rooms r JOIN room_types t ON t.id = r.room_type_id WHERE t.hotel_id <> r.hotel_id) AS rooms_on_other_hotel_type,
    (SELECT COUNT(*) FROM room_types WHERE hotel_id IS NULL) AS global_types_left,
    (SELECT COUNT(*) FROM room_types) AS room_types_total,
    (SELECT COUNT(*) FROM room_type_amenities) AS type_amenities,
    (SELECT COUNT(*) FROM room_type_views) AS type_views,
    (SELECT COUNT(*) FROM rooms r JOIN room_types t ON t.id = r.room_type_id WHERE t.capacity <> r.capacity) AS rooms_capacity_changed;

COMMIT;
