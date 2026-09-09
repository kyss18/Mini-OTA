# Feature Implementation Guide

## 1. Context

Make this api return all rooms from a hotel.
Module:Room
- Goal: List all rooms from a hotel.
---

## 2. Files to Read First

Before implementing, read the relevant project documentation and existing code.

### Architecture Documentation

- `docs/modules/architecture/Database.md`
- `docs/modules/architecture/Security.md`
- `docs/modules/architecture/Convention.md`

### Related Code

Read the existing files related to the feature.

Example:

- `<Entity>Controller`
- `<Entity>Service`
- `<Entity>Repository`
- `<Entity>`
- Related entities / DTOs / security classes

Understand the existing implementation before making changes.

---

## 3. Implementation Rules

Follow the existing project architecture, patterns, naming conventions, and coding style.

Reuse existing:

- services
- repositories
- entities
- DTO patterns
- exception handling
- validation
- security / RBAC mechanisms
- utility classes

Do not introduce a new architectural pattern unless it is required.

---

## 4. Constraints

Do **not**:

- modify unrelated modules
- refactor unrelated existing code
- create a new authorization system
- replace the existing RBAC system
- use legacy or deprecated implementations when a newer project mechanism already exists
- change existing API paths unless required
- introduce unnecessary dependencies
- duplicate logic that already exists in the project

Keep changes focused on the requested feature.

---

## 5. Logic
Create a new endpoint to return all rooms from a hotel.
user method Get with url api/v1/hotel/{id_hotel}/rooms
with api get message (Get all rooms from a hotel)
Return List<ResRoomDTo> room, ResRoomDTo is a function that return with api fetch room id that i already have
In service write login and call repository if needed
Service: 
 check id hotel first if exist return list of room else return 404
else
get jwt from header
get user from jwt
get a list(user_wishlist_roomId) of room id from a wishlist of user
querry all room from this hotel 
for each room in list of room
check user_wishlist_roomId = room.id in this list  return room with wishlisted = true else return room with wishlisted = false
return list of room (DTO same api fetch room but this api need putting in the list for res)
trust only 2 querries and avoid 1 querry when use .get() querry again data


---

## 6. API Requirements
 this room are also have paginatation
This endpoint is permitted for all users.
if the Req has bearer token, give res List<Room> 
and the rooms are also has field "wishlisted" which is boolean true or false
else give res List<Room> and the field "wishlisted" is null mean this api call no bearer token in header 


### Endpoint

`Get api/v1/hotel/{id_hotel}/rooms`

### Request

No body. Query params: `page`, `size` (Spring `Pageable`, 0-based `page`).

### Response (`data`)

```json
{
  "meta": { "current": 1, "pageSize": 10, "totalPages": 1, "total": 2 },
  "result": [
    { "id": 1, "name": "...", "price": 1650000.00, "...": "...", "wishlisted": false }
  ]
}
```

Each item in `result` has the same shape as `GET /api/v1/rooms/{id}`
(`ResRoomDTo`), including the `wishlisted` boolean.

---

## 7. Decisions

- **Path:** `GET /api/v1/hotel/{id_hotel}/rooms` (kept exactly as written, even
  though the rest of the codebase uses plural `/hotels`).
- **`wishlisted` without a bearer token:** `false` (same as the single-room
  endpoint), **not** `null`.
- **Hotel id not found:** `404` via `NotFound("Hotel not found")`. An existing
  hotel with zero rooms returns `200` with `result: []`.
- Fixed query count, no N+1: `hotelRepository.existsById`; one `wishlist`
  room-id query (only when a token is present); the paginated room page
  (DB-level `LIMIT`) + its count; then 3 batched fetch-join queries by id
  (`amenities`+`roomType`, `discountDetails`, `images`). Split into 3 because
  Hibernate rejects fetch-joining more than one `List` collection per query
  (`MultipleBagFetchException`). Runs under `@Transactional` so all queries
  share one persistence context.

---

## 8. Tests

`src/test/java/com/Mini_OTA/rebuild/services/Room/RoomGetAllFromHotelLocalTest.java`
(Mockito, matches `services/User/UserUpdateAllLocalTest.java` style):

1. Hotel missing → `NotFound`, room query never runs.
2. Anonymous caller → every room `wishlisted = false`, wishlist query never runs.
3. Authenticated caller → per-room `wishlisted` flag correct, `meta` computed.
4. Hotel with no rooms → empty `result`, `meta.total = 0`.

---

Implemented per [implement-feature.md](../../skill/implement-feature.md).
