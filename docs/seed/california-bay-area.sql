-- Seed: California (Bay Area) — province, 101 Bay Area cities as wards, fictional hotels + rooms.
-- Generated for Mini-OTA. Hotel names/addresses are FICTIONAL; city coordinates are approximate city centers.
-- Prices are in VND (same currency as the rest of the data / Stripe CURRENCY='vnd').
-- IDs: province 'US-CA', wards 'US-CA-001'..'US-CA-101' (no collision with Vietnamese numeric codes).
-- Hotels/rooms use AUTO_INCREMENT ids; rooms are linked via LAST_INSERT_ID().
-- Run ONCE:  mysql -u root -p Mini_OTA < docs/seed/california-bay-area.sql
-- Re-running inserts the hotels/rooms again (province/wards are INSERT IGNORE).
-- Room types are looked up BY NAME (ids differ between databases); missing ones are created.

SET NAMES utf8mb4;
START TRANSACTION;

-- Room types by name — create any that are missing, then read their ids.
INSERT INTO room_types (room_type_name) SELECT 'Standard' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM room_types WHERE room_type_name = 'Standard');
INSERT INTO room_types (room_type_name) SELECT 'Superior' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM room_types WHERE room_type_name = 'Superior');
INSERT INTO room_types (room_type_name) SELECT 'Deluxe' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM room_types WHERE room_type_name = 'Deluxe');
INSERT INTO room_types (room_type_name) SELECT 'Suite' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM room_types WHERE room_type_name = 'Suite');
INSERT INTO room_types (room_type_name) SELECT 'Phòng Gia đình' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM room_types WHERE room_type_name = 'Phòng Gia đình');
INSERT INTO room_types (room_type_name) SELECT 'Twin' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM room_types WHERE room_type_name = 'Twin');
SET @rt_standard = (SELECT MIN(id) FROM room_types WHERE room_type_name = 'Standard');
SET @rt_superior = (SELECT MIN(id) FROM room_types WHERE room_type_name = 'Superior');
SET @rt_deluxe = (SELECT MIN(id) FROM room_types WHERE room_type_name = 'Deluxe');
SET @rt_suite = (SELECT MIN(id) FROM room_types WHERE room_type_name = 'Suite');
SET @rt_family = (SELECT MIN(id) FROM room_types WHERE room_type_name = 'Phòng Gia đình');
SET @rt_twin = (SELECT MIN(id) FROM room_types WHERE room_type_name = 'Twin');

INSERT IGNORE INTO provinces (id, name) VALUES ('US-CA', 'California');

INSERT IGNORE INTO wards (id, name, province_id) VALUES
  ('US-CA-001', 'Alameda', 'US-CA'),
  ('US-CA-002', 'Albany', 'US-CA'),
  ('US-CA-003', 'Berkeley', 'US-CA'),
  ('US-CA-004', 'Dublin', 'US-CA'),
  ('US-CA-005', 'Emeryville', 'US-CA'),
  ('US-CA-006', 'Fremont', 'US-CA'),
  ('US-CA-007', 'Hayward', 'US-CA'),
  ('US-CA-008', 'Livermore', 'US-CA'),
  ('US-CA-009', 'Newark', 'US-CA'),
  ('US-CA-010', 'Oakland', 'US-CA'),
  ('US-CA-011', 'Piedmont', 'US-CA'),
  ('US-CA-012', 'Pleasanton', 'US-CA'),
  ('US-CA-013', 'San Leandro', 'US-CA'),
  ('US-CA-014', 'Union City', 'US-CA'),
  ('US-CA-015', 'Antioch', 'US-CA'),
  ('US-CA-016', 'Brentwood', 'US-CA'),
  ('US-CA-017', 'Clayton', 'US-CA'),
  ('US-CA-018', 'Concord', 'US-CA'),
  ('US-CA-019', 'Danville', 'US-CA'),
  ('US-CA-020', 'El Cerrito', 'US-CA'),
  ('US-CA-021', 'Hercules', 'US-CA'),
  ('US-CA-022', 'Lafayette', 'US-CA'),
  ('US-CA-023', 'Martinez', 'US-CA'),
  ('US-CA-024', 'Moraga', 'US-CA'),
  ('US-CA-025', 'Oakley', 'US-CA'),
  ('US-CA-026', 'Orinda', 'US-CA'),
  ('US-CA-027', 'Pinole', 'US-CA'),
  ('US-CA-028', 'Pittsburg', 'US-CA'),
  ('US-CA-029', 'Pleasant Hill', 'US-CA'),
  ('US-CA-030', 'Richmond', 'US-CA'),
  ('US-CA-031', 'San Pablo', 'US-CA'),
  ('US-CA-032', 'San Ramon', 'US-CA'),
  ('US-CA-033', 'Walnut Creek', 'US-CA'),
  ('US-CA-034', 'Belvedere', 'US-CA'),
  ('US-CA-035', 'Corte Madera', 'US-CA'),
  ('US-CA-036', 'Fairfax', 'US-CA'),
  ('US-CA-037', 'Larkspur', 'US-CA'),
  ('US-CA-038', 'Mill Valley', 'US-CA'),
  ('US-CA-039', 'Novato', 'US-CA'),
  ('US-CA-040', 'Ross', 'US-CA'),
  ('US-CA-041', 'San Anselmo', 'US-CA'),
  ('US-CA-042', 'San Rafael', 'US-CA'),
  ('US-CA-043', 'Sausalito', 'US-CA'),
  ('US-CA-044', 'Tiburon', 'US-CA'),
  ('US-CA-045', 'American Canyon', 'US-CA'),
  ('US-CA-046', 'Calistoga', 'US-CA'),
  ('US-CA-047', 'Napa', 'US-CA'),
  ('US-CA-048', 'St. Helena', 'US-CA'),
  ('US-CA-049', 'Yountville', 'US-CA'),
  ('US-CA-050', 'San Francisco', 'US-CA'),
  ('US-CA-051', 'Atherton', 'US-CA'),
  ('US-CA-052', 'Belmont', 'US-CA'),
  ('US-CA-053', 'Brisbane', 'US-CA'),
  ('US-CA-054', 'Burlingame', 'US-CA'),
  ('US-CA-055', 'Colma', 'US-CA'),
  ('US-CA-056', 'Daly City', 'US-CA'),
  ('US-CA-057', 'East Palo Alto', 'US-CA'),
  ('US-CA-058', 'Foster City', 'US-CA'),
  ('US-CA-059', 'Half Moon Bay', 'US-CA'),
  ('US-CA-060', 'Hillsborough', 'US-CA'),
  ('US-CA-061', 'Menlo Park', 'US-CA'),
  ('US-CA-062', 'Millbrae', 'US-CA'),
  ('US-CA-063', 'Pacifica', 'US-CA'),
  ('US-CA-064', 'Portola Valley', 'US-CA'),
  ('US-CA-065', 'Redwood City', 'US-CA'),
  ('US-CA-066', 'San Bruno', 'US-CA'),
  ('US-CA-067', 'San Carlos', 'US-CA'),
  ('US-CA-068', 'San Mateo', 'US-CA'),
  ('US-CA-069', 'South San Francisco', 'US-CA'),
  ('US-CA-070', 'Woodside', 'US-CA'),
  ('US-CA-071', 'Campbell', 'US-CA'),
  ('US-CA-072', 'Cupertino', 'US-CA'),
  ('US-CA-073', 'Gilroy', 'US-CA'),
  ('US-CA-074', 'Los Altos', 'US-CA'),
  ('US-CA-075', 'Los Altos Hills', 'US-CA'),
  ('US-CA-076', 'Los Gatos', 'US-CA'),
  ('US-CA-077', 'Milpitas', 'US-CA'),
  ('US-CA-078', 'Monte Sereno', 'US-CA'),
  ('US-CA-079', 'Morgan Hill', 'US-CA'),
  ('US-CA-080', 'Mountain View', 'US-CA'),
  ('US-CA-081', 'Palo Alto', 'US-CA'),
  ('US-CA-082', 'San Jose', 'US-CA'),
  ('US-CA-083', 'Santa Clara', 'US-CA'),
  ('US-CA-084', 'Saratoga', 'US-CA'),
  ('US-CA-085', 'Sunnyvale', 'US-CA'),
  ('US-CA-086', 'Benicia', 'US-CA'),
  ('US-CA-087', 'Dixon', 'US-CA'),
  ('US-CA-088', 'Fairfield', 'US-CA'),
  ('US-CA-089', 'Rio Vista', 'US-CA'),
  ('US-CA-090', 'Suisun City', 'US-CA'),
  ('US-CA-091', 'Vacaville', 'US-CA'),
  ('US-CA-092', 'Vallejo', 'US-CA'),
  ('US-CA-093', 'Cloverdale', 'US-CA'),
  ('US-CA-094', 'Cotati', 'US-CA'),
  ('US-CA-095', 'Healdsburg', 'US-CA'),
  ('US-CA-096', 'Petaluma', 'US-CA'),
  ('US-CA-097', 'Rohnert Park', 'US-CA'),
  ('US-CA-098', 'Santa Rosa', 'US-CA'),
  ('US-CA-099', 'Sebastopol', 'US-CA'),
  ('US-CA-100', 'Sonoma', 'US-CA'),
  ('US-CA-101', 'Windsor', 'US-CA');

-- Alameda (Alameda County) — ward US-CA-001
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Alameda Harbor Light Suites', '2717 University Ave, Alameda, CA', 'https://picsum.photos/seed/wengo-ca-hotel-1/640/420', '37.776032', '-122.238067', 'US-CA-001', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 3000000.00, 'https://picsum.photos/seed/wengo-ca-room-1-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in Alameda.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-1-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Alameda.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Garden view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-1-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, garden view, for up to 2 guests in Alameda.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-1-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Alameda.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Albany (Alameda County) — ward US-CA-002
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Albany Oak & Cedar Inn', '3183 Shoreline Dr, Albany, CA', 'https://picsum.photos/seed/wengo-ca-hotel-2/640/420', '37.887226', '-122.307968', 'US-CA-002', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-2-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in Albany.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 2640000.00, 'https://picsum.photos/seed/wengo-ca-room-2-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in Albany.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-2-2/640/420', 2, b'0', b'1', b'0', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Albany.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-2-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Albany.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Pool view', 5700000.00, 'https://picsum.photos/seed/wengo-ca-room-2-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, pool view, for up to 4 guests in Albany.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Berkeley (Alameda County) — ward US-CA-003
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Berkeley Marina Breeze Suites', '4720 Sunset Blvd, Berkeley, CA', 'https://picsum.photos/seed/wengo-ca-hotel-3/640/420', '37.883074', '-122.272689', 'US-CA-003', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-3-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in Berkeley.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Garden view', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-3-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, garden view, for up to 2 guests in Berkeley.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-3-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Berkeley.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-3-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Berkeley.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Berkeley Fogline Hotel', '4590 Harbor Way, Berkeley, CA', 'https://picsum.photos/seed/wengo-ca-hotel-4/640/420', '37.875025', '-122.268240', 'US-CA-003', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Hill view', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-4-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, hill view, for up to 2 guests in Berkeley.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-4-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in Berkeley.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-4-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Berkeley.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-4-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Berkeley.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Hill view', 4560000.00, 'https://picsum.photos/seed/wengo-ca-room-4-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, hill view, for up to 4 guests in Berkeley.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Dublin (Alameda County) — ward US-CA-004
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Dublin Harbor Light Suites', '3691 Shoreline Dr, Dublin, CA', 'https://picsum.photos/seed/wengo-ca-hotel-5/640/420', '37.707396', '-121.924707', 'US-CA-004', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-5-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in Dublin.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 2640000.00, 'https://picsum.photos/seed/wengo-ca-room-5-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Dublin.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-5-2/640/420', 2, b'0', b'1', b'0', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Dublin.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-5-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in Dublin.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Pool view', 4560000.00, 'https://picsum.photos/seed/wengo-ca-room-5-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, pool view, for up to 4 guests in Dublin.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Emeryville (Alameda County) — ward US-CA-005
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Emeryville Harbor Light Suites', '465 Harbor Way, Emeryville, CA', 'https://picsum.photos/seed/wengo-ca-hotel-6/640/420', '37.832415', '-122.290755', 'US-CA-005', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-6-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Emeryville.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-6-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Emeryville.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-6-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, bay view, for up to 2 guests in Emeryville.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-6-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in Emeryville.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Bay view', 4940000.00, 'https://picsum.photos/seed/wengo-ca-room-6-5/640/420', 4, b'0', b'0', b'0', 'Family room, 42 m², two queen beds, bay view, for up to 4 guests in Emeryville.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Hill view', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-6-4/640/420', 3, b'0', b'1', b'1', 'Suite room, 55 m², separate living room, hill view, for up to 3 guests in Emeryville.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Fremont (Alameda County) — ward US-CA-006
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Fremont Oak & Cedar Inn', '311 Main St, Fremont, CA', 'https://picsum.photos/seed/wengo-ca-hotel-7/640/420', '37.548749', '-121.992734', 'US-CA-006', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-7-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in Fremont.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-7-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Fremont.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Hill view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-7-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, hill view, for up to 2 guests in Fremont.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Garden view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-7-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, garden view, for up to 2 guests in Fremont.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Bay view', 4560000.00, 'https://picsum.photos/seed/wengo-ca-room-7-5/640/420', 4, b'0', b'0', b'0', 'Family room, 42 m², two queen beds, bay view, for up to 4 guests in Fremont.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Hayward (Alameda County) — ward US-CA-007
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Hayward Bayside Inn', '3801 Vine St, Hayward, CA', 'https://picsum.photos/seed/wengo-ca-hotel-8/640/420', '37.674913', '-122.088275', 'US-CA-007', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-8-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in Hayward.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-8-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in Hayward.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Private balcony', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-8-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, private balcony, for up to 2 guests in Hayward.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Hill view', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-8-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, hill view, for up to 2 guests in Hayward.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Pool view', 5700000.00, 'https://picsum.photos/seed/wengo-ca-room-8-5/640/420', 4, b'0', b'0', b'0', 'Family room, 42 m², two queen beds, pool view, for up to 4 guests in Hayward.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Private balcony', 7800000.00, 'https://picsum.photos/seed/wengo-ca-room-8-4/640/420', 3, b'0', b'1', b'1', 'Suite room, 55 m², separate living room, private balcony, for up to 3 guests in Hayward.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Livermore (Alameda County) — ward US-CA-008
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Livermore Hilltop Garden Hotel', '1083 University Ave, Livermore, CA', 'https://picsum.photos/seed/wengo-ca-hotel-9/640/420', '37.689018', '-121.760879', 'US-CA-008', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-9-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in Livermore.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-9-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Livermore.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-9-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, bay view, for up to 2 guests in Livermore.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Courtyard', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-9-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, courtyard, for up to 2 guests in Livermore.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Newark (Alameda County) — ward US-CA-009
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Newark Sunset Terrace Hotel', '1856 Broadway, Newark, CA', 'https://picsum.photos/seed/wengo-ca-hotel-10/640/420', '37.524773', '-122.045766', 'US-CA-009', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-10-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in Newark.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-10-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Newark.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-10-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Newark.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-10-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Newark.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Quiet floor', 4940000.00, 'https://picsum.photos/seed/wengo-ca-room-10-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, quiet floor, for up to 4 guests in Newark.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Hill view', 7280000.00, 'https://picsum.photos/seed/wengo-ca-room-10-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, hill view, for up to 3 guests in Newark.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Oakland (Alameda County) — ward US-CA-010
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Oakland Harbor Light Suites', '2026 Main St, Oakland, CA', 'https://picsum.photos/seed/wengo-ca-hotel-11/640/420', '37.799838', '-122.280947', 'US-CA-010', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-11-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Oakland.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-11-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in Oakland.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-11-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Oakland.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-11-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Oakland.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Quiet floor', 4560000.00, 'https://picsum.photos/seed/wengo-ca-room-11-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, quiet floor, for up to 4 guests in Oakland.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite City view', 7280000.00, 'https://picsum.photos/seed/wengo-ca-room-11-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, city view, for up to 3 guests in Oakland.', @hotel_id, @rt_suite, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Oakland Coastal Pines Lodge', '2532 Harbor Way, Oakland, CA', 'https://picsum.photos/seed/wengo-ca-hotel-12/640/420', '37.802399', '-122.269145', 'US-CA-010', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-12-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Oakland.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Garden view', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-12-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, garden view, for up to 2 guests in Oakland.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-12-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, bay view, for up to 2 guests in Oakland.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-12-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in Oakland.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Oakland Redwood Trail Lodge', '3246 Market St, Oakland, CA', 'https://picsum.photos/seed/wengo-ca-hotel-13/640/420', '37.798143', '-122.273096', 'US-CA-010', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-13-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in Oakland.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-13-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Oakland.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-13-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, city view, for up to 2 guests in Oakland.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-13-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Oakland.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Piedmont (Alameda County) — ward US-CA-011
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Piedmont Coastal Pines Lodge', '4630 Main St, Piedmont, CA', 'https://picsum.photos/seed/wengo-ca-hotel-14/640/420', '37.828005', '-122.220529', 'US-CA-011', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-14-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Piedmont.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 2640000.00, 'https://picsum.photos/seed/wengo-ca-room-14-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in Piedmont.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-14-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Piedmont.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-14-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in Piedmont.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Courtyard', 5320000.00, 'https://picsum.photos/seed/wengo-ca-room-14-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, courtyard, for up to 4 guests in Piedmont.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Quiet floor', 7800000.00, 'https://picsum.photos/seed/wengo-ca-room-14-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, quiet floor, for up to 3 guests in Piedmont.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Pleasanton (Alameda County) — ward US-CA-012
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Pleasanton Hilltop Garden Hotel', '4856 El Camino Real, Pleasanton, CA', 'https://picsum.photos/seed/wengo-ca-hotel-15/640/420', '37.654910', '-121.871628', 'US-CA-012', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-15-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in Pleasanton.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 2640000.00, 'https://picsum.photos/seed/wengo-ca-room-15-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Pleasanton.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-15-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Pleasanton.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-15-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Pleasanton.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- San Leandro (Alameda County) — ward US-CA-013
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Leandro Fogline Hotel', '4790 Main St, San Leandro, CA', 'https://picsum.photos/seed/wengo-ca-hotel-16/640/420', '37.735833', '-122.158966', 'US-CA-013', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-16-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in San Leandro.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-16-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in San Leandro.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-16-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in San Leandro.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-16-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in San Leandro.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family City view', 5700000.00, 'https://picsum.photos/seed/wengo-ca-room-16-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, city view, for up to 4 guests in San Leandro.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Bay view', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-16-4/640/420', 3, b'0', b'1', b'1', 'Suite room, 55 m², separate living room, bay view, for up to 3 guests in San Leandro.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Union City (Alameda County) — ward US-CA-014
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Union City Coastal Pines Lodge', '332 Sunset Blvd, Union City, CA', 'https://picsum.photos/seed/wengo-ca-hotel-17/640/420', '37.584201', '-122.039775', 'US-CA-014', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-17-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in Union City.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-17-6/640/420', 2, b'0', b'1', b'0', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in Union City.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-17-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Union City.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Hill view', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-17-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, hill view, for up to 2 guests in Union City.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Quiet floor', 5700000.00, 'https://picsum.photos/seed/wengo-ca-room-17-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, quiet floor, for up to 4 guests in Union City.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Courtyard', 7280000.00, 'https://picsum.photos/seed/wengo-ca-room-17-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, courtyard, for up to 3 guests in Union City.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Antioch (Contra Costa County) — ward US-CA-015
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Antioch Sunset Terrace Hotel', '2927 Oak Ave, Antioch, CA', 'https://picsum.photos/seed/wengo-ca-hotel-18/640/420', '37.994557', '-121.794389', 'US-CA-015', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-18-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Antioch.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-18-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in Antioch.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-18-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Antioch.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-18-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Antioch.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Quiet floor', 5700000.00, 'https://picsum.photos/seed/wengo-ca-room-18-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, quiet floor, for up to 4 guests in Antioch.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Brentwood (Contra Costa County) — ward US-CA-016
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Brentwood Vista Point Hotel', '1364 Lincoln Ave, Brentwood, CA', 'https://picsum.photos/seed/wengo-ca-hotel-19/640/420', '37.937633', '-121.692036', 'US-CA-016', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Hill view', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-19-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, hill view, for up to 2 guests in Brentwood.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-19-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in Brentwood.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Private balcony', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-19-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, private balcony, for up to 2 guests in Brentwood.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Garden view', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-19-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, garden view, for up to 2 guests in Brentwood.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Clayton (Contra Costa County) — ward US-CA-017
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Clayton Marina Breeze Suites', '3372 Main St, Clayton, CA', 'https://picsum.photos/seed/wengo-ca-hotel-20/640/420', '37.942194', '-121.939900', 'US-CA-017', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-20-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Clayton.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-20-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in Clayton.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Hill view', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-20-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, hill view, for up to 2 guests in Clayton.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-20-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in Clayton.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Hill view', 5700000.00, 'https://picsum.photos/seed/wengo-ca-room-20-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, hill view, for up to 4 guests in Clayton.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Concord (Contra Costa County) — ward US-CA-018
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Concord Bayside Inn', '407 Harbor Way, Concord, CA', 'https://picsum.photos/seed/wengo-ca-hotel-21/640/420', '37.971277', '-122.040200', 'US-CA-018', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-21-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Concord.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-21-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in Concord.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-21-2/640/420', 2, b'0', b'1', b'0', 'Superior room, 28 m², city view, city view, for up to 2 guests in Concord.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-21-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Concord.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Private balcony', 4560000.00, 'https://picsum.photos/seed/wengo-ca-room-21-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, private balcony, for up to 4 guests in Concord.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Danville (Contra Costa County) — ward US-CA-019
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Danville Bay Lantern Inn', '4925 University Ave, Danville, CA', 'https://picsum.photos/seed/wengo-ca-hotel-22/640/420', '37.812798', '-122.011221', 'US-CA-019', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-22-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in Danville.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-22-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in Danville.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-22-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Danville.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-22-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Danville.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family City view', 5700000.00, 'https://picsum.photos/seed/wengo-ca-room-22-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, city view, for up to 4 guests in Danville.', @hotel_id, @rt_family, NOW(6), 'seed');

-- El Cerrito (Contra Costa County) — ward US-CA-020
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('El Cerrito Hilltop Garden Hotel', '1728 Park Ave, El Cerrito, CA', 'https://picsum.photos/seed/wengo-ca-hotel-23/640/420', '37.910667', '-122.302586', 'US-CA-020', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-23-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in El Cerrito.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Garden view', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-23-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, garden view, for up to 2 guests in El Cerrito.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-23-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in El Cerrito.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-23-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in El Cerrito.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Bay view', 5320000.00, 'https://picsum.photos/seed/wengo-ca-room-23-5/640/420', 4, b'0', b'0', b'0', 'Family room, 42 m², two queen beds, bay view, for up to 4 guests in El Cerrito.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Hercules (Contra Costa County) — ward US-CA-021
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Hercules Redwood Trail Lodge', '4364 Vine St, Hercules, CA', 'https://picsum.photos/seed/wengo-ca-hotel-24/640/420', '38.014388', '-122.298047', 'US-CA-021', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-24-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in Hercules.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-24-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in Hercules.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-24-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Hercules.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-24-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Hercules.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Courtyard', 4940000.00, 'https://picsum.photos/seed/wengo-ca-room-24-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, courtyard, for up to 4 guests in Hercules.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Bay view', 6760000.00, 'https://picsum.photos/seed/wengo-ca-room-24-4/640/420', 3, b'0', b'1', b'0', 'Suite room, 55 m², separate living room, bay view, for up to 3 guests in Hercules.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Lafayette (Contra Costa County) — ward US-CA-022
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Lafayette Bay Lantern Inn', '4793 Main St, Lafayette, CA', 'https://picsum.photos/seed/wengo-ca-hotel-25/640/420', '37.893044', '-122.109230', 'US-CA-022', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-25-1/640/420', 2, b'0', b'1', b'0', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Lafayette.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-25-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in Lafayette.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-25-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, city view, for up to 2 guests in Lafayette.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-25-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Lafayette.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Garden view', 5700000.00, 'https://picsum.photos/seed/wengo-ca-room-25-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, garden view, for up to 4 guests in Lafayette.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Martinez (Contra Costa County) — ward US-CA-023
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Martinez Oak & Cedar Inn', '1293 Shoreline Dr, Martinez, CA', 'https://picsum.photos/seed/wengo-ca-hotel-26/640/420', '38.019598', '-122.134800', 'US-CA-023', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-26-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in Martinez.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-26-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in Martinez.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-26-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Martinez.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-26-3/640/420', 2, b'0', b'1', b'0', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in Martinez.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Moraga (Contra Costa County) — ward US-CA-024
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Moraga Vista Point Hotel', '3150 Bay St, Moraga, CA', 'https://picsum.photos/seed/wengo-ca-hotel-27/640/420', '37.835761', '-122.120810', 'US-CA-024', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Hill view', 3000000.00, 'https://picsum.photos/seed/wengo-ca-room-27-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, hill view, for up to 2 guests in Moraga.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-27-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in Moraga.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-27-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Moraga.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Courtyard', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-27-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, courtyard, for up to 2 guests in Moraga.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Bay view', 4560000.00, 'https://picsum.photos/seed/wengo-ca-room-27-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, bay view, for up to 4 guests in Moraga.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Courtyard', 7800000.00, 'https://picsum.photos/seed/wengo-ca-room-27-4/640/420', 3, b'0', b'1', b'0', 'Suite room, 55 m², separate living room, courtyard, for up to 3 guests in Moraga.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Oakley (Contra Costa County) — ward US-CA-025
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Oakley Bay Lantern Inn', '2301 El Camino Real, Oakley, CA', 'https://picsum.photos/seed/wengo-ca-hotel-28/640/420', '38.003139', '-121.714941', 'US-CA-025', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-28-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in Oakley.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 2640000.00, 'https://picsum.photos/seed/wengo-ca-room-28-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in Oakley.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-28-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Oakley.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-28-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Oakley.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Garden view', 5700000.00, 'https://picsum.photos/seed/wengo-ca-room-28-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, garden view, for up to 4 guests in Oakley.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Orinda (Contra Costa County) — ward US-CA-026
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Orinda Redwood Trail Lodge', '4444 Oak Ave, Orinda, CA', 'https://picsum.photos/seed/wengo-ca-hotel-29/640/420', '37.884626', '-122.184578', 'US-CA-026', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-29-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in Orinda.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Garden view', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-29-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, garden view, for up to 2 guests in Orinda.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-29-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Orinda.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-29-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Orinda.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Pinole (Contra Costa County) — ward US-CA-027
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Pinole Coastal Pines Lodge', '4480 Vine St, Pinole, CA', 'https://picsum.photos/seed/wengo-ca-hotel-30/640/420', '37.998519', '-122.287575', 'US-CA-027', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-30-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in Pinole.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-30-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in Pinole.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-30-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Pinole.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-30-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Pinole.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Bay view', 5700000.00, 'https://picsum.photos/seed/wengo-ca-room-30-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, bay view, for up to 4 guests in Pinole.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Pool view', 7800000.00, 'https://picsum.photos/seed/wengo-ca-room-30-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, pool view, for up to 3 guests in Pinole.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Pittsburg (Contra Costa County) — ward US-CA-028
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Pittsburg Vista Point Hotel', '3251 Shoreline Dr, Pittsburg, CA', 'https://picsum.photos/seed/wengo-ca-hotel-31/640/420', '38.016817', '-121.885530', 'US-CA-028', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-31-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Pittsburg.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 2640000.00, 'https://picsum.photos/seed/wengo-ca-room-31-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Pittsburg.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-31-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, bay view, for up to 2 guests in Pittsburg.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Garden view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-31-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, garden view, for up to 2 guests in Pittsburg.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Pleasant Hill (Contra Costa County) — ward US-CA-029
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Pleasant Hill Harbor Light Suites', '3507 Market St, Pleasant Hill, CA', 'https://picsum.photos/seed/wengo-ca-hotel-32/640/420', '37.959434', '-122.066936', 'US-CA-029', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-32-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Pleasant Hill.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Garden view', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-32-6/640/420', 2, b'0', b'1', b'0', 'Twin room, 24 m², two single beds, garden view, for up to 2 guests in Pleasant Hill.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-32-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Pleasant Hill.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-32-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Pleasant Hill.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Richmond (Contra Costa County) — ward US-CA-030
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Richmond Silver Fern Suites', '3925 Vine St, Richmond, CA', 'https://picsum.photos/seed/wengo-ca-hotel-33/640/420', '37.946582', '-122.344668', 'US-CA-030', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 3000000.00, 'https://picsum.photos/seed/wengo-ca-room-33-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in Richmond.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Garden view', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-33-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, garden view, for up to 2 guests in Richmond.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-33-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, city view, for up to 2 guests in Richmond.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-33-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in Richmond.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- San Pablo (Contra Costa County) — ward US-CA-031
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Pablo Oak & Cedar Inn', '1970 University Ave, San Pablo, CA', 'https://picsum.photos/seed/wengo-ca-hotel-34/640/420', '37.959532', '-122.355401', 'US-CA-031', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 3000000.00, 'https://picsum.photos/seed/wengo-ca-room-34-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in San Pablo.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-34-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in San Pablo.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-34-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in San Pablo.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-34-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in San Pablo.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- San Ramon (Contra Costa County) — ward US-CA-032
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Ramon Silver Fern Suites', '1167 Broadway, San Ramon, CA', 'https://picsum.photos/seed/wengo-ca-hotel-35/640/420', '37.788604', '-121.971305', 'US-CA-032', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-35-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in San Ramon.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 2640000.00, 'https://picsum.photos/seed/wengo-ca-room-35-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in San Ramon.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-35-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in San Ramon.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-35-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in San Ramon.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Private balcony', 4940000.00, 'https://picsum.photos/seed/wengo-ca-room-35-5/640/420', 4, b'0', b'1', b'0', 'Family room, 42 m², two queen beds, private balcony, for up to 4 guests in San Ramon.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Walnut Creek (Contra Costa County) — ward US-CA-033
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Walnut Creek Fogline Hotel', '4971 Grand Ave, Walnut Creek, CA', 'https://picsum.photos/seed/wengo-ca-hotel-36/640/420', '37.911930', '-122.053347', 'US-CA-033', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-36-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Walnut Creek.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-36-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in Walnut Creek.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-36-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Walnut Creek.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-36-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Walnut Creek.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Belvedere (Marin County) — ward US-CA-034
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Belvedere Redwood Trail Lodge', '2648 Bay St, Belvedere, CA', 'https://picsum.photos/seed/wengo-ca-hotel-37/640/420', '37.870485', '-122.470351', 'US-CA-034', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-37-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Belvedere.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 4220000.00, 'https://picsum.photos/seed/wengo-ca-room-37-6/640/420', 2, b'0', b'1', b'0', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Belvedere.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-37-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Belvedere.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 7680000.00, 'https://picsum.photos/seed/wengo-ca-room-37-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Belvedere.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Private balcony', 9120000.00, 'https://picsum.photos/seed/wengo-ca-room-37-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, private balcony, for up to 4 guests in Belvedere.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Corte Madera (Marin County) — ward US-CA-035
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Corte Madera Fogline Hotel', '2665 Vine St, Corte Madera, CA', 'https://picsum.photos/seed/wengo-ca-hotel-38/640/420', '37.917536', '-122.524802', 'US-CA-035', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-38-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in Corte Madera.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 3720000.00, 'https://picsum.photos/seed/wengo-ca-room-38-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Corte Madera.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 4060000.00, 'https://picsum.photos/seed/wengo-ca-room-38-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, bay view, for up to 2 guests in Corte Madera.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-38-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Corte Madera.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Fairfax (Marin County) — ward US-CA-036
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Fairfax Redwood Trail Lodge', '4509 Market St, Fairfax, CA', 'https://picsum.photos/seed/wengo-ca-hotel-39/640/420', '37.991747', '-122.592557', 'US-CA-036', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-39-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in Fairfax.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 4000000.00, 'https://picsum.photos/seed/wengo-ca-room-39-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in Fairfax.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 5070000.00, 'https://picsum.photos/seed/wengo-ca-room-39-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, bay view, for up to 2 guests in Fairfax.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-39-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Fairfax.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Quiet floor', 6920000.00, 'https://picsum.photos/seed/wengo-ca-room-39-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, quiet floor, for up to 4 guests in Fairfax.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Larkspur (Marin County) — ward US-CA-037
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Larkspur Silver Fern Suites', '4481 Sunset Blvd, Larkspur, CA', 'https://picsum.photos/seed/wengo-ca-hotel-40/640/420', '37.942006', '-122.524586', 'US-CA-037', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-40-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Larkspur.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-40-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in Larkspur.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 4390000.00, 'https://picsum.photos/seed/wengo-ca-room-40-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Larkspur.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-40-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Larkspur.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Hill view', 7410000.00, 'https://picsum.photos/seed/wengo-ca-room-40-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, hill view, for up to 4 guests in Larkspur.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Mill Valley (Marin County) — ward US-CA-038
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Mill Valley Redwood Trail Lodge', '1652 Park Ave, Mill Valley, CA', 'https://picsum.photos/seed/wengo-ca-hotel-41/640/420', '37.894746', '-122.554970', 'US-CA-038', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-41-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in Mill Valley.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 4220000.00, 'https://picsum.photos/seed/wengo-ca-room-41-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in Mill Valley.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-41-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, city view, for up to 2 guests in Mill Valley.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 7680000.00, 'https://picsum.photos/seed/wengo-ca-room-41-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in Mill Valley.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Novato (Marin County) — ward US-CA-039
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Novato Harbor Light Suites', '1662 Vine St, Novato, CA', 'https://picsum.photos/seed/wengo-ca-hotel-42/640/420', '38.114546', '-122.561063', 'US-CA-039', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-42-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in Novato.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-42-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Novato.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Hill view', 4390000.00, 'https://picsum.photos/seed/wengo-ca-room-42-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, hill view, for up to 2 guests in Novato.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Hill view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-42-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, hill view, for up to 2 guests in Novato.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Pool view', 6920000.00, 'https://picsum.photos/seed/wengo-ca-room-42-5/640/420', 4, b'0', b'0', b'0', 'Family room, 42 m², two queen beds, pool view, for up to 4 guests in Novato.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Ross (Marin County) — ward US-CA-040
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Ross Marina Breeze Suites', '1586 Market St, Ross, CA', 'https://picsum.photos/seed/wengo-ca-hotel-43/640/420', '37.965767', '-122.560862', 'US-CA-040', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-43-1/640/420', 2, b'0', b'1', b'0', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in Ross.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 3720000.00, 'https://picsum.photos/seed/wengo-ca-room-43-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in Ross.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Private balcony', 5070000.00, 'https://picsum.photos/seed/wengo-ca-room-43-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, private balcony, for up to 2 guests in Ross.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-43-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Ross.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Private balcony', 6920000.00, 'https://picsum.photos/seed/wengo-ca-room-43-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, private balcony, for up to 4 guests in Ross.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Private balcony', 8790000.00, 'https://picsum.photos/seed/wengo-ca-room-43-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, private balcony, for up to 3 guests in Ross.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- San Anselmo (Marin County) — ward US-CA-041
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Anselmo Coastal Pines Lodge', '4421 Market St, San Anselmo, CA', 'https://picsum.photos/seed/wengo-ca-hotel-44/640/420', '37.968673', '-122.560268', 'US-CA-041', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-44-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in San Anselmo.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 3720000.00, 'https://picsum.photos/seed/wengo-ca-room-44-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in San Anselmo.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 4390000.00, 'https://picsum.photos/seed/wengo-ca-room-44-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in San Anselmo.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-44-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in San Anselmo.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family City view', 6420000.00, 'https://picsum.photos/seed/wengo-ca-room-44-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, city view, for up to 4 guests in San Anselmo.', @hotel_id, @rt_family, NOW(6), 'seed');

-- San Rafael (Marin County) — ward US-CA-042
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Rafael Oak & Cedar Inn', '1105 Grand Ave, San Rafael, CA', 'https://picsum.photos/seed/wengo-ca-hotel-45/640/420', '37.969575', '-122.527573', 'US-CA-042', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-45-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in San Rafael.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-45-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in San Rafael.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 4060000.00, 'https://picsum.photos/seed/wengo-ca-room-45-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in San Rafael.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-45-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in San Rafael.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Hill view', 7410000.00, 'https://picsum.photos/seed/wengo-ca-room-45-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, hill view, for up to 4 guests in San Rafael.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Private balcony', 8110000.00, 'https://picsum.photos/seed/wengo-ca-room-45-4/640/420', 3, b'0', b'1', b'1', 'Suite room, 55 m², separate living room, private balcony, for up to 3 guests in San Rafael.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Sausalito (Marin County) — ward US-CA-043
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Sausalito Fogline Hotel', '3245 El Camino Real, Sausalito, CA', 'https://picsum.photos/seed/wengo-ca-hotel-46/640/420', '37.869048', '-122.474439', 'US-CA-043', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-46-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in Sausalito.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 4220000.00, 'https://picsum.photos/seed/wengo-ca-room-46-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in Sausalito.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-46-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Sausalito.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 7170000.00, 'https://picsum.photos/seed/wengo-ca-room-46-3/640/420', 2, b'0', b'1', b'0', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Sausalito.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Courtyard', 7300000.00, 'https://picsum.photos/seed/wengo-ca-room-46-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, courtyard, for up to 4 guests in Sausalito.', @hotel_id, @rt_family, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Sausalito Harbor Light Suites', '688 Broadway, Sausalito, CA', 'https://picsum.photos/seed/wengo-ca-hotel-47/640/420', '37.868085', '-122.480003', 'US-CA-043', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-47-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in Sausalito.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 4930000.00, 'https://picsum.photos/seed/wengo-ca-room-47-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in Sausalito.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-47-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Sausalito.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 7170000.00, 'https://picsum.photos/seed/wengo-ca-room-47-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in Sausalito.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Tiburon (Marin County) — ward US-CA-044
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Tiburon Coastal Pines Lodge', '3353 Shoreline Dr, Tiburon, CA', 'https://picsum.photos/seed/wengo-ca-hotel-48/640/420', '37.862672', '-122.457719', 'US-CA-044', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Hill view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-48-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, hill view, for up to 2 guests in Tiburon.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 4930000.00, 'https://picsum.photos/seed/wengo-ca-room-48-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in Tiburon.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-48-2/640/420', 2, b'0', b'1', b'0', 'Superior room, 28 m², city view, bay view, for up to 2 guests in Tiburon.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 6660000.00, 'https://picsum.photos/seed/wengo-ca-room-48-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Tiburon.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Private balcony', 7300000.00, 'https://picsum.photos/seed/wengo-ca-room-48-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, private balcony, for up to 4 guests in Tiburon.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Hill view', 9980000.00, 'https://picsum.photos/seed/wengo-ca-room-48-4/640/420', 3, b'0', b'0', b'0', 'Suite room, 55 m², separate living room, hill view, for up to 3 guests in Tiburon.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- American Canyon (Napa County) — ward US-CA-045
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('American Canyon Bayside Inn', '3106 Broadway, American Canyon, CA', 'https://picsum.photos/seed/wengo-ca-hotel-49/640/420', '38.178981', '-122.266165', 'US-CA-045', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-49-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in American Canyon.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Garden view', 2640000.00, 'https://picsum.photos/seed/wengo-ca-room-49-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, garden view, for up to 2 guests in American Canyon.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-49-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in American Canyon.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-49-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in American Canyon.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Calistoga (Napa County) — ward US-CA-046
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Calistoga Hilltop Garden Hotel', '3074 Mission Blvd, Calistoga, CA', 'https://picsum.photos/seed/wengo-ca-hotel-50/640/420', '38.571304', '-122.587428', 'US-CA-046', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-50-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in Calistoga.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 4220000.00, 'https://picsum.photos/seed/wengo-ca-room-50-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in Calistoga.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-50-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Calistoga.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 6660000.00, 'https://picsum.photos/seed/wengo-ca-room-50-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in Calistoga.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Garden view', 7900000.00, 'https://picsum.photos/seed/wengo-ca-room-50-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, garden view, for up to 4 guests in Calistoga.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Napa (Napa County) — ward US-CA-047
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Napa Bay Lantern Inn', '3494 Oak Ave, Napa, CA', 'https://picsum.photos/seed/wengo-ca-hotel-51/640/420', '38.296991', '-122.292085', 'US-CA-047', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-51-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in Napa.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 4580000.00, 'https://picsum.photos/seed/wengo-ca-room-51-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in Napa.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-51-2/640/420', 2, b'0', b'1', b'0', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Napa.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Garden view', 7170000.00, 'https://picsum.photos/seed/wengo-ca-room-51-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, garden view, for up to 2 guests in Napa.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Napa Marina Breeze Suites', '2838 University Ave, Napa, CA', 'https://picsum.photos/seed/wengo-ca-hotel-52/640/420', '38.303402', '-122.293647', 'US-CA-047', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-52-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in Napa.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 4930000.00, 'https://picsum.photos/seed/wengo-ca-room-52-6/640/420', 2, b'0', b'1', b'0', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in Napa.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-52-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Napa.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 7680000.00, 'https://picsum.photos/seed/wengo-ca-room-52-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Napa.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family City view', 9120000.00, 'https://picsum.photos/seed/wengo-ca-room-52-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, city view, for up to 4 guests in Napa.', @hotel_id, @rt_family, NOW(6), 'seed');

-- St. Helena (Napa County) — ward US-CA-048
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('St. Helena Marina Breeze Suites', '1085 Shoreline Dr, St. Helena, CA', 'https://picsum.photos/seed/wengo-ca-hotel-53/640/420', '38.515169', '-122.461609', 'US-CA-048', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-53-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in St. Helena.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 4930000.00, 'https://picsum.photos/seed/wengo-ca-room-53-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in St. Helena.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-53-2/640/420', 2, b'0', b'1', b'0', 'Superior room, 28 m², city view, city view, for up to 2 guests in St. Helena.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 7170000.00, 'https://picsum.photos/seed/wengo-ca-room-53-3/640/420', 2, b'0', b'1', b'0', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in St. Helena.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Yountville (Napa County) — ward US-CA-049
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Yountville Bay Lantern Inn', '1183 Vine St, Yountville, CA', 'https://picsum.photos/seed/wengo-ca-hotel-54/640/420', '38.394374', '-122.358348', 'US-CA-049', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-54-1/640/420', 2, b'0', b'1', b'0', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Yountville.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 4580000.00, 'https://picsum.photos/seed/wengo-ca-room-54-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Yountville.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-54-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Yountville.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 7170000.00, 'https://picsum.photos/seed/wengo-ca-room-54-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Yountville.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- San Francisco (San Francisco County) — ward US-CA-050
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Francisco Vista Point Hotel', '2809 University Ave, San Francisco, CA', 'https://picsum.photos/seed/wengo-ca-hotel-55/640/420', '37.765033', '-122.426731', 'US-CA-050', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-55-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in San Francisco.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 4930000.00, 'https://picsum.photos/seed/wengo-ca-room-55-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in San Francisco.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-55-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, pool view, for up to 2 guests in San Francisco.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 6140000.00, 'https://picsum.photos/seed/wengo-ca-room-55-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in San Francisco.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Pool view', 8510000.00, 'https://picsum.photos/seed/wengo-ca-room-55-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, pool view, for up to 4 guests in San Francisco.', @hotel_id, @rt_family, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Francisco Hilltop Garden Hotel', '4403 University Ave, San Francisco, CA', 'https://picsum.photos/seed/wengo-ca-hotel-56/640/420', '37.773256', '-122.423854', 'US-CA-050', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-56-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in San Francisco.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 4580000.00, 'https://picsum.photos/seed/wengo-ca-room-56-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in San Francisco.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-56-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in San Francisco.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 7170000.00, 'https://picsum.photos/seed/wengo-ca-room-56-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in San Francisco.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Francisco Oak & Cedar Inn', '4040 El Camino Real, San Francisco, CA', 'https://picsum.photos/seed/wengo-ca-hotel-57/640/420', '37.773935', '-122.418973', 'US-CA-050', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-57-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in San Francisco.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 4580000.00, 'https://picsum.photos/seed/wengo-ca-room-57-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in San Francisco.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-57-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in San Francisco.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 6140000.00, 'https://picsum.photos/seed/wengo-ca-room-57-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in San Francisco.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family City view', 8510000.00, 'https://picsum.photos/seed/wengo-ca-room-57-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, city view, for up to 4 guests in San Francisco.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Pool view', 9980000.00, 'https://picsum.photos/seed/wengo-ca-room-57-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, pool view, for up to 3 guests in San Francisco.', @hotel_id, @rt_suite, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Francisco Harbor Light Suites', '3734 Harbor Way, San Francisco, CA', 'https://picsum.photos/seed/wengo-ca-hotel-58/640/420', '37.764121', '-122.413349', 'US-CA-050', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-58-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in San Francisco.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 5280000.00, 'https://picsum.photos/seed/wengo-ca-room-58-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in San Francisco.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-58-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in San Francisco.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Garden view', 7680000.00, 'https://picsum.photos/seed/wengo-ca-room-58-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, garden view, for up to 2 guests in San Francisco.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Garden view', 7300000.00, 'https://picsum.photos/seed/wengo-ca-room-58-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, garden view, for up to 4 guests in San Francisco.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Garden view', 9980000.00, 'https://picsum.photos/seed/wengo-ca-room-58-4/640/420', 3, b'0', b'1', b'1', 'Suite room, 55 m², separate living room, garden view, for up to 3 guests in San Francisco.', @hotel_id, @rt_suite, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Francisco Marina Breeze Suites', '418 Main St, San Francisco, CA', 'https://picsum.photos/seed/wengo-ca-hotel-59/640/420', '37.783291', '-122.431265', 'US-CA-050', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-59-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in San Francisco.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 4220000.00, 'https://picsum.photos/seed/wengo-ca-room-59-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in San Francisco.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-59-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in San Francisco.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 6140000.00, 'https://picsum.photos/seed/wengo-ca-room-59-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in San Francisco.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Francisco Redwood Trail Lodge', '446 University Ave, San Francisco, CA', 'https://picsum.photos/seed/wengo-ca-hotel-60/640/420', '37.779806', '-122.412624', 'US-CA-050', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-60-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in San Francisco.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 4580000.00, 'https://picsum.photos/seed/wengo-ca-room-60-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in San Francisco.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-60-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in San Francisco.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Courtyard', 7680000.00, 'https://picsum.photos/seed/wengo-ca-room-60-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, courtyard, for up to 2 guests in San Francisco.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Pool view', 7300000.00, 'https://picsum.photos/seed/wengo-ca-room-60-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, pool view, for up to 4 guests in San Francisco.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Garden view', 10820000.00, 'https://picsum.photos/seed/wengo-ca-room-60-4/640/420', 3, b'0', b'0', b'0', 'Suite room, 55 m², separate living room, garden view, for up to 3 guests in San Francisco.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Atherton (San Mateo County) — ward US-CA-051
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Atherton Sunset Terrace Hotel', '969 Sunset Blvd, Atherton, CA', 'https://picsum.photos/seed/wengo-ca-hotel-61/640/420', '37.456308', '-122.198065', 'US-CA-051', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Hill view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-61-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, hill view, for up to 2 guests in Atherton.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 4220000.00, 'https://picsum.photos/seed/wengo-ca-room-61-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in Atherton.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-61-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Atherton.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 7170000.00, 'https://picsum.photos/seed/wengo-ca-room-61-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in Atherton.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Belmont (San Mateo County) — ward US-CA-052
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Belmont Redwood Trail Lodge', '846 Bay St, Belmont, CA', 'https://picsum.photos/seed/wengo-ca-hotel-62/640/420', '37.514590', '-122.276875', 'US-CA-052', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-62-1/640/420', 2, b'0', b'1', b'0', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in Belmont.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-62-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Belmont.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 4060000.00, 'https://picsum.photos/seed/wengo-ca-room-62-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, bay view, for up to 2 guests in Belmont.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-62-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in Belmont.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Bay view', 6920000.00, 'https://picsum.photos/seed/wengo-ca-room-62-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, bay view, for up to 4 guests in Belmont.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Private balcony', 8790000.00, 'https://picsum.photos/seed/wengo-ca-room-62-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, private balcony, for up to 3 guests in Belmont.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Brisbane (San Mateo County) — ward US-CA-053
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Brisbane Hilltop Garden Hotel', '306 Harbor Way, Brisbane, CA', 'https://picsum.photos/seed/wengo-ca-hotel-63/640/420', '37.689896', '-122.392764', 'US-CA-053', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-63-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Brisbane.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Garden view', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-63-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, garden view, for up to 2 guests in Brisbane.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Garden view', 5070000.00, 'https://picsum.photos/seed/wengo-ca-room-63-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, garden view, for up to 2 guests in Brisbane.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Garden view', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-63-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, garden view, for up to 2 guests in Brisbane.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Quiet floor', 6420000.00, 'https://picsum.photos/seed/wengo-ca-room-63-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, quiet floor, for up to 4 guests in Brisbane.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Hill view', 8790000.00, 'https://picsum.photos/seed/wengo-ca-room-63-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, hill view, for up to 3 guests in Brisbane.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Burlingame (San Mateo County) — ward US-CA-054
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Burlingame Coastal Pines Lodge', '3932 Market St, Burlingame, CA', 'https://picsum.photos/seed/wengo-ca-hotel-64/640/420', '37.588780', '-122.362669', 'US-CA-054', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-64-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in Burlingame.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 4000000.00, 'https://picsum.photos/seed/wengo-ca-room-64-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in Burlingame.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 4390000.00, 'https://picsum.photos/seed/wengo-ca-room-64-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, city view, for up to 2 guests in Burlingame.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Hill view', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-64-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, hill view, for up to 2 guests in Burlingame.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Colma (San Mateo County) — ward US-CA-055
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Colma Hilltop Garden Hotel', '2521 Harbor Way, Colma, CA', 'https://picsum.photos/seed/wengo-ca-hotel-65/640/420', '37.674390', '-122.464056', 'US-CA-055', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-65-1/640/420', 2, b'0', b'1', b'0', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in Colma.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 3430000.00, 'https://picsum.photos/seed/wengo-ca-room-65-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in Colma.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 5070000.00, 'https://picsum.photos/seed/wengo-ca-room-65-2/640/420', 2, b'0', b'1', b'0', 'Superior room, 28 m², city view, city view, for up to 2 guests in Colma.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-65-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Colma.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Pool view', 5930000.00, 'https://picsum.photos/seed/wengo-ca-room-65-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, pool view, for up to 4 guests in Colma.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Daly City (San Mateo County) — ward US-CA-056
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Daly City Fogline Hotel', '1954 Mission Blvd, Daly City, CA', 'https://picsum.photos/seed/wengo-ca-hotel-66/640/420', '37.691017', '-122.480455', 'US-CA-056', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-66-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Daly City.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 3430000.00, 'https://picsum.photos/seed/wengo-ca-room-66-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Daly City.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 4060000.00, 'https://picsum.photos/seed/wengo-ca-room-66-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Daly City.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-66-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Daly City.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Garden view', 6920000.00, 'https://picsum.photos/seed/wengo-ca-room-66-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, garden view, for up to 4 guests in Daly City.', @hotel_id, @rt_family, NOW(6), 'seed');

-- East Palo Alto (San Mateo County) — ward US-CA-057
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('East Palo Alto Silver Fern Suites', '1065 Oak Ave, East Palo Alto, CA', 'https://picsum.photos/seed/wengo-ca-hotel-67/640/420', '37.463338', '-122.131578', 'US-CA-057', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-67-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in East Palo Alto.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 3430000.00, 'https://picsum.photos/seed/wengo-ca-room-67-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in East Palo Alto.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 4390000.00, 'https://picsum.photos/seed/wengo-ca-room-67-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, bay view, for up to 2 guests in East Palo Alto.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Garden view', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-67-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, garden view, for up to 2 guests in East Palo Alto.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Garden view', 6420000.00, 'https://picsum.photos/seed/wengo-ca-room-67-5/640/420', 4, b'0', b'1', b'0', 'Family room, 42 m², two queen beds, garden view, for up to 4 guests in East Palo Alto.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Hill view', 8790000.00, 'https://picsum.photos/seed/wengo-ca-room-67-4/640/420', 3, b'0', b'0', b'0', 'Suite room, 55 m², separate living room, hill view, for up to 3 guests in East Palo Alto.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Foster City (San Mateo County) — ward US-CA-058
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Foster City Redwood Trail Lodge', '3901 Lincoln Ave, Foster City, CA', 'https://picsum.photos/seed/wengo-ca-hotel-68/640/420', '37.555996', '-122.276161', 'US-CA-058', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-68-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Foster City.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 4000000.00, 'https://picsum.photos/seed/wengo-ca-room-68-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Foster City.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 5070000.00, 'https://picsum.photos/seed/wengo-ca-room-68-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, bay view, for up to 2 guests in Foster City.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Garden view', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-68-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, garden view, for up to 2 guests in Foster City.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Half Moon Bay (San Mateo County) — ward US-CA-059
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Half Moon Bay Bay Lantern Inn', '4115 El Camino Real, Half Moon Bay, CA', 'https://picsum.photos/seed/wengo-ca-hotel-69/640/420', '37.457723', '-122.425416', 'US-CA-059', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Hill view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-69-1/640/420', 2, b'0', b'1', b'0', 'Standard room, 22 m², queen bed, hill view, for up to 2 guests in Half Moon Bay.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 4220000.00, 'https://picsum.photos/seed/wengo-ca-room-69-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Half Moon Bay.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-69-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, city view, for up to 2 guests in Half Moon Bay.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Hill view', 7170000.00, 'https://picsum.photos/seed/wengo-ca-room-69-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, hill view, for up to 2 guests in Half Moon Bay.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Hill view', 7300000.00, 'https://picsum.photos/seed/wengo-ca-room-69-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, hill view, for up to 4 guests in Half Moon Bay.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Hillsborough (San Mateo County) — ward US-CA-060
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Hillsborough Vista Point Hotel', '1970 Mission Blvd, Hillsborough, CA', 'https://picsum.photos/seed/wengo-ca-hotel-70/640/420', '37.574312', '-122.369164', 'US-CA-060', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-70-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in Hillsborough.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Garden view', 3430000.00, 'https://picsum.photos/seed/wengo-ca-room-70-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, garden view, for up to 2 guests in Hillsborough.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Hill view', 4730000.00, 'https://picsum.photos/seed/wengo-ca-room-70-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, hill view, for up to 2 guests in Hillsborough.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-70-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in Hillsborough.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family City view', 6920000.00, 'https://picsum.photos/seed/wengo-ca-room-70-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, city view, for up to 4 guests in Hillsborough.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Bay view', 10140000.00, 'https://picsum.photos/seed/wengo-ca-room-70-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, bay view, for up to 3 guests in Hillsborough.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Menlo Park (San Mateo County) — ward US-CA-061
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Menlo Park Bayside Inn', '4010 Park Ave, Menlo Park, CA', 'https://picsum.photos/seed/wengo-ca-hotel-71/640/420', '37.450329', '-122.179475', 'US-CA-061', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-71-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Menlo Park.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 5280000.00, 'https://picsum.photos/seed/wengo-ca-room-71-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in Menlo Park.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-71-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Menlo Park.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 7680000.00, 'https://picsum.photos/seed/wengo-ca-room-71-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Menlo Park.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Pool view', 7300000.00, 'https://picsum.photos/seed/wengo-ca-room-71-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, pool view, for up to 4 guests in Menlo Park.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Millbrae (San Mateo County) — ward US-CA-062
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Millbrae Sunset Terrace Hotel', '4340 Broadway, Millbrae, CA', 'https://picsum.photos/seed/wengo-ca-hotel-72/640/420', '37.605359', '-122.389417', 'US-CA-062', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-72-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in Millbrae.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 3430000.00, 'https://picsum.photos/seed/wengo-ca-room-72-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in Millbrae.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Garden view', 5070000.00, 'https://picsum.photos/seed/wengo-ca-room-72-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, garden view, for up to 2 guests in Millbrae.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-72-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in Millbrae.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Pacifica (San Mateo County) — ward US-CA-063
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Pacifica Coastal Pines Lodge', '519 Shoreline Dr, Pacifica, CA', 'https://picsum.photos/seed/wengo-ca-hotel-73/640/420', '37.610904', '-122.475486', 'US-CA-063', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-73-1/640/420', 2, b'0', b'1', b'0', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Pacifica.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 4000000.00, 'https://picsum.photos/seed/wengo-ca-room-73-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Pacifica.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Private balcony', 4390000.00, 'https://picsum.photos/seed/wengo-ca-room-73-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, private balcony, for up to 2 guests in Pacifica.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Hill view', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-73-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, hill view, for up to 2 guests in Pacifica.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Portola Valley (San Mateo County) — ward US-CA-064
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Portola Valley Coastal Pines Lodge', '793 El Camino Real, Portola Valley, CA', 'https://picsum.photos/seed/wengo-ca-hotel-74/640/420', '37.374301', '-122.238264', 'US-CA-064', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-74-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Portola Valley.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-74-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Portola Valley.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 4060000.00, 'https://picsum.photos/seed/wengo-ca-room-74-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, bay view, for up to 2 guests in Portola Valley.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-74-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Portola Valley.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Redwood City (San Mateo County) — ward US-CA-065
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Redwood City Silver Fern Suites', '3639 Shoreline Dr, Redwood City, CA', 'https://picsum.photos/seed/wengo-ca-hotel-75/640/420', '37.482707', '-122.238399', 'US-CA-065', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-75-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in Redwood City.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 3430000.00, 'https://picsum.photos/seed/wengo-ca-room-75-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in Redwood City.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 4060000.00, 'https://picsum.photos/seed/wengo-ca-room-75-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Redwood City.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-75-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in Redwood City.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Pool view', 6920000.00, 'https://picsum.photos/seed/wengo-ca-room-75-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, pool view, for up to 4 guests in Redwood City.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Quiet floor', 10140000.00, 'https://picsum.photos/seed/wengo-ca-room-75-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, quiet floor, for up to 3 guests in Redwood City.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- San Bruno (San Mateo County) — ward US-CA-066
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Bruno Harbor Light Suites', '4093 Shoreline Dr, San Bruno, CA', 'https://picsum.photos/seed/wengo-ca-hotel-76/640/420', '37.628201', '-122.415979', 'US-CA-066', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Hill view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-76-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, hill view, for up to 2 guests in San Bruno.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 4000000.00, 'https://picsum.photos/seed/wengo-ca-room-76-6/640/420', 2, b'0', b'1', b'0', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in San Bruno.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Garden view', 4730000.00, 'https://picsum.photos/seed/wengo-ca-room-76-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, garden view, for up to 2 guests in San Bruno.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-76-3/640/420', 2, b'0', b'1', b'0', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in San Bruno.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- San Carlos (San Mateo County) — ward US-CA-067
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Carlos Marina Breeze Suites', '3055 Vine St, San Carlos, CA', 'https://picsum.photos/seed/wengo-ca-hotel-77/640/420', '37.510414', '-122.265676', 'US-CA-067', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-77-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in San Carlos.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 3430000.00, 'https://picsum.photos/seed/wengo-ca-room-77-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in San Carlos.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 4060000.00, 'https://picsum.photos/seed/wengo-ca-room-77-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, city view, for up to 2 guests in San Carlos.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-77-3/640/420', 2, b'0', b'1', b'0', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in San Carlos.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family City view', 6420000.00, 'https://picsum.photos/seed/wengo-ca-room-77-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, city view, for up to 4 guests in San Carlos.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Garden view', 9460000.00, 'https://picsum.photos/seed/wengo-ca-room-77-4/640/420', 3, b'0', b'0', b'0', 'Suite room, 55 m², separate living room, garden view, for up to 3 guests in San Carlos.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- San Mateo (San Mateo County) — ward US-CA-068
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Mateo Sunset Terrace Hotel', '3548 Oak Ave, San Mateo, CA', 'https://picsum.photos/seed/wengo-ca-hotel-78/640/420', '37.573057', '-122.337130', 'US-CA-068', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-78-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in San Mateo.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 4000000.00, 'https://picsum.photos/seed/wengo-ca-room-78-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in San Mateo.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 5070000.00, 'https://picsum.photos/seed/wengo-ca-room-78-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in San Mateo.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-78-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in San Mateo.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Mateo Fogline Hotel', '4782 Vine St, San Mateo, CA', 'https://picsum.photos/seed/wengo-ca-hotel-79/640/420', '37.568903', '-122.317013', 'US-CA-068', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-79-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in San Mateo.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 4000000.00, 'https://picsum.photos/seed/wengo-ca-room-79-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in San Mateo.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Garden view', 4730000.00, 'https://picsum.photos/seed/wengo-ca-room-79-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, garden view, for up to 2 guests in San Mateo.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Courtyard', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-79-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, courtyard, for up to 2 guests in San Mateo.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Pool view', 6920000.00, 'https://picsum.photos/seed/wengo-ca-room-79-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, pool view, for up to 4 guests in San Mateo.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Quiet floor', 9460000.00, 'https://picsum.photos/seed/wengo-ca-room-79-4/640/420', 3, b'0', b'1', b'1', 'Suite room, 55 m², separate living room, quiet floor, for up to 3 guests in San Mateo.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- South San Francisco (San Mateo County) — ward US-CA-069
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('South San Francisco Fogline Hotel', '4264 Main St, South San Francisco, CA', 'https://picsum.photos/seed/wengo-ca-hotel-80/640/420', '37.650700', '-122.413290', 'US-CA-069', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-80-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in South San Francisco.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-80-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in South San Francisco.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 4390000.00, 'https://picsum.photos/seed/wengo-ca-room-80-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in South San Francisco.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Hill view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-80-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, hill view, for up to 2 guests in South San Francisco.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Hill view', 6420000.00, 'https://picsum.photos/seed/wengo-ca-room-80-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, hill view, for up to 4 guests in South San Francisco.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Hill view', 8110000.00, 'https://picsum.photos/seed/wengo-ca-room-80-4/640/420', 3, b'0', b'1', b'1', 'Suite room, 55 m², separate living room, hill view, for up to 3 guests in South San Francisco.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Woodside (San Mateo County) — ward US-CA-070
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Woodside Oak & Cedar Inn', '288 Market St, Woodside, CA', 'https://picsum.photos/seed/wengo-ca-hotel-81/640/420', '37.431956', '-122.259021', 'US-CA-070', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Hill view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-81-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, hill view, for up to 2 guests in Woodside.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 4220000.00, 'https://picsum.photos/seed/wengo-ca-room-81-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in Woodside.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Garden view', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-81-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, garden view, for up to 2 guests in Woodside.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 7680000.00, 'https://picsum.photos/seed/wengo-ca-room-81-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in Woodside.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Hill view', 7300000.00, 'https://picsum.photos/seed/wengo-ca-room-81-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, hill view, for up to 4 guests in Woodside.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Campbell (Santa Clara County) — ward US-CA-071
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Campbell Silver Fern Suites', '2325 Oak Ave, Campbell, CA', 'https://picsum.photos/seed/wengo-ca-hotel-82/640/420', '37.287671', '-121.942171', 'US-CA-071', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-82-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Campbell.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-82-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in Campbell.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Private balcony', 4390000.00, 'https://picsum.photos/seed/wengo-ca-room-82-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, private balcony, for up to 2 guests in Campbell.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-82-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Campbell.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Cupertino (Santa Clara County) — ward US-CA-072
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Cupertino Harbor Light Suites', '4287 Main St, Cupertino, CA', 'https://picsum.photos/seed/wengo-ca-hotel-83/640/420', '37.328507', '-122.021995', 'US-CA-072', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Hill view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-83-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, hill view, for up to 2 guests in Cupertino.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 4000000.00, 'https://picsum.photos/seed/wengo-ca-room-83-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in Cupertino.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Garden view', 4390000.00, 'https://picsum.photos/seed/wengo-ca-room-83-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, garden view, for up to 2 guests in Cupertino.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-83-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Cupertino.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Quiet floor', 6420000.00, 'https://picsum.photos/seed/wengo-ca-room-83-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, quiet floor, for up to 4 guests in Cupertino.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Gilroy (Santa Clara County) — ward US-CA-073
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Gilroy Redwood Trail Lodge', '281 Harbor Way, Gilroy, CA', 'https://picsum.photos/seed/wengo-ca-hotel-84/640/420', '36.997571', '-121.571487', 'US-CA-073', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-84-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in Gilroy.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-84-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Gilroy.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Hill view', 4060000.00, 'https://picsum.photos/seed/wengo-ca-room-84-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, hill view, for up to 2 guests in Gilroy.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-84-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Gilroy.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family City view', 6920000.00, 'https://picsum.photos/seed/wengo-ca-room-84-5/640/420', 4, b'0', b'0', b'0', 'Family room, 42 m², two queen beds, city view, for up to 4 guests in Gilroy.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Courtyard', 10140000.00, 'https://picsum.photos/seed/wengo-ca-room-84-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, courtyard, for up to 3 guests in Gilroy.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Los Altos (Santa Clara County) — ward US-CA-074
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Los Altos Silver Fern Suites', '4146 University Ave, Los Altos, CA', 'https://picsum.photos/seed/wengo-ca-hotel-85/640/420', '37.381333', '-122.124429', 'US-CA-074', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-85-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Los Altos.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 5280000.00, 'https://picsum.photos/seed/wengo-ca-room-85-6/640/420', 2, b'0', b'1', b'0', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Los Altos.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-85-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Los Altos.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Courtyard', 6660000.00, 'https://picsum.photos/seed/wengo-ca-room-85-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, courtyard, for up to 2 guests in Los Altos.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Los Altos Hills (Santa Clara County) — ward US-CA-075
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Los Altos Hills Hilltop Garden Hotel', '1499 Vine St, Los Altos Hills, CA', 'https://picsum.photos/seed/wengo-ca-hotel-86/640/420', '37.371008', '-122.148189', 'US-CA-075', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-86-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in Los Altos Hills.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-86-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Los Altos Hills.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 4730000.00, 'https://picsum.photos/seed/wengo-ca-room-86-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Los Altos Hills.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-86-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Los Altos Hills.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Bay view', 6420000.00, 'https://picsum.photos/seed/wengo-ca-room-86-5/640/420', 4, b'0', b'0', b'0', 'Family room, 42 m², two queen beds, bay view, for up to 4 guests in Los Altos Hills.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Los Gatos (Santa Clara County) — ward US-CA-076
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Los Gatos Vista Point Hotel', '1251 Lincoln Ave, Los Gatos, CA', 'https://picsum.photos/seed/wengo-ca-hotel-87/640/420', '37.225935', '-121.962832', 'US-CA-076', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-87-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Los Gatos.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 4220000.00, 'https://picsum.photos/seed/wengo-ca-room-87-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in Los Gatos.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-87-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Los Gatos.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 7680000.00, 'https://picsum.photos/seed/wengo-ca-room-87-3/640/420', 2, b'0', b'1', b'0', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in Los Gatos.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Courtyard', 7900000.00, 'https://picsum.photos/seed/wengo-ca-room-87-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, courtyard, for up to 4 guests in Los Gatos.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Milpitas (Santa Clara County) — ward US-CA-077
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Milpitas Fogline Hotel', '3133 Bay St, Milpitas, CA', 'https://picsum.photos/seed/wengo-ca-hotel-88/640/420', '37.443956', '-121.889002', 'US-CA-077', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-88-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in Milpitas.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 4000000.00, 'https://picsum.photos/seed/wengo-ca-room-88-6/640/420', 2, b'0', b'1', b'0', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Milpitas.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 4730000.00, 'https://picsum.photos/seed/wengo-ca-room-88-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, city view, for up to 2 guests in Milpitas.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Hill view', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-88-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, hill view, for up to 2 guests in Milpitas.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Courtyard', 5930000.00, 'https://picsum.photos/seed/wengo-ca-room-88-5/640/420', 4, b'0', b'0', b'0', 'Family room, 42 m², two queen beds, courtyard, for up to 4 guests in Milpitas.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Courtyard', 9460000.00, 'https://picsum.photos/seed/wengo-ca-room-88-4/640/420', 3, b'0', b'0', b'0', 'Suite room, 55 m², separate living room, courtyard, for up to 3 guests in Milpitas.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Monte Sereno (Santa Clara County) — ward US-CA-078
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Monte Sereno Redwood Trail Lodge', '1793 Sunset Blvd, Monte Sereno, CA', 'https://picsum.photos/seed/wengo-ca-hotel-89/640/420', '37.236529', '-121.989201', 'US-CA-078', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-89-1/640/420', 2, b'0', b'1', b'0', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Monte Sereno.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 3430000.00, 'https://picsum.photos/seed/wengo-ca-room-89-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in Monte Sereno.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Hill view', 5070000.00, 'https://picsum.photos/seed/wengo-ca-room-89-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, hill view, for up to 2 guests in Monte Sereno.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Garden view', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-89-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, garden view, for up to 2 guests in Monte Sereno.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family City view', 6920000.00, 'https://picsum.photos/seed/wengo-ca-room-89-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, city view, for up to 4 guests in Monte Sereno.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Garden view', 8110000.00, 'https://picsum.photos/seed/wengo-ca-room-89-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, garden view, for up to 3 guests in Monte Sereno.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Morgan Hill (Santa Clara County) — ward US-CA-079
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Morgan Hill Silver Fern Suites', '3276 Bay St, Morgan Hill, CA', 'https://picsum.photos/seed/wengo-ca-hotel-90/640/420', '37.127946', '-121.646735', 'US-CA-079', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-90-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in Morgan Hill.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 3720000.00, 'https://picsum.photos/seed/wengo-ca-room-90-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in Morgan Hill.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 4390000.00, 'https://picsum.photos/seed/wengo-ca-room-90-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Morgan Hill.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-90-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Morgan Hill.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Garden view', 6420000.00, 'https://picsum.photos/seed/wengo-ca-room-90-5/640/420', 4, b'0', b'1', b'0', 'Family room, 42 m², two queen beds, garden view, for up to 4 guests in Morgan Hill.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Mountain View (Santa Clara County) — ward US-CA-080
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Mountain View Bay Lantern Inn', '396 Lincoln Ave, Mountain View, CA', 'https://picsum.photos/seed/wengo-ca-hotel-91/640/420', '37.375739', '-122.076133', 'US-CA-080', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-91-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Mountain View.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 3720000.00, 'https://picsum.photos/seed/wengo-ca-room-91-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in Mountain View.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 4060000.00, 'https://picsum.photos/seed/wengo-ca-room-91-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Mountain View.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Hill view', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-91-3/640/420', 2, b'0', b'1', b'0', 'Deluxe room, 34 m², king bed, hill view, for up to 2 guests in Mountain View.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Bay view', 6420000.00, 'https://picsum.photos/seed/wengo-ca-room-91-5/640/420', 4, b'0', b'1', b'0', 'Family room, 42 m², two queen beds, bay view, for up to 4 guests in Mountain View.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Palo Alto (Santa Clara County) — ward US-CA-081
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Palo Alto Vista Point Hotel', '103 Harbor Way, Palo Alto, CA', 'https://picsum.photos/seed/wengo-ca-hotel-92/640/420', '37.453712', '-122.134719', 'US-CA-081', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-92-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in Palo Alto.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 5280000.00, 'https://picsum.photos/seed/wengo-ca-room-92-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in Palo Alto.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-92-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Palo Alto.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 7170000.00, 'https://picsum.photos/seed/wengo-ca-room-92-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in Palo Alto.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Quiet floor', 7300000.00, 'https://picsum.photos/seed/wengo-ca-room-92-5/640/420', 4, b'0', b'0', b'0', 'Family room, 42 m², two queen beds, quiet floor, for up to 4 guests in Palo Alto.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Quiet floor', 11650000.00, 'https://picsum.photos/seed/wengo-ca-room-92-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, quiet floor, for up to 3 guests in Palo Alto.', @hotel_id, @rt_suite, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Palo Alto Bay Lantern Inn', '1458 Broadway, Palo Alto, CA', 'https://picsum.photos/seed/wengo-ca-hotel-93/640/420', '37.451433', '-122.132263', 'US-CA-081', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-93-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in Palo Alto.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 4220000.00, 'https://picsum.photos/seed/wengo-ca-room-93-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Palo Alto.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-93-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Palo Alto.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 6660000.00, 'https://picsum.photos/seed/wengo-ca-room-93-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Palo Alto.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- San Jose (Santa Clara County) — ward US-CA-082
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Jose Bayside Inn', '2687 Lincoln Ave, San Jose, CA', 'https://picsum.photos/seed/wengo-ca-hotel-94/640/420', '37.338723', '-121.888531', 'US-CA-082', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-94-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in San Jose.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-94-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in San Jose.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 4730000.00, 'https://picsum.photos/seed/wengo-ca-room-94-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, bay view, for up to 2 guests in San Jose.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-94-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in San Jose.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family City view', 5930000.00, 'https://picsum.photos/seed/wengo-ca-room-94-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, city view, for up to 4 guests in San Jose.', @hotel_id, @rt_family, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Jose Vista Point Hotel', '3756 Lincoln Ave, San Jose, CA', 'https://picsum.photos/seed/wengo-ca-hotel-95/640/420', '37.331630', '-121.888195', 'US-CA-082', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-95-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in San Jose.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 3430000.00, 'https://picsum.photos/seed/wengo-ca-room-95-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in San Jose.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Private balcony', 4060000.00, 'https://picsum.photos/seed/wengo-ca-room-95-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, private balcony, for up to 2 guests in San Jose.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-95-3/640/420', 2, b'0', b'1', b'0', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in San Jose.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Garden view', 6920000.00, 'https://picsum.photos/seed/wengo-ca-room-95-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, garden view, for up to 4 guests in San Jose.', @hotel_id, @rt_family, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Jose Hilltop Garden Hotel', '4066 Market St, San Jose, CA', 'https://picsum.photos/seed/wengo-ca-hotel-96/640/420', '37.336931', '-121.879255', 'US-CA-082', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-96-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in San Jose.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Garden view', 4000000.00, 'https://picsum.photos/seed/wengo-ca-room-96-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, garden view, for up to 2 guests in San Jose.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 4390000.00, 'https://picsum.photos/seed/wengo-ca-room-96-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in San Jose.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-96-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in San Jose.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Courtyard', 5930000.00, 'https://picsum.photos/seed/wengo-ca-room-96-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, courtyard, for up to 4 guests in San Jose.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Hill view', 8110000.00, 'https://picsum.photos/seed/wengo-ca-room-96-4/640/420', 3, b'0', b'1', b'1', 'Suite room, 55 m², separate living room, hill view, for up to 3 guests in San Jose.', @hotel_id, @rt_suite, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('San Jose Bay Lantern Inn', '3252 El Camino Real, San Jose, CA', 'https://picsum.photos/seed/wengo-ca-hotel-97/640/420', '37.347924', '-121.876051', 'US-CA-082', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-97-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in San Jose.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Garden view', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-97-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, garden view, for up to 2 guests in San Jose.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 4390000.00, 'https://picsum.photos/seed/wengo-ca-room-97-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, city view, for up to 2 guests in San Jose.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Courtyard', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-97-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, courtyard, for up to 2 guests in San Jose.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Hill view', 7410000.00, 'https://picsum.photos/seed/wengo-ca-room-97-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, hill view, for up to 4 guests in San Jose.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Courtyard', 10140000.00, 'https://picsum.photos/seed/wengo-ca-room-97-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, courtyard, for up to 3 guests in San Jose.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Santa Clara (Santa Clara County) — ward US-CA-083
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Santa Clara Fogline Hotel', '928 Park Ave, Santa Clara, CA', 'https://picsum.photos/seed/wengo-ca-hotel-98/640/420', '37.365892', '-121.955379', 'US-CA-083', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-98-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in Santa Clara.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 4290000.00, 'https://picsum.photos/seed/wengo-ca-room-98-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in Santa Clara.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 4060000.00, 'https://picsum.photos/seed/wengo-ca-room-98-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Santa Clara.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-98-3/640/420', 2, b'0', b'1', b'0', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in Santa Clara.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Garden view', 6420000.00, 'https://picsum.photos/seed/wengo-ca-room-98-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, garden view, for up to 4 guests in Santa Clara.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Bay view', 8110000.00, 'https://picsum.photos/seed/wengo-ca-room-98-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, bay view, for up to 3 guests in Santa Clara.', @hotel_id, @rt_suite, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Santa Clara Silver Fern Suites', '2638 Broadway, Santa Clara, CA', 'https://picsum.photos/seed/wengo-ca-hotel-99/640/420', '37.344788', '-121.961995', 'US-CA-083', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Hill view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-99-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, hill view, for up to 2 guests in Santa Clara.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 4000000.00, 'https://picsum.photos/seed/wengo-ca-room-99-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in Santa Clara.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Garden view', 5070000.00, 'https://picsum.photos/seed/wengo-ca-room-99-2/640/420', 2, b'0', b'1', b'0', 'Superior room, 28 m², city view, garden view, for up to 2 guests in Santa Clara.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-99-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Santa Clara.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Saratoga (Santa Clara County) — ward US-CA-084
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Saratoga Hilltop Garden Hotel', '1402 Park Ave, Saratoga, CA', 'https://picsum.photos/seed/wengo-ca-hotel-100/640/420', '37.260196', '-122.027256', 'US-CA-084', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Hill view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-100-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, hill view, for up to 2 guests in Saratoga.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 3720000.00, 'https://picsum.photos/seed/wengo-ca-room-100-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Saratoga.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 4060000.00, 'https://picsum.photos/seed/wengo-ca-room-100-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, city view, for up to 2 guests in Saratoga.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-100-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in Saratoga.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Pool view', 6420000.00, 'https://picsum.photos/seed/wengo-ca-room-100-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, pool view, for up to 4 guests in Saratoga.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Hill view', 10140000.00, 'https://picsum.photos/seed/wengo-ca-room-100-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, hill view, for up to 3 guests in Saratoga.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Sunnyvale (Santa Clara County) — ward US-CA-085
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Sunnyvale Marina Breeze Suites', '4962 Grand Ave, Sunnyvale, CA', 'https://picsum.photos/seed/wengo-ca-hotel-101/640/420', '37.368402', '-122.043577', 'US-CA-085', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Private balcony', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-101-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, private balcony, for up to 2 guests in Sunnyvale.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 3720000.00, 'https://picsum.photos/seed/wengo-ca-room-101-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in Sunnyvale.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 5070000.00, 'https://picsum.photos/seed/wengo-ca-room-101-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Sunnyvale.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Bay view', 5410000.00, 'https://picsum.photos/seed/wengo-ca-room-101-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, bay view, for up to 2 guests in Sunnyvale.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family City view', 5930000.00, 'https://picsum.photos/seed/wengo-ca-room-101-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, city view, for up to 4 guests in Sunnyvale.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Benicia (Solano County) — ward US-CA-086
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Benicia Redwood Trail Lodge', '2645 Grand Ave, Benicia, CA', 'https://picsum.photos/seed/wengo-ca-hotel-102/640/420', '38.057745', '-122.148230', 'US-CA-086', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-102-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in Benicia.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-102-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in Benicia.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-102-2/640/420', 2, b'0', b'1', b'0', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Benicia.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-102-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Benicia.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Dixon (Solano County) — ward US-CA-087
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Dixon Hilltop Garden Hotel', '3673 Mission Blvd, Dixon, CA', 'https://picsum.photos/seed/wengo-ca-hotel-103/640/420', '38.446338', '-121.825150', 'US-CA-087', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-103-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Dixon.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-103-6/640/420', 2, b'0', b'1', b'0', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in Dixon.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-103-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Dixon.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-103-3/640/420', 2, b'0', b'1', b'0', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Dixon.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Fairfield (Solano County) — ward US-CA-088
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Fairfield Sunset Terrace Hotel', '4810 Lincoln Ave, Fairfield, CA', 'https://picsum.photos/seed/wengo-ca-hotel-104/640/420', '38.254037', '-122.037817', 'US-CA-088', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-104-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in Fairfield.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Private balcony', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-104-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, private balcony, for up to 2 guests in Fairfield.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-104-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, city view, for up to 2 guests in Fairfield.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-104-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Fairfield.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Bay view', 5320000.00, 'https://picsum.photos/seed/wengo-ca-room-104-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, bay view, for up to 4 guests in Fairfield.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Rio Vista (Solano County) — ward US-CA-089
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Rio Vista Coastal Pines Lodge', '2906 Sunset Blvd, Rio Vista, CA', 'https://picsum.photos/seed/wengo-ca-hotel-105/640/420', '38.144309', '-121.697132', 'US-CA-089', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-105-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Rio Vista.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 2640000.00, 'https://picsum.photos/seed/wengo-ca-room-105-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Rio Vista.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Garden view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-105-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, garden view, for up to 2 guests in Rio Vista.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Courtyard', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-105-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, courtyard, for up to 2 guests in Rio Vista.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Suisun City (Solano County) — ward US-CA-090
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Suisun City Harbor Light Suites', '3667 Bay St, Suisun City, CA', 'https://picsum.photos/seed/wengo-ca-hotel-106/640/420', '38.228062', '-122.051618', 'US-CA-090', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-106-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in Suisun City.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Bay view', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-106-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, bay view, for up to 2 guests in Suisun City.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-106-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Suisun City.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-106-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Suisun City.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Private balcony', 5700000.00, 'https://picsum.photos/seed/wengo-ca-room-106-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, private balcony, for up to 4 guests in Suisun City.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Garden view', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-106-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, garden view, for up to 3 guests in Suisun City.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Vacaville (Solano County) — ward US-CA-091
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Vacaville Vista Point Hotel', '1193 Main St, Vacaville, CA', 'https://picsum.photos/seed/wengo-ca-hotel-107/640/420', '38.359281', '-121.982325', 'US-CA-091', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Hill view', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-107-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, hill view, for up to 2 guests in Vacaville.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-107-6/640/420', 2, b'0', b'1', b'0', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Vacaville.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-107-2/640/420', 2, b'0', b'1', b'0', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Vacaville.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Pool view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-107-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, pool view, for up to 2 guests in Vacaville.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Vallejo (Solano County) — ward US-CA-092
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Vallejo Vista Point Hotel', '1750 Sunset Blvd, Vallejo, CA', 'https://picsum.photos/seed/wengo-ca-hotel-108/640/420', '38.114358', '-122.258974', 'US-CA-092', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 2800000.00, 'https://picsum.photos/seed/wengo-ca-room-108-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in Vallejo.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-108-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in Vallejo.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-108-2/640/420', 2, b'0', b'0', b'0', 'Superior room, 28 m², city view, city view, for up to 2 guests in Vallejo.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Garden view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-108-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, garden view, for up to 2 guests in Vallejo.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Hill view', 5700000.00, 'https://picsum.photos/seed/wengo-ca-room-108-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, hill view, for up to 4 guests in Vallejo.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite City view', 7280000.00, 'https://picsum.photos/seed/wengo-ca-room-108-4/640/420', 3, b'0', b'0', b'0', 'Suite room, 55 m², separate living room, city view, for up to 3 guests in Vallejo.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Cloverdale (Sonoma County) — ward US-CA-093
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Cloverdale Bay Lantern Inn', '2017 Shoreline Dr, Cloverdale, CA', 'https://picsum.photos/seed/wengo-ca-hotel-109/640/420', '38.797145', '-123.026036', 'US-CA-093', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Pool view', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-109-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, pool view, for up to 2 guests in Cloverdale.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-109-6/640/420', 2, b'0', b'1', b'0', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Cloverdale.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Hill view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-109-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, hill view, for up to 2 guests in Cloverdale.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Garden view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-109-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, garden view, for up to 2 guests in Cloverdale.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Cotati (Sonoma County) — ward US-CA-094
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Cotati Harbor Light Suites', '2320 Shoreline Dr, Cotati, CA', 'https://picsum.photos/seed/wengo-ca-hotel-110/640/420', '38.338377', '-122.712011', 'US-CA-094', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-110-1/640/420', 2, b'0', b'1', b'0', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in Cotati.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 2860000.00, 'https://picsum.photos/seed/wengo-ca-room-110-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in Cotati.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Courtyard', 3380000.00, 'https://picsum.photos/seed/wengo-ca-room-110-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, courtyard, for up to 2 guests in Cotati.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Quiet floor', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-110-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, quiet floor, for up to 2 guests in Cotati.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Healdsburg (Sonoma County) — ward US-CA-095
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Healdsburg Sunset Terrace Hotel', '2510 Shoreline Dr, Healdsburg, CA', 'https://picsum.photos/seed/wengo-ca-hotel-111/640/420', '38.613132', '-122.857249', 'US-CA-095', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-111-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in Healdsburg.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Courtyard', 4930000.00, 'https://picsum.photos/seed/wengo-ca-room-111-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, courtyard, for up to 2 guests in Healdsburg.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Bay view', 4990000.00, 'https://picsum.photos/seed/wengo-ca-room-111-2/640/420', 2, b'0', b'1', b'0', 'Superior room, 28 m², city view, bay view, for up to 2 guests in Healdsburg.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Courtyard', 7170000.00, 'https://picsum.photos/seed/wengo-ca-room-111-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, courtyard, for up to 2 guests in Healdsburg.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Hill view', 7300000.00, 'https://picsum.photos/seed/wengo-ca-room-111-5/640/420', 4, b'0', b'0', b'0', 'Family room, 42 m², two queen beds, hill view, for up to 4 guests in Healdsburg.', @hotel_id, @rt_family, NOW(6), 'seed');

-- Petaluma (Sonoma County) — ward US-CA-096
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Petaluma Oak & Cedar Inn', '1686 Main St, Petaluma, CA', 'https://picsum.photos/seed/wengo-ca-hotel-112/640/420', '38.234763', '-122.640545', 'US-CA-096', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-112-1/640/420', 2, b'0', b'0', b'0', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in Petaluma.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 3300000.00, 'https://picsum.photos/seed/wengo-ca-room-112-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Petaluma.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-112-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Petaluma.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Hill view', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-112-3/640/420', 2, b'0', b'1', b'0', 'Deluxe room, 34 m², king bed, hill view, for up to 2 guests in Petaluma.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Rohnert Park (Sonoma County) — ward US-CA-097
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Rohnert Park Harbor Light Suites', '699 Vine St, Rohnert Park, CA', 'https://picsum.photos/seed/wengo-ca-hotel-113/640/420', '38.332036', '-122.710680', 'US-CA-097', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Garden view', 3000000.00, 'https://picsum.photos/seed/wengo-ca-room-113-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, garden view, for up to 2 guests in Rohnert Park.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Quiet floor', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-113-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, quiet floor, for up to 2 guests in Rohnert Park.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-113-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Rohnert Park.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 4160000.00, 'https://picsum.photos/seed/wengo-ca-room-113-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Rohnert Park.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Private balcony', 4940000.00, 'https://picsum.photos/seed/wengo-ca-room-113-5/640/420', 4, b'0', b'0', b'1', 'Family room, 42 m², two queen beds, private balcony, for up to 4 guests in Rohnert Park.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Garden view', 6240000.00, 'https://picsum.photos/seed/wengo-ca-room-113-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, garden view, for up to 3 guests in Rohnert Park.', @hotel_id, @rt_suite, NOW(6), 'seed');

-- Santa Rosa (Sonoma County) — ward US-CA-098
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Santa Rosa Harbor Light Suites', '2254 Lincoln Ave, Santa Rosa, CA', 'https://picsum.photos/seed/wengo-ca-hotel-114/640/420', '38.441496', '-122.711989', 'US-CA-098', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Bay view', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-114-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, bay view, for up to 2 guests in Santa Rosa.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-114-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in Santa Rosa.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior City view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-114-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, city view, for up to 2 guests in Santa Rosa.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-114-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Santa Rosa.', @hotel_id, @rt_deluxe, NOW(6), 'seed'),
  ('Family Hill view', 5320000.00, 'https://picsum.photos/seed/wengo-ca-room-114-5/640/420', 4, b'0', b'1', b'1', 'Family room, 42 m², two queen beds, hill view, for up to 4 guests in Santa Rosa.', @hotel_id, @rt_family, NOW(6), 'seed'),
  ('Suite Private balcony', 7800000.00, 'https://picsum.photos/seed/wengo-ca-room-114-4/640/420', 3, b'0', b'0', b'1', 'Suite room, 55 m², separate living room, private balcony, for up to 3 guests in Santa Rosa.', @hotel_id, @rt_suite, NOW(6), 'seed');

INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Santa Rosa Fogline Hotel', '2648 Main St, Santa Rosa, CA', 'https://picsum.photos/seed/wengo-ca-hotel-115/640/420', '38.446401', '-122.716934', 'US-CA-098', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Quiet floor', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-115-1/640/420', 2, b'0', b'1', b'1', 'Standard room, 22 m², queen bed, quiet floor, for up to 2 guests in Santa Rosa.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Pool view', 2640000.00, 'https://picsum.photos/seed/wengo-ca-room-115-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, pool view, for up to 2 guests in Santa Rosa.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Quiet floor', 3900000.00, 'https://picsum.photos/seed/wengo-ca-room-115-2/640/420', 2, b'0', b'1', b'1', 'Superior room, 28 m², city view, quiet floor, for up to 2 guests in Santa Rosa.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe City view', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-115-3/640/420', 2, b'0', b'1', b'1', 'Deluxe room, 34 m², king bed, city view, for up to 2 guests in Santa Rosa.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Sebastopol (Sonoma County) — ward US-CA-099
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Sebastopol Redwood Trail Lodge', '3722 Park Ave, Sebastopol, CA', 'https://picsum.photos/seed/wengo-ca-hotel-116/640/420', '38.413129', '-122.834861', 'US-CA-099', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard City view', 2400000.00, 'https://picsum.photos/seed/wengo-ca-room-116-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, city view, for up to 2 guests in Sebastopol.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Garden view', 2640000.00, 'https://picsum.photos/seed/wengo-ca-room-116-6/640/420', 2, b'0', b'1', b'1', 'Twin room, 24 m², two single beds, garden view, for up to 2 guests in Sebastopol.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3120000.00, 'https://picsum.photos/seed/wengo-ca-room-116-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Sebastopol.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 4480000.00, 'https://picsum.photos/seed/wengo-ca-room-116-3/640/420', 2, b'0', b'0', b'0', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in Sebastopol.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Sonoma (Sonoma County) — ward US-CA-100
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Sonoma Fogline Hotel', '4718 Vine St, Sonoma, CA', 'https://picsum.photos/seed/wengo-ca-hotel-117/640/420', '38.298146', '-122.463334', 'US-CA-100', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 3840000.00, 'https://picsum.photos/seed/wengo-ca-room-117-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in Sonoma.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin City view', 4220000.00, 'https://picsum.photos/seed/wengo-ca-room-117-6/640/420', 2, b'0', b'0', b'1', 'Twin room, 24 m², two single beds, city view, for up to 2 guests in Sonoma.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Hill view', 5820000.00, 'https://picsum.photos/seed/wengo-ca-room-117-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, hill view, for up to 2 guests in Sonoma.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Garden view', 7680000.00, 'https://picsum.photos/seed/wengo-ca-room-117-3/640/420', 2, b'0', b'0', b'1', 'Deluxe room, 34 m², king bed, garden view, for up to 2 guests in Sonoma.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- Windsor (Sonoma County) — ward US-CA-101
INSERT INTO hotels (name, address, image, latitude, longitude, ward_id, created_at, created_by) VALUES
  ('Windsor Marina Breeze Suites', '398 Sunset Blvd, Windsor, CA', 'https://picsum.photos/seed/wengo-ca-hotel-118/640/420', '38.544231', '-122.818971', 'US-CA-101', NOW(6), 'seed');
SET @hotel_id = LAST_INSERT_ID();
INSERT INTO rooms (name, price, thumbnail, capacity, allow_smoking, allow_pets, cancellation_policy, description, hotel_id, room_type_id, created_at, created_by) VALUES
  ('Standard Courtyard', 2600000.00, 'https://picsum.photos/seed/wengo-ca-room-118-1/640/420', 2, b'0', b'0', b'1', 'Standard room, 22 m², queen bed, courtyard, for up to 2 guests in Windsor.', @hotel_id, @rt_standard, NOW(6), 'seed'),
  ('Twin Hill view', 3080000.00, 'https://picsum.photos/seed/wengo-ca-room-118-6/640/420', 2, b'0', b'0', b'0', 'Twin room, 24 m², two single beds, hill view, for up to 2 guests in Windsor.', @hotel_id, @rt_twin, NOW(6), 'seed'),
  ('Superior Pool view', 3640000.00, 'https://picsum.photos/seed/wengo-ca-room-118-2/640/420', 2, b'0', b'0', b'1', 'Superior room, 28 m², city view, pool view, for up to 2 guests in Windsor.', @hotel_id, @rt_superior, NOW(6), 'seed'),
  ('Deluxe Private balcony', 4800000.00, 'https://picsum.photos/seed/wengo-ca-room-118-3/640/420', 2, b'0', b'1', b'0', 'Deluxe room, 34 m², king bed, private balcony, for up to 2 guests in Windsor.', @hotel_id, @rt_deluxe, NOW(6), 'seed');

-- average_price = mean room price of each new hotel (used by hotel search / sort).
UPDATE hotels h
JOIN (SELECT r.hotel_id, AVG(r.price) AS avg_price FROM rooms r GROUP BY r.hotel_id) a ON a.hotel_id = h.id
JOIN wards wd ON wd.id = h.ward_id
SET h.average_price = a.avg_price
WHERE wd.province_id = 'US-CA';

COMMIT;

-- Totals: 1 province, 101 wards, 118 hotels, 580 rooms.
