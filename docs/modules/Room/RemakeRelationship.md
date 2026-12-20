# Task: Refactor Hotel / RoomType / Room / Amenities / View relationships

## Context
Spring Boot + JPA hotel booking project. Current state:
- Hotel 1-N Room (`room.hotel_id`)
- RoomType is a GLOBAL lookup shared by all hotels (only id, roomTypeName); RoomType 1-N Room
- Room N-N Amenities (join table `amenities_rooms`)
- Room N-N View (join table `room_views`)
- Room currently holds: price, capacity, allowSmoking, allowPets, cancellationPolicy,
  description, thumbnail, images (RoomImage)

## Target model
```
Hotel 1 ── N RoomType 1 ── N Room
Hotel 1 ── N Room             (KEEP room.hotel_id — denormalized, set by service only)
Hotel    N-N Amenities  (join table hotel_amenities,     only amenities with scope = HOTEL)
RoomType N-N Amenities  (join table room_type_amenities, only amenities with scope = ROOM)
Room     N-N View       (join table room_views — unchanged)
```
- RoomType belongs to exactly one hotel (add `room_type.hotel_id NOT NULL`). Each hotel defines its own room types.
- Room is a PHYSICAL room (101, 102...). Price, capacity, policies, description, images and
  amenities live on RoomType. Views live on Room (each room can have different/multiple views).
- Invariant: `room.hotel` ALWAYS equals `room.roomType.hotel`:
  - The service sets `room.setHotel(roomType.getHotel())`; NEVER accept hotelId from the request.
  - No endpoint may modify `room.hotel` directly.
  - Changing a room's roomType is only allowed to a RoomType of the same hotel.

## Entity changes
**RoomType**: id, name, price, capacity, allowSmoking, allowPets, cancellationPolicy,
description, thumbnail, `@ManyToOne(fetch = LAZY) hotel` (@JsonIgnore, nullable = false),
`images` (move RoomImage to reference room_type_id → rename to RoomTypeImage),
`Set<Amenities> amenities` (N-N, room_type_amenities),
`@OneToMany(mappedBy = "roomType") rooms` (@JsonIgnore, NO cascade REMOVE),
`@Transient List<ResDiscountTagDTO> discounts = new ArrayList<>()`.

**Room**: id, roomNumber, floor, status (enum RoomStatus: AVAILABLE, MAINTENANCE),
`@ManyToOne(fetch = LAZY) hotel` (@JsonIgnore, nullable = false),
`@ManyToOne(fetch = LAZY) roomType` (nullable = false), `Set<View> views`, audit fields.
Keep Wishlist, Review, BookingRoom relations pointing at Room for now.
Remove from Room: price, capacity, allowSmoking, allowPets, cancellationPolicy,
description, thumbnail, images, amenities.

**Hotel**: keep `rooms`; add `@OneToMany(mappedBy = "hotel") List<RoomType> roomTypes`
(@JsonIgnore); add `Set<Amenities> amenities` (N-N, hotel_amenities).

**Amenities**: add `@Enumerated(EnumType.STRING) AmenityScope scope` (HOTEL | ROOM).

Use `Set` instead of `List` for every @ManyToMany. Remove `cascade = REMOVE` from
RoomType.rooms and from any relation that would delete bookings.

## Constraints
- `room_type`: UNIQUE(hotel_id, name)
- `room`: UNIQUE(hotel_id, room_number)
- `amenities`: UNIQUE(name, scope)
- Join tables: composite primary key of the two ids.
- Manager's hotelId always comes from the logged-in user, never from the request.
- RoomType accepts only scope = ROOM amenities; Hotel accepts only scope = HOTEL.
  Invalid ids or wrong scope → 400.
- Deleting a RoomType that still has Rooms or bookings → 409, no cascade.
- Only ADMIN can CRUD Amenities and View; Managers can only assign them.
- `Hotel.averagePrice` is recalculated as AVG(RoomType.price) for that hotel whenever a
  RoomType is created / its price changes / it is deleted (update `recalculateAveragePrice`).
  Adding/removing Rooms does NOT change averagePrice. null if the hotel has no RoomType.

## Repositories / Services / APIs
- RoomTypeRepository: findByHotelId, findByIdAndHotelId, existsByHotelIdAndNameIgnoreCase,
  avgPriceByHotel.
- RoomRepository: keep findByHotelId; add findByRoomTypeId, findByIdAndHotelId,
  existsByHotelIdAndRoomNumber, countByRoomTypeId,
  findViewsByRoomType (SELECT DISTINCT v FROM Room r JOIN r.views v WHERE r.roomType.id = :id),
  findViewsByHotel, and findAvailable(roomTypeId, viewId nullable, checkIn, checkOut) that
  excludes rooms with a non-cancelled BookingRoom overlapping the dates
  (read the Booking entity to use the correct field names).
- AmenitiesRepository: findByScope, findByIdInAndScope.
- RoomTypeService: Manager CRUD (create, update, delete, list my hotel's types) +
  public `getByHotel(hotelId, checkIn, checkOut)` and `getDetail(id)`.
- RoomService.create/update: request = roomNumber, floor, roomTypeId, viewIds.
  Validate RoomType with `findByIdAndHotelId(roomTypeId, currentHotelId)` (404 if not found),
  check duplicate room number (409), then set roomType AND hotel = roomType.hotel.
- Optional: `POST /rooms/bulk` { roomTypeId, floor, roomNumbers[], viewIds[] } — all-or-nothing.
- AmenitiesService: Admin CRUD + Manager `setHotelAmenities(amenityIds)`.
- Public APIs return DTOs (ResRoomTypeDTO: type info + amenities + aggregated views +
  availableRooms + discounts), NOT raw entities.
- Any access to lazy relations (`room.getRoomType().getHotel()` etc.) must run inside
  @Transactional or use JOIN FETCH to avoid LazyInitializationException.

## Data migration
Detect whether the project uses Flyway / Liquibase / ddl-auto and write the migration accordingly.
REQUIRED order:
1. Add columns to room_type (hotel_id + fields moved from room); add `scope` to amenities
   (existing rows default to ROOM).
2. For each distinct pair (room.hotel_id, room.room_type_id) → create a new hotel-specific
   RoomType with the same name, copying values from its rooms
   (price = AVG, capacity = MAX, other fields from any one room).
   If rooms of the same type in the same hotel have prices differing by more than 20%,
   list them in the report instead of silently averaging.
3. Repoint room.room_type_id to the new RoomType.
4. Copy amenities_rooms → room_type_amenities (DISTINCT). Move room_image → room_type_image.
5. Only AFTER the above: delete old global RoomTypes (hotel_id IS NULL), drop amenities_rooms
   and the columns moved off room. KEEP room.hotel_id.
6. Add the UNIQUE constraints.
If any room has no room_type_id, STOP and report — do not guess.

## Process
1. READ first: all entities, repositories, services, controllers and DTOs related to
   Hotel/Room/RoomType/Amenities/View/Booking/Wishlist/Review/Discount. List every usage of
   Room's price, capacity, amenities, images, description, policies, and every place that
   reads RoomType.
2. Send me a PLAN (files to change, endpoints added/changed/removed, migration script)
   and WAIT for my approval before editing code.
3. Implement in order: entities + migration → RoomType & Room CRUD → Amenities →
   public APIs → averagePrice. Booking-by-RoomType and moving Wishlist/Review/Discount to
   RoomType are OUT OF SCOPE — just leave TODO comments.
4. After each step: the project must compile (`./mvnw compile` or gradle) and existing tests must pass.
5. Follow the existing code style (Vietnamese comments, Req*/Res* DTO naming).

## Report back
- Files changed / added.
- Endpoints added / changed / removed, with request/response shape (for frontend updates).
- Remaining TODOs and anything uncertain.