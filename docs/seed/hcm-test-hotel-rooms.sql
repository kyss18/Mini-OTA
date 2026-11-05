-- Seed: rooms for the 35 Ho Chi Minh City hotels from `testHotels` (hotels-rooms.json), which have no rooms.
-- Generated for Mini-OTA. Room data is FICTIONAL; prices are in VND and use the same per-type ranges as existing HCM rooms.
-- Run:  mysql -u root -p Mini_OTA < docs/seed/hcm-test-hotel-rooms.sql
-- Safe to re-run: a hotel that already has any room is skipped.
-- Hotels are matched by their fixed image URL. Room types, amenities and views are looked up BY NAME.
-- Undo: delete rooms with thumbnail LIKE 'https://picsum.photos/seed/wengo-hcm-room-%' and their amenities_rooms/room_views rows.

SET NAMES utf8mb4;
START TRANSACTION;

SET @rt_standard = (SELECT MIN(id) FROM room_types WHERE room_type_name = 'Standard');
SET @rt_superior = (SELECT MIN(id) FROM room_types WHERE room_type_name = 'Superior');
SET @rt_deluxe = (SELECT MIN(id) FROM room_types WHERE room_type_name = 'Deluxe');
SET @rt_suite = (SELECT MIN(id) FROM room_types WHERE room_type_name = 'Suite');
SET @rt_family = (SELECT MIN(id) FROM room_types WHERE room_type_name = 'Phòng Gia đình');
SET @rt_twin = (SELECT MIN(id) FROM room_types WHERE room_type_name = 'Twin');

-- Rex Hotel Saigon 2 (Bến Thành)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-31/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Ban công riêng', 730000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Ban công riêng rộng 21 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Minibar', 'TV màn hình phẳng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Tầng cao', 820000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Tầng cao rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Minibar', 'Máy pha cà phê', 'Bồn tắm', 'Ban công riêng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 860000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Điều hòa nhiệt độ', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 2150000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Bàn làm việc', 'Két an toàn', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 2070000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-5/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 50 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Minibar', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Gần hồ bơi', 4950000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Gần hồ bơi rộng 54 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Vòi sen đứng', 'Ban công riêng', 'Máy pha cà phê', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng phố', 610000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng phố rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Điều hòa nhiệt độ', 'Máy pha cà phê', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 950000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 1160000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng phố', 1380000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng phố rộng 41 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Két an toàn', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 1830000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 53 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bồn tắm', 'Bàn làm việc', 'Ban công riêng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 3180000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 53 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng vườn', 770000.00, 'https://picsum.photos/seed/wengo-hcm-room-31-13/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng vườn rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Ban công riêng', 'Bàn làm việc', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Continental Saigon 2 (Bến Thành)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-32/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Góc yên tĩnh', 690000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Góc yên tĩnh rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Vòi sen đứng', 'Minibar', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng phố', 840000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng phố rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Ban công riêng', 'Vòi sen đứng', 'TV màn hình phẳng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Ban công riêng', 1210000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Ban công riêng rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Két an toàn', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'Bồn tắm', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 1900000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 41 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'TV màn hình phẳng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng vườn', 2450000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-5/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Hướng vườn rộng 47 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bàn làm việc', 'TV màn hình phẳng', 'Minibar', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng vườn', 4900000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Hướng vườn rộng 60 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Ban công riêng', 'TV màn hình phẳng', 'Két an toàn', 'Bàn làm việc', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Ban công riêng', 630000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Ban công riêng rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'Bàn làm việc', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 1080000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Ban công riêng', 'Bồn tắm', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 960000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'Minibar', 'Bàn làm việc', 'Két an toàn', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Góc yên tĩnh', 2180000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Góc yên tĩnh rộng 35 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bồn tắm', 'Ban công riêng', 'TV màn hình phẳng', 'Két an toàn', 'Minibar', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 2340000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-11/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 54 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Vòi sen đứng', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Két an toàn', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng phố', 3430000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Hướng phố rộng 65 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Minibar', 'Máy pha cà phê', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 1160000.00, 'https://picsum.photos/seed/wengo-hcm-room-32-13/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Vòi sen đứng', 'Ban công riêng', 'TV màn hình phẳng', 'Minibar', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Majestic Saigon 2 (Bến Thành)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-33/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 640000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 920000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Két an toàn', 'TV màn hình phẳng', 'Minibar', 'Máy pha cà phê', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 1270000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Minibar', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng phố', 1890000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng phố rộng 42 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Két an toàn', 'Ban công riêng', 'Bồn tắm', 'Minibar', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Góc yên tĩnh', 1770000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-5/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Góc yên tĩnh rộng 52 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Vòi sen đứng', 'Bàn làm việc', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Góc yên tĩnh', 4540000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-6/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Góc yên tĩnh rộng 72 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bồn tắm', 'Minibar', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Ban công riêng', 610000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Ban công riêng rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Vòi sen đứng', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Tầng cao', 760000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Tầng cao rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Ban công riêng', 'Minibar', 'Máy pha cà phê', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 1110000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 30 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Bồn tắm', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Góc yên tĩnh', 1360000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-10/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Góc yên tĩnh rộng 34 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Minibar', 'Két an toàn', 'Bồn tắm', 'Ban công riêng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 2160000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-11/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 55 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Minibar', 'Điều hòa nhiệt độ', 'Két an toàn', 'TV màn hình phẳng', 'Máy pha cà phê', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 3530000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 64 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 1080000.00, 'https://picsum.photos/seed/wengo-hcm-room-33-13/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bàn làm việc', 'TV màn hình phẳng', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Caravelle Saigon 2 (Bến Thành)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-34/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 600000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'TV màn hình phẳng', 'Minibar', 'Bồn tắm', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 970000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Bồn tắm', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Ban công riêng', 990000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Ban công riêng rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Minibar', 'Điều hòa nhiệt độ', 'Két an toàn', 'TV màn hình phẳng', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 1240000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 36 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'TV màn hình phẳng', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Góc yên tĩnh', 2350000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-5/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Góc yên tĩnh rộng 46 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Ban công riêng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Gần hồ bơi', 3510000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-6/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Gần hồ bơi rộng 72 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'TV màn hình phẳng', 'Vòi sen đứng', 'Ban công riêng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Gần hồ bơi', 700000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Gần hồ bơi rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bồn tắm', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 850000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Minibar', 'Két an toàn', 'TV màn hình phẳng', 'Máy pha cà phê', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 810000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 29 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 1940000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 37 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Vòi sen đứng', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Ban công riêng', 1700000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Ban công riêng rộng 40 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Minibar', 'Bàn làm việc', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 4280000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-12/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 51 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Máy pha cà phê', 'Bàn làm việc', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 970000.00, 'https://picsum.photos/seed/wengo-hcm-room-34-13/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'TV màn hình phẳng', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Grand Hotel Saigon 2 (Bến Thành)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-35/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Ban công riêng', 710000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Ban công riêng rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Minibar', 'Điều hòa nhiệt độ', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 830000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Ban công riêng', 'TV màn hình phẳng', 'Bồn tắm', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Ban công riêng', 1210000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Ban công riêng rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'TV màn hình phẳng', 'Vòi sen đứng', 'Bàn làm việc', 'Máy pha cà phê', 'Minibar', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Góc yên tĩnh', 1720000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Góc yên tĩnh rộng 39 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Két an toàn', 'Máy pha cà phê', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 2730000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-5/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 54 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'TV màn hình phẳng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng phố', 4720000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-6/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Hướng phố rộng 74 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Bồn tắm', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 890000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Vòi sen đứng', 'Minibar', 'Bồn tắm', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Tầng cao', 960000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Tầng cao rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Máy pha cà phê', 'Vòi sen đứng', 'Két an toàn', 'Ban công riêng', 'TV màn hình phẳng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 1240000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Ban công riêng', 'Két an toàn', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Tầng cao', 1370000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-10/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Tầng cao rộng 34 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bàn làm việc', 'Bồn tắm', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 2710000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-11/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 52 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Ban công riêng', 'Minibar', 'Bàn làm việc', 'Két an toàn', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 4200000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-12/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 54 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Két an toàn', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng vườn', 890000.00, 'https://picsum.photos/seed/wengo-hcm-room-35-13/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng vườn rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ', 'Ban công riêng', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Renaissance Riverside Hotel Saigon (Bến Thành)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-36/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 740000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Máy pha cà phê', 'Ban công riêng', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 710000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 900000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Vòi sen đứng', 'Két an toàn', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Tầng cao', 1380000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Tầng cao rộng 38 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Ban công riêng', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Vòi sen đứng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng vườn', 2570000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-5/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Hướng vườn rộng 43 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bồn tắm', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 3050000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-6/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 68 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Ban công riêng', 840000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Ban công riêng rộng 21 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Máy pha cà phê', 'Bồn tắm', 'Minibar', 'Vòi sen đứng', 'Ban công riêng', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 930000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Két an toàn', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 1180000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 1580000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 39 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Vòi sen đứng', 'Máy pha cà phê', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 2330000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-11/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 53 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Tầng cao', 4370000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Tầng cao rộng 57 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'TV màn hình phẳng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 890000.00, 'https://picsum.photos/seed/wengo-hcm-room-36-13/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Bồn tắm', 'Vòi sen đứng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Nikko Saigon 3 (Bến Thành)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-37/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 530000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 20 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Bồn tắm', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng vườn', 1050000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng vườn rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Két an toàn', 'Bàn làm việc', 'Máy pha cà phê', 'Minibar', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 1050000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bồn tắm', 'Két an toàn', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'Máy pha cà phê', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng phố', 1760000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng phố rộng 33 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Vòi sen đứng', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 2330000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-5/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 40 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng phố', 4890000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-6/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Hướng phố rộng 52 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Minibar', 'Máy pha cà phê', 'Dịch vụ phòng 24/7', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Ban công riêng', 580000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Ban công riêng rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng', 'Két an toàn', 'Bồn tắm', 'Ban công riêng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 790000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Vòi sen đứng', 'Bồn tắm', 'Máy pha cà phê', 'Bàn làm việc', 'Điều hòa nhiệt độ', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 990000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Vòi sen đứng', 'Bàn làm việc', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 1600000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-10/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 36 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Vòi sen đứng', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Minibar', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 1790000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-11/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 45 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Két an toàn', 'Ban công riêng', 'TV màn hình phẳng', 'Minibar', 'Điều hòa nhiệt độ', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 3460000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-12/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 52 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Máy pha cà phê', 'Két an toàn', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Tầng cao', 1110000.00, 'https://picsum.photos/seed/wengo-hcm-room-37-13/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Tầng cao rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Bồn tắm', 'Vòi sen đứng', 'Két an toàn', 'TV màn hình phẳng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Fortuna Saigon Hotel (Bến Thành)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-38/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 780000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 21 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Ban công riêng', 'Bàn làm việc', 'Két an toàn', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng vườn', 1070000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng vườn rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 1200000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Góc yên tĩnh', 2130000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Góc yên tĩnh rộng 33 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Máy pha cà phê', 'Bồn tắm', 'Bàn làm việc', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 2130000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-5/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 46 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'TV màn hình phẳng', 'Két an toàn', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Tầng cao', 3800000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-6/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Tầng cao rộng 67 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Minibar', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng phố', 810000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng phố rộng 21 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bồn tắm', 'Điều hòa nhiệt độ', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Tầng cao', 960000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Tầng cao rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Ban công riêng', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 900000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 29 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Bồn tắm', 'Minibar', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 1360000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 42 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Minibar', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Vòi sen đứng', 'Bồn tắm', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 2770000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 45 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Máy pha cà phê', 'Ban công riêng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng vườn', 4840000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Hướng vườn rộng 71 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Minibar', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 1120000.00, 'https://picsum.photos/seed/wengo-hcm-room-38-13/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 29 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ', 'Két an toàn', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Liberty Central Saigon Citypoint 2 (Bến Thành)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-39/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 870000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Vòi sen đứng', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 870000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Bồn tắm', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 820000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 2000000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 42 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Ban công riêng', 'Máy pha cà phê', 'Minibar', 'Bồn tắm', 'Vòi sen đứng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 1870000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-5/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 54 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Bồn tắm', 'Vòi sen đứng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 3900000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 59 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bàn làm việc', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 870000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 1070000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Ban công riêng', 1040000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Ban công riêng rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bồn tắm', 'TV màn hình phẳng', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng phố', 1950000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng phố rộng 37 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Vòi sen đứng', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Góc yên tĩnh', 2030000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-11/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Góc yên tĩnh rộng 40 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Bàn làm việc', 'Minibar', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Tầng cao', 3700000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Tầng cao rộng 66 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 990000.00, 'https://picsum.photos/seed/wengo-hcm-room-39-13/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Minibar', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Bông Sen Hotel Saigon (Bến Thành)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-40/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng phố', 870000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng phố rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Ban công riêng', 'Minibar', 'Máy pha cà phê', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 810000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Ban công riêng', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 1120000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Minibar', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Gần hồ bơi', 1710000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Gần hồ bơi rộng 34 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Ban công riêng', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Góc yên tĩnh', 2300000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-5/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Góc yên tĩnh rộng 44 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Máy pha cà phê', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 3840000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-6/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 66 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Két an toàn', 'TV màn hình phẳng', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Gần hồ bơi', 900000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Gần hồ bơi rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 1060000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Ban công riêng', 1210000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Ban công riêng rộng 30 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Minibar', 'Ban công riêng', 'Máy pha cà phê', 'Bồn tắm', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 2070000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 33 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Minibar', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Ban công riêng', 2630000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-11/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Ban công riêng rộng 41 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Điều hòa nhiệt độ', 'Vòi sen đứng', 'TV màn hình phẳng', 'Bồn tắm', 'Máy pha cà phê', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Tầng cao', 2850000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Tầng cao rộng 73 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Ban công riêng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng phố', 760000.00, 'https://picsum.photos/seed/wengo-hcm-room-40-13/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng phố rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Minibar', 'Bồn tắm', 'TV màn hình phẳng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Mường Thanh Grand Thủ Đức (Thủ Đức)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-41/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 770000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 1060000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'TV màn hình phẳng', 'Minibar', 'Điều hòa nhiệt độ', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 860000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Điều hòa nhiệt độ', 'Két an toàn', 'Vòi sen đứng', 'Ban công riêng', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Gần hồ bơi', 1940000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Gần hồ bơi rộng 33 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Bồn tắm', 'Ban công riêng', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng vườn', 2100000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-5/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Hướng vườn rộng 41 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Bàn làm việc', 'Két an toàn', 'Minibar', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Tầng cao', 2880000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-6/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Tầng cao rộng 64 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bồn tắm', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Góc yên tĩnh', 700000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Góc yên tĩnh rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Tầng cao', 850000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Tầng cao rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Máy pha cà phê', 'Ban công riêng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Tầng cao', 910000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Tầng cao rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Vòi sen đứng', 'Bồn tắm', 'Minibar', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Tầng cao', 1670000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Tầng cao rộng 40 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Két an toàn', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 2400000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-11/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 43 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Minibar', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Vòi sen đứng', 'TV màn hình phẳng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Gần hồ bơi', 4300000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Gần hồ bơi rộng 61 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Két an toàn', 'Minibar', 'Bồn tắm', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Gần hồ bơi', 870000.00, 'https://picsum.photos/seed/wengo-hcm-room-41-13/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Gần hồ bơi rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Két an toàn', 'Điều hòa nhiệt độ', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Mường Thanh Luxury Thủ Đức (Thủ Đức)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-42/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Gần hồ bơi', 730000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Gần hồ bơi rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Ban công riêng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng vườn', 760000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng vườn rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Két an toàn', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 920000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Vòi sen đứng', 'Bồn tắm', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 1850000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 40 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Minibar', 'Vòi sen đứng', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 2640000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-5/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 54 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Minibar', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 3320000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 66 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Góc yên tĩnh', 660000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Góc yên tĩnh rộng 20 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bồn tắm', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Tầng cao', 1000000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Tầng cao rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Vòi sen đứng', 'TV màn hình phẳng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 1080000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Két an toàn', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 1580000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-10/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Minibar', 'Bàn làm việc', 'Máy pha cà phê', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 2770000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 40 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ', 'Vòi sen đứng', 'Ban công riêng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Gần hồ bơi', 3250000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-12/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Gần hồ bơi rộng 65 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Ban công riêng', 'Két an toàn', 'Minibar', 'Bồn tắm', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Góc yên tĩnh', 1690000.00, 'https://picsum.photos/seed/wengo-hcm-room-42-13/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Góc yên tĩnh rộng 41 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bồn tắm', 'Máy pha cà phê', 'Vòi sen đứng', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Mường Thanh Holiday Thủ Đức (Thủ Đức)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-43/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 660000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Máy pha cà phê', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 760000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Két an toàn', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 860000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 30 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Két an toàn', 'Bồn tắm', 'Bàn làm việc', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 2110000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 34 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bàn làm việc', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Ban công riêng', 2590000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-5/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Ban công riêng rộng 49 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Điều hòa nhiệt độ', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng phố', 3450000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-6/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Hướng phố rộng 55 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Két an toàn', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Gần hồ bơi', 720000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Gần hồ bơi rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bàn làm việc', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 940000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 1240000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Minibar', 'Vòi sen đứng', 'TV màn hình phẳng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Tầng cao', 1950000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-10/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Tầng cao rộng 33 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Ban công riêng', 'Máy pha cà phê', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 1800000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-11/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 55 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Ban công riêng', 'TV màn hình phẳng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 4320000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 51 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Két an toàn', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 890000.00, 'https://picsum.photos/seed/wengo-hcm-room-43-13/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Két an toàn', 'Máy pha cà phê', 'TV màn hình phẳng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Sài Gòn Thủ Đức Hotel (Thủ Đức)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-44/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 820000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 20 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Vòi sen đứng', 'Minibar', 'Dịch vụ phòng 24/7', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 990000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Bàn làm việc', 'Máy pha cà phê', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 1130000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Gần hồ bơi', 1800000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Gần hồ bơi rộng 41 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'Két an toàn', 'Ban công riêng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 2620000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-5/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 43 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Bàn làm việc', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 3570000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 55 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Minibar', 'Bồn tắm', 'Ban công riêng', 'Vòi sen đứng', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 760000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 21 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Máy pha cà phê', 'Vòi sen đứng', 'Ban công riêng', 'Két an toàn', 'Bàn làm việc', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng phố', 940000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng phố rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Minibar', 'Máy pha cà phê', 'Ban công riêng', 'Điều hòa nhiệt độ', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Ban công riêng', 1060000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Ban công riêng rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Két an toàn', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Ban công riêng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng phố', 1980000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-10/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Hướng phố rộng 41 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Vòi sen đứng', 'TV màn hình phẳng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 1530000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 40 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Góc yên tĩnh', 3710000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Góc yên tĩnh rộng 54 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Minibar', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Góc yên tĩnh', 820000.00, 'https://picsum.photos/seed/wengo-hcm-room-44-13/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Góc yên tĩnh rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Công Đoàn Thủ Đức (Thủ Đức)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-45/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Gần hồ bơi', 720000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Gần hồ bơi rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng phố', 880000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng phố rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'Két an toàn', 'Vòi sen đứng', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 1210000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Minibar', 'Vòi sen đứng', 'Máy pha cà phê', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng phố', 2130000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Hướng phố rộng 34 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Ban công riêng', 'Máy pha cà phê', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 2360000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-5/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 51 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Vòi sen đứng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng vườn', 5000000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Hướng vườn rộng 57 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Ban công riêng', 'Bồn tắm', 'Két an toàn', 'Điều hòa nhiệt độ', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Góc yên tĩnh', 790000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Góc yên tĩnh rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Bàn làm việc', 'Máy pha cà phê', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Ban công riêng', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 900000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Tầng cao', 1090000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Tầng cao rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ', 'Máy pha cà phê', 'Két an toàn', 'Bàn làm việc', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Góc yên tĩnh', 2150000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Góc yên tĩnh rộng 40 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Minibar', 'Máy pha cà phê', 'Bồn tắm', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 1870000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-11/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 48 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Két an toàn', 'Minibar', 'Bàn làm việc', 'TV màn hình phẳng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 2900000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 74 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Két an toàn', 'Vòi sen đứng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Góc yên tĩnh', 1680000.00, 'https://picsum.photos/seed/wengo-hcm-room-45-13/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Góc yên tĩnh rộng 41 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Vòi sen đứng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- TTC Hotel Premium Thủ Đức (Thủ Đức)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-46/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Ban công riêng', 840000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Ban công riêng rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Ban công riêng', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng phố', 700000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng phố rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Ban công riêng', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 840000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Minibar', 'Két an toàn', 'Bồn tắm', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Tầng cao', 2180000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Tầng cao rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Minibar', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Góc yên tĩnh', 2320000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-5/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Góc yên tĩnh rộng 45 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Máy pha cà phê', 'Két an toàn', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Tầng cao', 2930000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-6/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Tầng cao rộng 50 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Góc yên tĩnh', 620000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Góc yên tĩnh rộng 20 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Vòi sen đứng', 'Két an toàn', 'Bàn làm việc', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 1090000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Két an toàn', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 1000000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Máy pha cà phê', 'Két an toàn', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 1370000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 36 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bàn làm việc', 'Máy pha cà phê', 'TV màn hình phẳng', 'Bồn tắm', 'Vòi sen đứng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 2100000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 50 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Điều hòa nhiệt độ', 'Ban công riêng', 'Két an toàn', 'Vòi sen đứng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Góc yên tĩnh', 3000000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Góc yên tĩnh rộng 58 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Két an toàn', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 920000.00, 'https://picsum.photos/seed/wengo-hcm-room-46-13/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Mường Thanh Grand Phú Nhuận (Phú Nhuận)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-47/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 640000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Bàn làm việc', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 910000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Vòi sen đứng', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Ban công riêng', 1300000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Ban công riêng rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bàn làm việc', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Gần hồ bơi', 2190000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Gần hồ bơi rộng 41 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Minibar', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Góc yên tĩnh', 1820000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-5/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Góc yên tĩnh rộng 47 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Minibar', 'TV màn hình phẳng', 'Vòi sen đứng', 'Máy pha cà phê', 'Bồn tắm', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng vườn', 3790000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-6/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Hướng vườn rộng 58 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bồn tắm', 'TV màn hình phẳng', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Gần hồ bơi', 850000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Gần hồ bơi rộng 21 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Bồn tắm', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Tầng cao', 930000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Tầng cao rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bàn làm việc', 'Ban công riêng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 1160000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Ban công riêng', 'Minibar', 'Vòi sen đứng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Tầng cao', 1470000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Tầng cao rộng 36 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Máy pha cà phê', 'Bàn làm việc', 'Minibar', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 1520000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 41 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Ban công riêng', 'Vòi sen đứng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 4320000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 62 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Ban công riêng', 'Điều hòa nhiệt độ', 'Két an toàn', 'Dịch vụ phòng 24/7', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 2690000.00, 'https://picsum.photos/seed/wengo-hcm-room-47-13/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 47 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'TV màn hình phẳng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Mường Thanh Luxury Phú Nhuận (Phú Nhuận)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-48/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Góc yên tĩnh', 850000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Góc yên tĩnh rộng 21 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Bồn tắm', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 830000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Ban công riêng', 'Bồn tắm', 'Minibar', 'Vòi sen đứng', 'Bàn làm việc', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 850000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 29 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Minibar', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 1480000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 40 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 2190000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-5/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 53 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Gần hồ bơi', 4400000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-6/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Gần hồ bơi rộng 64 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Ban công riêng', 'Máy pha cà phê', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 580000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'TV màn hình phẳng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Tầng cao', 770000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Tầng cao rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Ban công riêng', 1160000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Ban công riêng rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Két an toàn', 'TV màn hình phẳng', 'Vòi sen đứng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng phố', 1420000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng phố rộng 33 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bồn tắm', 'Bàn làm việc', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Minibar', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 2540000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 42 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Bồn tắm', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Tầng cao', 3140000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Tầng cao rộng 73 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Két an toàn', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 880000.00, 'https://picsum.photos/seed/wengo-hcm-room-48-13/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'Vòi sen đứng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Mường Thanh Holiday Phú Nhuận (Phú Nhuận)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-49/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng phố', 780000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng phố rộng 21 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Ban công riêng', 'Máy pha cà phê', 'Két an toàn', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 740000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Két an toàn', 'Máy pha cà phê', 'TV màn hình phẳng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 940000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 29 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'Ban công riêng', 'Bồn tắm', 'Két an toàn', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Gần hồ bơi', 1800000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Gần hồ bơi rộng 40 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Vòi sen đứng', 'Két an toàn', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 2670000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-5/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 52 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng phố', 3590000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Hướng phố rộng 66 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Máy pha cà phê', 'Bồn tắm', 'Vòi sen đứng', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 850000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'TV màn hình phẳng', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 970000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Máy pha cà phê', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Ban công riêng', 1170000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Ban công riêng rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'Bàn làm việc', 'Điều hòa nhiệt độ', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Góc yên tĩnh', 1780000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Góc yên tĩnh rộng 40 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'TV màn hình phẳng', 'Máy pha cà phê', 'Bồn tắm', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Ban công riêng', 2110000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Ban công riêng rộng 40 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Bồn tắm', 'Minibar', 'Máy pha cà phê', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng vườn', 2590000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Hướng vườn rộng 52 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'Két an toàn', 'Bàn làm việc', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 4730000.00, 'https://picsum.photos/seed/wengo-hcm-room-49-13/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 71 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Sài Gòn Phú Nhuận Hotel (Phú Nhuận)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-50/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Ban công riêng', 580000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Ban công riêng rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 1090000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Két an toàn', 'Điều hòa nhiệt độ', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Ban công riêng', 880000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Ban công riêng rộng 30 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Két an toàn', 'Bàn làm việc', 'Ban công riêng', 'Máy pha cà phê', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 1540000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 36 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Ban công riêng', 2440000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-5/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Ban công riêng rộng 48 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Két an toàn', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Gần hồ bơi', 4910000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Gần hồ bơi rộng 69 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Góc yên tĩnh', 780000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Góc yên tĩnh rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Dịch vụ phòng 24/7', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng vườn', 860000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng vườn rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Máy pha cà phê', 'Bàn làm việc', 'Ban công riêng', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 1140000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Minibar', 'Ban công riêng', 'Máy pha cà phê', 'TV màn hình phẳng', 'Két an toàn', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Tầng cao', 1200000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-10/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Tầng cao rộng 38 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 2320000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 47 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'Ban công riêng', 'TV màn hình phẳng', 'Bồn tắm', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng phố', 2620000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Hướng phố rộng 52 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Gần hồ bơi', 1320000.00, 'https://picsum.photos/seed/wengo-hcm-room-50-13/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Gần hồ bơi rộng 37 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Công Đoàn Phú Nhuận (Phú Nhuận)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-51/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Góc yên tĩnh', 680000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Góc yên tĩnh rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 1050000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bồn tắm', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 1250000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 30 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Minibar', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Gần hồ bơi', 1520000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Gần hồ bơi rộng 37 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Vòi sen đứng', 'Bồn tắm', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Góc yên tĩnh', 2440000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-5/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Góc yên tĩnh rộng 54 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng vườn', 4010000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Hướng vườn rộng 73 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Bàn làm việc', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 690000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 20 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Vòi sen đứng', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Tầng cao', 1080000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Tầng cao rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bồn tắm', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 900000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Két an toàn', 'Dịch vụ phòng 24/7', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 1560000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 35 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng', 'Máy pha cà phê', 'Minibar', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 2570000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-11/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 50 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Bàn làm việc', 'Điều hòa nhiệt độ', 'Minibar', 'Vòi sen đứng', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Tầng cao', 4730000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Tầng cao rộng 59 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Két an toàn', 'Minibar', 'Ban công riêng', 'Vòi sen đứng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng phố', 4080000.00, 'https://picsum.photos/seed/wengo-hcm-room-51-13/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Hướng phố rộng 59 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Két an toàn', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Pullman Vung Tau (Vũng Tàu)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-52/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng biển', 610000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng biển rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Minibar', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 760000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Minibar', 'Bàn làm việc', 'Két an toàn', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 900000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Vòi sen đứng', 'Ban công riêng', 'Bàn làm việc', 'Máy pha cà phê', 'Dịch vụ phòng 24/7', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 1430000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 32 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'TV màn hình phẳng', 'Máy pha cà phê', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 1960000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-5/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 47 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'TV màn hình phẳng', 'Máy pha cà phê', 'Bàn làm việc', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng vườn', 4830000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Hướng vườn rộng 60 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Ban công riêng', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng phố', 770000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng phố rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Bàn làm việc', 'Két an toàn', 'Máy pha cà phê', 'Minibar', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 1080000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Minibar', 'Vòi sen đứng', 'Két an toàn', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 890000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Máy pha cà phê', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Ban công riêng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Gần hồ bơi', 2040000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Gần hồ bơi rộng 37 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng vườn', 2650000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-11/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Hướng vườn rộng 55 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Vòi sen đứng', 'Bàn làm việc', 'Minibar', 'Ban công riêng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Gần hồ bơi', 4110000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-12/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Gần hồ bơi rộng 60 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Điều hòa nhiệt độ', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Ban công riêng', 1130000.00, 'https://picsum.photos/seed/wengo-hcm-room-52-13/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Ban công riêng rộng 30 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Máy pha cà phê', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Điều hòa nhiệt độ', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Imperial Hotel Vung Tau (Vũng Tàu)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-53/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Gần hồ bơi', 590000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Gần hồ bơi rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Minibar', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 810000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Minibar', 'Bồn tắm', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 1260000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bàn làm việc', 'Vòi sen đứng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 2150000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 38 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Minibar', 'Két an toàn', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Góc yên tĩnh', 2640000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-5/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Góc yên tĩnh rộng 40 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Két an toàn', 'Bàn làm việc', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Minibar', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Tầng cao', 4880000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-6/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Tầng cao rộng 73 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Góc yên tĩnh', 610000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Góc yên tĩnh rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 1030000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bồn tắm', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 860000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Két an toàn', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Gần hồ bơi', 1740000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-10/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Gần hồ bơi rộng 36 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'TV màn hình phẳng', 'Vòi sen đứng', 'Bàn làm việc', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng biển', 2110000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-11/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Hướng biển rộng 53 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Ban công riêng', 'Máy pha cà phê', 'Minibar', 'Bồn tắm', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 3650000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 75 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Máy pha cà phê', 'Két an toàn', 'TV màn hình phẳng', 'Ban công riêng', 'Minibar', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng biển', 810000.00, 'https://picsum.photos/seed/wengo-hcm-room-53-13/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng biển rộng 29 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Bàn làm việc', 'Điều hòa nhiệt độ', 'Két an toàn', 'Minibar', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';

-- The Imperial Vung Tau (Vũng Tàu)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-54/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 780000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'TV màn hình phẳng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Tầng cao', 880000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Tầng cao rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bàn làm việc', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 1260000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Bồn tắm', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 1410000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 39 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Minibar', 'Bồn tắm', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Góc yên tĩnh', 1700000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-5/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Góc yên tĩnh rộng 40 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bàn làm việc', 'Ban công riêng', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Góc yên tĩnh', 3050000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Góc yên tĩnh rộng 63 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Minibar', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Gần hồ bơi', 510000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Gần hồ bơi rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 890000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bàn làm việc', 'Ban công riêng', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 1070000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 1630000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-10/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 34 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Máy pha cà phê', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 1770000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-11/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 47 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'TV màn hình phẳng', 'Bàn làm việc', 'Ban công riêng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng biển', 3650000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Hướng biển rộng 74 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Két an toàn', 'TV màn hình phẳng', 'Bồn tắm', 'Minibar', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng biển', 1220000.00, 'https://picsum.photos/seed/wengo-hcm-room-54-13/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng biển rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Máy pha cà phê', 'Minibar', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';

-- Malibu Hotel Vung Tau (Vũng Tàu)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-55/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 830000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 21 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Minibar', 'Ban công riêng', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng phố', 1020000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng phố rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Ban công riêng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng biển', 1260000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng biển rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Gần hồ bơi', 1610000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Gần hồ bơi rộng 42 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Két an toàn', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Ban công riêng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng biển', 1930000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-5/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Hướng biển rộng 47 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Bồn tắm', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Gần hồ bơi', 3530000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Gần hồ bơi rộng 63 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Vòi sen đứng', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 540000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng biển', 730000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng biển rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Minibar', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Tầng cao', 1090000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Tầng cao rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Ban công riêng', 'Máy pha cà phê', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng biển', 1980000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng biển rộng 34 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'Bàn làm việc', 'Vòi sen đứng', 'Bồn tắm', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng vườn', 1880000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Hướng vườn rộng 47 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng biển', 3540000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Hướng biển rộng 71 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Ban công riêng', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 2170000.00, 'https://picsum.photos/seed/wengo-hcm-room-55-13/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 41 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Minibar', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Vietsovpetro Hotel Vung Tau (Vũng Tàu)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-56/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Gần hồ bơi', 650000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Gần hồ bơi rộng 20 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Điều hòa nhiệt độ', 'Bàn làm việc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 980000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'TV màn hình phẳng', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 880000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Vòi sen đứng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng phố', 1630000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Hướng phố rộng 35 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Két an toàn', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Ban công riêng', 2710000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-5/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Ban công riêng rộng 48 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Ban công riêng', 'Vòi sen đứng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Tầng cao', 3700000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Tầng cao rộng 75 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Két an toàn', 'Ban công riêng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Ban công riêng', 710000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Ban công riêng rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Minibar', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 820000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Dịch vụ phòng 24/7', 'Minibar', 'Bàn làm việc', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng biển', 1110000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng biển rộng 29 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Ban công riêng', 'Vòi sen đứng', 'Minibar', 'Dịch vụ phòng 24/7', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng biển', 2110000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng biển rộng 41 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng', 'Vòi sen đứng', 'Bồn tắm', 'Bàn làm việc', 'Ban công riêng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 2360000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-11/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 49 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Ban công riêng', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng phố', 3830000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Hướng phố rộng 60 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Két an toàn', 'Máy pha cà phê', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 720000.00, 'https://picsum.photos/seed/wengo-hcm-room-56-13/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- DIC Star Hotel Vung Tau (Vũng Tàu)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-57/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Góc yên tĩnh', 680000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Góc yên tĩnh rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Minibar', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 970000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Vòi sen đứng', 'Máy pha cà phê', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 900000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Minibar', 'Két an toàn', 'Ban công riêng', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 2090000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 2470000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-5/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 50 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Vòi sen đứng', 'Dịch vụ phòng 24/7', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 3860000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 51 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Vòi sen đứng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 700000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Minibar', 'Ban công riêng', 'Bồn tắm', 'Két an toàn', 'Bàn làm việc', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng vườn', 890000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng vườn rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Minibar', 'Ban công riêng', 'Máy pha cà phê', 'Dịch vụ phòng 24/7', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng biển', 1070000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng biển rộng 30 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Máy pha cà phê', 'Bàn làm việc', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng phố', 1540000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng phố rộng 35 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Ban công riêng', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng biển', 2390000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-11/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Hướng biển rộng 50 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Két an toàn', 'Ban công riêng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng biển', 3760000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-12/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Hướng biển rộng 64 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Bồn tắm', 'Minibar', 'Máy pha cà phê', 'Bàn làm việc', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Ban công riêng', 1910000.00, 'https://picsum.photos/seed/wengo-hcm-room-57-13/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Ban công riêng rộng 40 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Máy pha cà phê', 'Minibar', 'Bồn tắm', 'Ban công riêng', 'Két an toàn', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Sammy Hotel Vung Tau (Vũng Tàu)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-58/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng biển', 570000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng biển rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Vòi sen đứng', 'Máy pha cà phê', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng phố', 930000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng phố rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Két an toàn', 'Bàn làm việc', 'TV màn hình phẳng', 'Vòi sen đứng', 'Dịch vụ phòng 24/7', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 1110000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 29 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bồn tắm', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Góc yên tĩnh', 1650000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Góc yên tĩnh rộng 38 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bàn làm việc', 'TV màn hình phẳng', 'Vòi sen đứng', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 2540000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-5/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 40 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Vòi sen đứng', 'Bàn làm việc', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 3770000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-6/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 58 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Vòi sen đứng', 'Minibar', 'Máy pha cà phê', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Ban công riêng', 740000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Ban công riêng rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bàn làm việc', 'Bồn tắm', 'Máy pha cà phê', 'Ban công riêng', 'Điều hòa nhiệt độ', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 1030000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'TV màn hình phẳng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 980000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Ban công riêng', 'Bàn làm việc', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Tầng cao', 1850000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-10/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Tầng cao rộng 42 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Minibar', 'Điều hòa nhiệt độ', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng biển', 1620000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-11/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Hướng biển rộng 52 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Vòi sen đứng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng biển', 3510000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Hướng biển rộng 74 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Ban công riêng', 'TV màn hình phẳng', 'Két an toàn', 'Vòi sen đứng', 'Bàn làm việc', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Góc yên tĩnh', 4990000.00, 'https://picsum.photos/seed/wengo-hcm-room-58-13/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Góc yên tĩnh rộng 69 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Rex Hotel Vung Tau (Vũng Tàu)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-59/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 570000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 21 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bàn làm việc', 'Máy pha cà phê', 'Dịch vụ phòng 24/7', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 1010000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Ban công riêng', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 850000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'TV màn hình phẳng', 'Bàn làm việc', 'Két an toàn', 'Vòi sen đứng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Tầng cao', 1730000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Tầng cao rộng 40 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Ban công riêng', 1930000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-5/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Ban công riêng rộng 50 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bàn làm việc', 'Két an toàn', 'Điều hòa nhiệt độ', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Tầng cao', 4020000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Tầng cao rộng 67 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Vòi sen đứng', 'TV màn hình phẳng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Gần hồ bơi', 880000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Gần hồ bơi rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Ban công riêng', 'Minibar', 'Máy pha cà phê', 'Két an toàn', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng phố', 1010000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng phố rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'Vòi sen đứng', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 1030000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Máy pha cà phê', 'TV màn hình phẳng', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng phố', 1200000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-10/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Hướng phố rộng 40 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Minibar', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 2590000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 40 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Minibar', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Máy pha cà phê', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 4210000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-12/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 58 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'TV màn hình phẳng', 'Minibar', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Góc yên tĩnh', 2740000.00, 'https://picsum.photos/seed/wengo-hcm-room-59-13/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Góc yên tĩnh rộng 53 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'TV màn hình phẳng', 'Ban công riêng', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Green Hotel Vung Tau (Vũng Tàu)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-60/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 900000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'TV màn hình phẳng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng vườn', 1040000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng vườn rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Vòi sen đứng', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 1160000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 1440000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 32 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bàn làm việc', 'Bồn tắm', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 2280000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-5/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 51 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Két an toàn', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng vườn', 4670000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-6/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Hướng vườn rộng 51 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Bàn làm việc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Minibar', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng biển', 710000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng biển rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Két an toàn', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 750000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Vòi sen đứng', 'Minibar', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng', 'Bồn tắm', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng biển', 1190000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng biển rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 1940000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 39 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Ban công riêng', 'Két an toàn', 'Vòi sen đứng', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Ban công riêng', 2210000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Ban công riêng rộng 40 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Ban công riêng', 'Bàn làm việc', 'Bồn tắm', 'Máy pha cà phê', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Gần hồ bơi', 4840000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Gần hồ bơi rộng 58 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'Ban công riêng', 'Bồn tắm', 'Bàn làm việc', 'Két an toàn', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng biển', 1250000.00, 'https://picsum.photos/seed/wengo-hcm-room-60-13/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Hướng biển rộng 39 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Két an toàn', 'TV màn hình phẳng', 'Vòi sen đứng', 'Ban công riêng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View biển';

-- Mường Thanh Grand Thủ Dầu Một (Thủ Dầu Một)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-61/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng vườn', 800000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng vườn rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Bàn làm việc', 'Ban công riêng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng phố', 920000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng phố rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 1050000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Ban công riêng', 'TV màn hình phẳng', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Tầng cao', 1420000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Tầng cao rộng 33 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 2290000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-5/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 42 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Két an toàn', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 3980000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-6/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 67 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'Ban công riêng', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 900000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Bồn tắm', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 1020000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Vòi sen đứng', 'Ban công riêng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 820000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Bàn làm việc', 'Bồn tắm', 'Minibar', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 1400000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 32 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bồn tắm', 'Két an toàn', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Ban công riêng', 1890000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Ban công riêng rộng 53 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'Vòi sen đứng', 'Ban công riêng', 'Bồn tắm', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Góc yên tĩnh', 3940000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-12/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Góc yên tĩnh rộng 72 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'TV màn hình phẳng', 'Bồn tắm', 'Bàn làm việc', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 830000.00, 'https://picsum.photos/seed/wengo-hcm-room-61-13/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Két an toàn', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'Minibar', 'Vòi sen đứng', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Mường Thanh Luxury Thủ Dầu Một (Thủ Dầu Một)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-62/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng phố', 620000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng phố rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'Két an toàn', 'Bàn làm việc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 700000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Ban công riêng', 'TV màn hình phẳng', 'Máy pha cà phê', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 1000000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 30 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Máy pha cà phê', 'Vòi sen đứng', 'Dịch vụ phòng 24/7', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Gần hồ bơi', 1270000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Gần hồ bơi rộng 32 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Két an toàn', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 1850000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-5/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 55 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Ban công riêng', 'Minibar', 'Điều hòa nhiệt độ', 'TV màn hình phẳng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Góc yên tĩnh', 2660000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-6/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Góc yên tĩnh rộng 73 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Góc yên tĩnh', 900000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Góc yên tĩnh rộng 20 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng phố', 760000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng phố rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'TV màn hình phẳng', 'Máy pha cà phê', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Tầng cao', 1170000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Tầng cao rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Vòi sen đứng', 'Két an toàn', 'Dịch vụ phòng 24/7', 'Điều hòa nhiệt độ', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Ban công riêng', 1910000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Ban công riêng rộng 39 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Minibar', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Góc yên tĩnh', 1850000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Góc yên tĩnh rộng 42 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Ban công riêng', 'Bàn làm việc', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng phố', 3480000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Hướng phố rộng 63 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng vườn', 4300000.00, 'https://picsum.photos/seed/wengo-hcm-room-62-13/640/420', 2, b'0', b'0', b'1', 'Phòng Suite Hướng vườn rộng 72 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Vòi sen đứng', 'Két an toàn', 'Bồn tắm', 'Ban công riêng', 'Điều hòa nhiệt độ', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Mường Thanh Holiday Thủ Dầu Một (Thủ Dầu Một)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-63/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 700000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Két an toàn', 'Bàn làm việc', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Ban công riêng', 860000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Ban công riêng rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Vòi sen đứng, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Vòi sen đứng', 'TV màn hình phẳng', 'Bàn làm việc', 'Ban công riêng', 'Két an toàn', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Ban công riêng', 1180000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Ban công riêng rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Minibar', 'Dịch vụ phòng 24/7', 'Bàn làm việc', 'Két an toàn', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 1860000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 38 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng', 'Vòi sen đứng', 'Máy pha cà phê', 'Bồn tắm', 'Minibar', 'Két an toàn');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Ban công riêng', 2610000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-5/640/420', 6, b'0', b'0', b'1', 'Phòng Gia đình Ban công riêng rộng 41 m², phù hợp cho tối đa 6 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'Dịch vụ phòng 24/7', 'Bồn tắm', 'Vòi sen đứng', 'Két an toàn', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 2980000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-6/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 60 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Két an toàn', 'Minibar', 'TV màn hình phẳng', 'Máy pha cà phê', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Ban công riêng', 850000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Ban công riêng rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Ban công riêng', 'Bồn tắm', 'Minibar', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 720000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Két an toàn', 'Máy pha cà phê', 'Bồn tắm', 'Minibar', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 1220000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Ban công riêng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Bàn làm việc', 'Vòi sen đứng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Tầng cao', 1250000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Tầng cao rộng 37 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bàn làm việc', 'Minibar', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng', 'Ban công riêng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 1640000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 46 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Vòi sen đứng', 'Máy pha cà phê', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Góc yên tĩnh', 2650000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-12/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Góc yên tĩnh rộng 53 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Điều hòa nhiệt độ', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 970000.00, 'https://picsum.photos/seed/wengo-hcm-room-63-13/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Bồn tắm', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Sài Gòn Thủ Dầu Một Hotel (Thủ Dầu Một)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-64/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 800000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Máy pha cà phê', 'Minibar', 'Bàn làm việc', 'Vòi sen đứng', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 770000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 25 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bàn làm việc', 'Ban công riêng', 'Vòi sen đứng', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 1290000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, TV màn hình phẳng, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'TV màn hình phẳng', 'Bàn làm việc', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'Ban công riêng', 'Minibar');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 1850000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-4/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 33 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Điều hòa nhiệt độ', 'Két an toàn', 'Ban công riêng', 'Vòi sen đứng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Gần hồ bơi', 2780000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-5/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Gần hồ bơi rộng 45 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Dịch vụ phòng 24/7', 'Minibar', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng phố', 3600000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-6/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Hướng phố rộng 66 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Máy pha cà phê cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Máy pha cà phê', 'Minibar', 'Bồn tắm', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng phố', 750000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng phố rộng 26 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, TV màn hình phẳng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'TV màn hình phẳng', 'Bồn tắm', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Hướng vườn', 920000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Hướng vườn rộng 24 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Vòi sen đứng', 'Bồn tắm', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Gần hồ bơi', 1130000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Gần hồ bơi rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Két an toàn', 'TV màn hình phẳng', 'Ban công riêng', 'Điều hòa nhiệt độ');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng phố', 2090000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-10/640/420', 2, b'0', b'0', b'1', 'Phòng Deluxe Hướng phố rộng 33 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Bàn làm việc', 'Ban công riêng', 'Két an toàn', 'Điều hòa nhiệt độ', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 2620000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-11/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 52 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Điều hòa nhiệt độ', 'Máy pha cà phê', 'Dịch vụ phòng 24/7', 'Vòi sen đứng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Hướng vườn', 3700000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-12/640/420', 3, b'0', b'0', b'1', 'Phòng Suite Hướng vườn rộng 72 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Điều hòa nhiệt độ cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Vòi sen đứng', 'Bàn làm việc', 'Két an toàn', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Gần hồ bơi', 2110000.00, 'https://picsum.photos/seed/wengo-hcm-room-64-13/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Gần hồ bơi rộng 35 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Bàn làm việc', 'Két an toàn', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Điều hòa nhiệt độ', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- Công Đoàn Thủ Dầu Một (Thủ Dầu Một)
SET @hotel_id = (SELECT h.id FROM hotels h WHERE h.image = 'https://picsum.photos/seed/wengo-testhotel-65/640/420' AND NOT EXISTS (SELECT 1 FROM rooms r WHERE r.hotel_id = h.id) LIMIT 1);
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Tầng cao', 760000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-1/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Tầng cao rộng 21 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Minibar, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Minibar', 'Vòi sen đứng', 'Bồn tắm', 'TV màn hình phẳng', 'Điều hòa nhiệt độ', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Gần hồ bơi', 870000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-2/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Gần hồ bơi rộng 23 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Bàn làm việc cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Bàn làm việc', 'Vòi sen đứng', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Bồn tắm', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Góc yên tĩnh', 960000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-3/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Góc yên tĩnh rộng 31 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Máy pha cà phê, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Máy pha cà phê', 'Minibar', 'Ban công riêng', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng vườn', 2150000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-4/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng vườn rộng 39 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Ban công riêng, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Ban công riêng', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Vòi sen đứng', 'Minibar', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Hướng phố', 1690000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-5/640/420', 5, b'0', b'0', b'1', 'Phòng Gia đình Hướng phố rộng 50 m², phù hợp cho tối đa 5 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bàn làm việc, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bàn làm việc', 'Vòi sen đứng', 'Bồn tắm', 'Điều hòa nhiệt độ', 'Minibar', 'Dịch vụ phòng 24/7', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Góc yên tĩnh', 3730000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-6/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Góc yên tĩnh rộng 63 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Minibar', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Bàn làm việc');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Standard Hướng phố', 670000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-7/640/420', 2, b'0', b'0', b'1', 'Phòng Standard Hướng phố rộng 22 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_standard, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Dịch vụ phòng 24/7', 'Máy pha cà phê', 'Vòi sen đứng', 'TV màn hình phẳng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Twin Góc yên tĩnh', 810000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-8/640/420', 2, b'0', b'0', b'1', 'Phòng Twin Góc yên tĩnh rộng 28 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Vòi sen đứng cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_twin, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Vòi sen đứng', 'Bàn làm việc', 'Bồn tắm', 'Minibar', 'TV màn hình phẳng', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng phố', 1080000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-9/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng phố rộng 30 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Minibar cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Minibar', 'Máy pha cà phê', 'Dịch vụ phòng 24/7', 'Vòi sen đứng', 'Điều hòa nhiệt độ', 'TV màn hình phẳng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Deluxe Hướng phố', 1670000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-10/640/420', 3, b'0', b'0', b'1', 'Phòng Deluxe Hướng phố rộng 37 m², phù hợp cho tối đa 3 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Dịch vụ phòng 24/7, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_deluxe, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Dịch vụ phòng 24/7', 'Két an toàn', 'Bồn tắm', 'Bàn làm việc', 'TV màn hình phẳng', 'Vòi sen đứng', 'Ban công riêng');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Phòng Gia đình Tầng cao', 1800000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-11/640/420', 4, b'0', b'0', b'1', 'Phòng Gia đình Tầng cao rộng 52 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Két an toàn, Dịch vụ phòng 24/7 cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_family, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Két an toàn', 'Dịch vụ phòng 24/7', 'TV màn hình phẳng', 'Máy pha cà phê', 'Ban công riêng', 'Bồn tắm');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Suite Ban công riêng', 4390000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-12/640/420', 4, b'0', b'0', b'1', 'Phòng Suite Ban công riêng rộng 52 m², phù hợp cho tối đa 4 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Điều hòa nhiệt độ, Bồn tắm cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_suite, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Điều hòa nhiệt độ', 'Bồn tắm', 'Vòi sen đứng', 'Minibar', 'Két an toàn', 'TV màn hình phẳng', 'Dịch vụ phòng 24/7');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by)
  SELECT 'Superior Hướng vườn', 1050000.00, 'https://picsum.photos/seed/wengo-hcm-room-65-13/640/420', 2, b'0', b'0', b'1', 'Phòng Superior Hướng vườn rộng 27 m², phù hợp cho tối đa 2 khách. Không gian hiện đại, đầy đủ tiện nghi với Wifi miễn phí, Bồn tắm, Két an toàn cùng nhiều tiện ích khác đi kèm.', @hotel_id, @rt_superior, NOW(6), 'seed' FROM DUAL WHERE @hotel_id IS NOT NULL;
SET @room_id = IF(@hotel_id IS NULL, NULL, LAST_INSERT_ID());
INSERT INTO amenities_rooms (room_id, amenities_id) SELECT @room_id, id FROM amenities WHERE @room_id IS NOT NULL AND name IN ('Wifi miễn phí', 'Không hút thuốc', 'Bồn tắm', 'Két an toàn', 'Vòi sen đứng', 'Ban công riêng', 'TV màn hình phẳng', 'Máy pha cà phê');
INSERT INTO room_views (room_id, view_id) SELECT @room_id, id FROM views WHERE @room_id IS NOT NULL AND name = 'View thành phố';

-- average_price = mean room price of each hotel in this group (used by hotel search / sort).
UPDATE hotels h
JOIN (SELECT r.hotel_id, AVG(r.price) AS avg_price FROM rooms r GROUP BY r.hotel_id) a ON a.hotel_id = h.id
JOIN wards wd ON wd.id = h.ward_id
SET h.average_price = a.avg_price
WHERE wd.province_id = '79' AND h.image LIKE 'https://picsum.photos/seed/wengo-testhotel-%';

COMMIT;

-- Totals: 35 hotels, 455 rooms.
