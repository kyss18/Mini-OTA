# RoomController

Base path: `/api/v1`
Source: [RoomController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/RoomController.java)

Related: [RoomImageController](RoomImageController.md) (photos), [RoomTypeController](RoomTypeController.md), [AmenityController](AmenityController.md), [ViewController](ViewController.md), [DiscountController](DiscountController.md) (discounts pick their rooms via `roomIds`).

## `POST /api/v1/rooms`

- **Auth:** `ROOM_CREATE`
- **Body:**
  ```json
  {
    "hotelId": 1,
    "name": "Deluxe King Room",
    "price": 120.00,
    "capacity": 2,
    "allowSmoking": false,
    "allowPets": false,
    "thumbnail": "https://cdn.example.com/rooms/deluxe-king.jpg",
    "cancellationPolicy": true,
    "description": "Spacious room with a king bed and city view.",
    "roomType": { "id": 1 },
    "amenities_id": [1, 2],
    "viewIds": [1]
  }
  ```
  Required: `hotelId`, `name`, `price` (> 0), `capacity` (≥ 0), `allowSmoking`, `allowPets`, `thumbnail`, `cancellationPolicy`, `description`, `roomType`, `amenities_id`, `viewIds`. Discounts are no longer set on the room; use `roomIds` on [DiscountController](DiscountController.md). An old `discount_id` field is ignored.
- **Response:** `201 Created`, `data`: the created `Room`.
- Throws a `400` with an array of errors (`ExceptionMessageArrayList`) if referenced ids (hotel, room type, amenities, views) don't exist.

## `GET /api/v1/rooms/{id}`

- **Auth:** Public (`SecurityConfig.PUBLIC_GET_ENDPOINTS`, no `@PreAuthorize`).
- **Path param:** `id` (Long)
- **Response** — `data`: [`ResRoomDTo`](../../src/main/java/com/Mini_OTA/rebuild/domain/response/Rooms/ResRoomDTo.java) — an allowlist of public `Room` fields (`id`, `name`, `price`, `thumbnail`, `capacity`, `allowSmoking`, `allowPets`, `cancellationPolicy`, `description`, `createdAt`, `updatedAt`, `createdBy`, `updatedBy`, `roomType`, `amenities`, `images`, `discounts`) plus:
  - `discounts` — active, not-expired discount tags for this room (`[]` if none). See [DiscountController](DiscountController.md#where-guests-see-discounts).
  - `wishlisted` (boolean) — `true` when the request carries a valid bearer token **and** the caller has this room saved in `wishlists`; `false` otherwise (including anonymous callers). The membership check is a single `count > 0` query.
  - `minDate` / `maxDate` (`yyyy-MM-dd`) — the bookable window, recomputed on every fetch: `minDate` = now + 36 hours, `maxDate` = now + 2 months.
  - `unavailableRanges` — array of `{ "startDate": "yyyy-MM-dd", "endDate": "yyyy-MM-dd" }`, one per existing booking of this room that overlaps the window (`checkIn < maxDate AND checkOut > minDate`), each clamped to the window (`startDate = max(checkIn, minDate)`, `endDate = min(checkOut, maxDate)`). Bookings entirely outside the window are excluded. Fetched with one query; clamping is in memory. There is no availability table — this is derived from `bookings` each time.
  ```json
  {
    "minDate": "2026-09-11",
    "maxDate": "2026-11-09",
    "unavailableRanges": [
      { "startDate": "2026-09-11", "endDate": "2026-09-12" },
      { "startDate": "2026-11-05", "endDate": "2026-11-09" }
    ]
  }
  ```
- Not found → `400` (`ExceptMessage` "This room is not exist").

## `GET /api/v1/rooms/me`

- **Auth:** valid JWT only, no permission needed.
- **Purpose:** list every room of the caller's own hotel. No hotel id is sent: the hotel is the one linked to the JWT user (`User.hotel`), so staff linked to the hotel can call it too.
- **Response** — `data`: array of `Room` (same shape as in `POST /api/v1/rooms`), not paginated; `[]` if the hotel has no rooms.
- **`401`** — missing or invalid JWT.
- **`403`** — the caller is not linked to any hotel ("You do not own any hotel").

## `GET /api/v1/hotel/{id_hotel}/rooms`

- **Auth:** Public (`SecurityConfig.PUBLIC_GET_ENDPOINTS`, no `@PreAuthorize`).
- **Purpose:** list every room of one hotel, paginated, for catalog browsing.
- **Path param:** `id_hotel` (Long)
- **Query params:** standard `Pageable` — `page` (**0-indexed**), `size`, `sort`. No filter param.
- **Response** — `data`: [`ResRoomPaginate`](../../src/main/java/com/Mini_OTA/rebuild/domain/response/Rooms/ResRoomPaginate.java) — `meta` + `result`, where each `result` item is a `ResRoomDTo` (same shape as `GET /api/v1/rooms/{id}`, including `wishlisted`):
  ```json
  {
    "meta": { "current": 1, "pageSize": 10, "totalPages": 1, "total": 2 },
    "result": [
      { "id": 1, "name": "Deluxe King Room", "price": 120.00, "...": "...", "wishlisted": false }
    ]
  }
  ```
  - `meta.current` is **1-indexed** (`page + 1`); `meta.pageSize` echoes the requested `size`.
  - `wishlisted` per room: `false` for anonymous callers; `true`/`false` per room when a valid bearer token is sent.
  - `minDate` / `maxDate` / `unavailableRanges` are **only populated by `GET /api/v1/rooms/{id}`**; on this list endpoint they are `null`.
- **Hotel not found** → `404` (`NotFound` "Hotel not found"). An existing hotel with no rooms → `200` with `result: []`.

## `DELETE /api/v1/rooms/{id}`

- **Auth:** `ROOM_DELETE_OWN` (own hotel's rooms only) or `ROOM_DELETE_ALL`
- **Path param:** `id` (Long)
- **Query param:** `cascade` (boolean, default `false`) — see `409` below.
- **Also deletes** every image of the room (`media_assets`: thumbnail + 360° panoramas — the R2 objects are removed once the transaction commits) and the room's tour scenes/hotspots (DB `ON DELETE CASCADE`). Everything runs in one transaction: if the delete fails, nothing is removed.
- **Response:** `200`, no body.
- **`409 Conflict`** — when `cascade=false` and a hotspot of a panorama *outside* the room (typically the hallway "enter room" hotspot) points at one of the room's panoramas. `error` is an array of lines like `«Panorama 1» (Hành lang / khách sạn) › hotspot «Vào phòng»`. Repeat the call with `cascade=true` to delete anyway; those hotspots are removed with the room, other hotspots are untouched. Hotspots between panoramas of the same room don't count (they disappear together).

## `PUT /api/v1/rooms`

- **Auth:** `ROOM_UPDATE`
- **Body:**
  ```json
  {
    "roomId": 3,
    "name": "Deluxe King Room",
    "price": 130.00,
    "capacity": 2,
    "thumbnail": "https://cdn.example.com/rooms/deluxe-king.jpg",
    "allowSmoking": false,
    "allowPets": false,
    "cancellationPolicy": true,
    "description": "Updated description.",
    "amenities_id": [1, 2, 3],
    "viewIds": [1]
  }
  ```
  Required: `roomId`, `name`, `price` (> 0), `capacity` (≥ 0), `thumbnail`, `allowSmoking`, `allowPets`. The rest are optional and, when provided, replace the room's current associations.
- **Response** — `data`: the updated `Room`.

## `DELETE /api/v1/relationships`

- **Auth:** `ROOM_UPDATE`
- **Purpose:** detach specific amenities and/or views from a room without touching other room fields.
- **Body:**
  ```json
  {
    "room_id": 3,
    "amenities_id": [2],
    "viewIds": [1]
  }
  ```
  All fields required (pass an empty array for the dimension you don't want to change).
- **Response** — `data`: the updated `Room`.

## Not currently active

`GET /api/v1/rooms/{id}/thumbnail` is in the security allowlist as public but is **commented out** in the controller.
