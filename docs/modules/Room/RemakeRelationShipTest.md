# Task: Write tests for the Hotel / RoomType / Room / Amenities / View refactor

## Setup
- Use the project's existing test stack (JUnit 5 + Spring Boot Test; Mockito for unit tests).
- Repository & integration tests: @DataJpaTest / @SpringBootTest against H2 or Testcontainers
  (use whatever the project already uses; if none, use H2 in a `test` profile).
- Controller tests: @WebMvcTest or MockMvc with Spring Security test support
  (@WithMockUser or the project's JWT test helper) for ADMIN / MANAGER / anonymous.
- Build small test fixtures/builders: hotelA, hotelB, managerA (belongs to hotelA),
  managerB (belongs to hotelB), admin, amenities (HOTEL + ROOM scope), views.
- Every test must be independent (@Transactional rollback or cleanup).

## 1. Entity / mapping (@DataJpaTest)
- Saving RoomType without hotel fails (NOT NULL).
- Saving Room without roomType or hotel fails.
- UNIQUE(hotel_id, name) on room_type: same name in same hotel fails, same name in another hotel OK.
- UNIQUE(hotel_id, room_number) on room: same rule.
- UNIQUE(name, scope) on amenities.
- Room ↔ View N-N: one room with multiple views persists and reloads correctly; no duplicates.
- Deleting a RoomType does NOT cascade-delete rooms or bookings.

## 2. Repository queries
- RoomTypeRepository.findByIdAndHotelId returns empty for another hotel's RoomType.
- avgPriceByHotel: correct average; null when hotel has no RoomType.
- RoomRepository.findViewsByRoomType / findViewsByHotel return DISTINCT aggregated views.
- findAvailable(roomTypeId, viewId, checkIn, checkOut):
  - excludes rooms with an overlapping non-cancelled booking
  - includes rooms whose booking is CANCELLED
  - edge cases: booking ending on checkIn day and booking starting on checkOut day do NOT overlap
  - excludes rooms with status MAINTENANCE
  - viewId filter: only rooms having that view; viewId = null → no view filter
  - room with multiple views matches any of them

## 3. RoomTypeService (unit tests with Mockito)
- create: hotel is taken from the logged-in manager, never from the request.
- create: duplicate name in same hotel → 409.
- create/update: amenity ids with scope HOTEL, or non-existent ids → 400.
- update: managerB cannot update hotelA's RoomType → 404.
- delete: RoomType with rooms or bookings → 409; empty RoomType → deleted.
- create / price update / delete each call recalculateAveragePrice(hotelId) exactly once;
  update without price change does not need to (or document current behavior).

## 4. RoomService (unit tests)
- create: room.hotel == roomType.hotel (assert the invariant explicitly).
- create: roomTypeId belonging to another hotel → 404, nothing saved.
- create: duplicate room number in same hotel → 409; same number in another hotel OK.
- create: hotelId in the request body (if sent) is ignored.
- update: changing roomType to another RoomType of the same hotel OK, hotel unchanged.
- update: changing roomType to another hotel's RoomType → 404.
- adding/removing rooms does NOT call recalculateAveragePrice.
- bulk create (if implemented): one duplicate number → 409 and NOTHING is saved.

## 5. AmenitiesService
- Admin CRUD works; MANAGER calling admin endpoints → 403.
- setHotelAmenities accepts only scope HOTEL; ROOM-scope ids → 400.
- Name normalization: " Wifi " and "wifi" are treated as duplicates within the same scope.

## 6. Controller / security (MockMvc)
- Manager endpoints: anonymous → 401, ADMIN-only endpoints as MANAGER → 403.
- managerB accessing/modifying hotelA's room types or rooms → 404 (no data leak).
- Request validation: missing name/price, price <= 0, capacity < 1 → 400 with field errors.
- Public `GET /hotels/{id}/room-types?checkIn&checkOut`:
  - returns DTOs (no `hotel` / `rooms` back-references, no infinite recursion)
  - each item has amenities, aggregated views, availableRooms, discounts ([] not null)
  - availableRooms matches the number of free rooms for the given dates
  - checkOut <= checkIn → 400
- Hotel detail returns averagePrice = null (not 0) when the hotel has no RoomType.

## 7. Migration test (integration)
- Seed the OLD schema/data: 2 hotels, global RoomType "Deluxe" used by both hotels,
  rooms with prices, amenities_rooms, room_images.
- Run the migration, then assert:
  - each hotel now has its own "Deluxe" RoomType; no RoomType with hotel_id NULL remains
  - every room points to a RoomType of its own hotel (room.hotel_id == room_type.hotel_id)
  - room_type.price = AVG of the old room prices, capacity = MAX
  - room_type_amenities contains the DISTINCT union of the old room amenities
  - images moved to room_type_image
  - room_views unchanged
  - existing bookings / wishlist / reviews still reference the same rooms

## Rules
- Do NOT change production code to make a test pass without telling me; if a test reveals a
  bug, report it with the failing test.
- Name tests descriptively, e.g. `create_shouldReturn404_whenRoomTypeBelongsToAnotherHotel`.
- At the end: run the full test suite and report pass/fail counts, coverage of the changed
  services if a coverage tool is configured, and any bugs found.