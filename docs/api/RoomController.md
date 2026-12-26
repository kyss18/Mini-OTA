# RoomController

Base paths: `/api/manager` (manager) and `/api/v1` (public)
Source: [RoomController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/RoomController.java)
Spec: [RemakeRelationshipApi.md](../modules/Room/RemakeRelationshipApi.md) §2

Related: [RoomTypeController](RoomTypeController.md) (price, amenities), [ViewController](ViewController.md),
[DiscountController](DiscountController.md) (discounts pick room types via `roomTypeIds`).

A room is a **physical room** (`101`, `102`...): `roomNumber`, `floor`, `status` (`AVAILABLE` | `MAINTENANCE`),
`roomType`, `views`. `UNIQUE(hotel_id, room_number)`. Invariant: `room.hotel == room.roomType.hotel` — the
service sets the hotel from the room type, never from the request. Adding/removing rooms does **not** change
`Hotel.averagePrice`.

Manager rules: hotel comes from the logged-in user; no hotel (or system admin) → `403`; a room or room type of
another hotel → `404`. `hotelId` in a body is ignored.

## Response — `ResRoomDTO` (manager endpoints, `GET /rooms/me`, hotel detail `rooms[]`)

```json
{
  "id": 55,
  "roomNumber": "101",
  "floor": 1,
  "status": "AVAILABLE",
  "roomType": { "id": 12, "name": "Deluxe Sea View", "price": 1500000 },
  "views": [{ "id": 1, "name": "View biển", "icon": "view-bien" }]
}
```

## `POST /api/manager/rooms`

- **Auth:** JWT + `ROOM_CREATE`
- **Body** (`ReqRoomDTO`):
  ```json
  { "roomNumber": "101", "floor": 1, "roomTypeId": 12, "viewIds": [1, 2], "status": "AVAILABLE" }
  ```

  | Field | Required | Rules |
  |---|---|---|
  | roomNumber | yes | trimmed, 1–20 chars, `^[A-Za-z0-9-]+$`, unique per hotel → `409` |
  | floor | no | -5..200 |
  | roomTypeId | yes | must belong to the caller's hotel → else `404` |
  | viewIds | no | duplicates removed; each must exist → else `400` naming the ids |
  | status | no | `AVAILABLE` (default) \| `MAINTENANCE` |
- **Response:** `201`, `data`: `ResRoomDTO`.

## `POST /api/manager/rooms/bulk`

- **Auth:** JWT + `ROOM_CREATE`
- **Body** (`ReqBulkRoomDTO`):
  ```json
  { "roomTypeId": 12, "floor": 2, "roomNumbers": ["201", "202", "203"], "viewIds": [2] }
  ```
  `roomNumbers`: required, 1–100 items, each follows the roomNumber rules; duplicates inside the list
  (ignoring case) → `400`.
- **All-or-nothing:** if any number already exists in the hotel → `409`, `error` lists one line per
  conflicting number, nothing is saved.
- **Response:** `201`, `data`: array of `ResRoomDTO` (status `AVAILABLE`).

## `PUT /api/manager/rooms/{id}`

- **Auth:** JWT + `ROOM_UPDATE_OWN` or `ROOM_UPDATE_ALL`
- **Body:** same as create (full replace; `viewIds` replaces the set). `status` omitted/null keeps the current status.
- Changing `roomTypeId` also updates the room's 360° scenes (`panorama_scenes.room_type_id`).
- New `roomTypeId` must be in the same hotel (`404`); `room.hotel` never changes; `roomNumber` uniqueness
  is re-checked excluding the room itself (`409`).
- **Response:** `200`, `data`: `ResRoomDTO`.

## `PATCH /api/manager/rooms/{id}/status`

- **Auth:** JWT + `ROOM_UPDATE_OWN` or `ROOM_UPDATE_ALL`
- **Body:** `{ "status": "MAINTENANCE" }` (required)
- **Response:** `200`, `data`: `ResRoomDTO`.

## `DELETE /api/manager/rooms/{id}?cascade=false`

- **Auth:** JWT + `ROOM_DELETE_OWN` or `ROOM_DELETE_ALL`
- **Response:** `200`, no body. Deletes the room's media (R2 files after commit) and its tour scenes.
- **`409`:**
  - the room still has held nights from today on (active `room_calendar` rows: `PROCESSING`/`Completed`, or `Pending` not yet expired);
  - any booking history (bookings are never cascade-deleted) — set the room to `MAINTENANCE` instead;
  - `cascade=false` and a hotspot outside the room points at one of its panoramas (repeat with `cascade=true`).
- `404` if the room is not in the caller's hotel.

## `GET /api/manager/rooms?roomTypeId=`

- **Auth:** JWT only (caller must belong to a hotel). `roomTypeId` optional filter (`404` if not in the hotel).
- **Response:** `data`: array of `ResRoomDTO`.

## `GET /api/manager/rooms/{id}`

- **Auth:** JWT only. `404` if not in the caller's hotel. **Response:** `ResRoomDTO`.

## `GET /api/v1/rooms/me`

- **Auth:** valid JWT only, no permission needed. `403` if the caller has no hotel.
- **Response:** `data`: array of `ResRoomDTO` for the caller's hotel.

## `GET /api/v1/rooms/{id}`

- **Auth:** Public.
- **Response** — `data`: `ResRoomDetailDTO`:
  ```json
  {
    "id": 55, "roomNumber": "101", "floor": 1, "status": "AVAILABLE",
    "roomType": { "id": 12, "name": "Deluxe Sea View", "price": 1500000, "...": "full ResRoomTypeDTO, availableRooms null" },
    "views": [{ "id": 1, "name": "View biển", "icon": "view-bien" }],
    "createdAt": "2026-12-01 10:00:00", "updatedAt": null, "createdBy": "owner@x.com", "updatedBy": null,
    "discounts": [],
    "wishlisted": false,
    "minDate": "2026-12-05", "maxDate": "2027-02-03",
    "unavailableRanges": [{ "startDate": "2026-12-10", "endDate": "2026-12-12" }]
  }
  ```
  `discounts` = this room's discount tags; `wishlisted` only true with a valid token.
  Booking window (shared with `POST /api/v1/rooms/unavailable-ranges`): `minDate` = date part of now + 36h,
  `maxDate` = today + 2 months. `unavailableRanges` = held nights of the room in `[minDate, maxDate)`, read from
  `room_calendar`. Consecutive nights are merged into `{ startDate = first night, endDate = last night + 1 }`, so
  back-to-back bookings 10→12 and 12→14 give `[{ "startDate": "…-10", "endDate": "…-14" }]`. Ranges are always
  inside the window (`startDate >= minDate`, `endDate <= maxDate`). Held = `PROCESSING`, `Completed`, or `Pending`
  not yet expired; an expired `Pending` booking does not block dates even if the cron has not cancelled it yet.
- Not found → `400` ("This room is not exist").

## `GET /api/v1/hotel/{id_hotel}/rooms`

- **Auth:** Public. Standard `Pageable` (`page` 1-indexed, `size`, `sort`).
- **`sort`** (e.g. `sort=price,desc`): allowed properties are `id`, `roomNumber`, `floor`, `status`, `createdAt`, `updatedAt`, `roomType.name`, `roomType.price`, `roomType.capacity`. The legacy names still work and are mapped: `price` → `roomType.price`, `capacity` → `roomType.capacity`, `name` → `roomNumber`. Any other property → `400` `"Unsupported sort property: <name>. Allowed: ..."`.
- **Response:** `data`: `{ meta, result: ResRoomDetailDTO[] }` (`minDate`/`maxDate`/`unavailableRanges` = `null`).
- Hotel not found → `404`.

## `POST /api/v1/rooms/unavailable-ranges`

- **Auth:** Public. **Body:** `{ "roomIds": [1, 2] }` — unchanged.
- **Response:** `data`: one `{ roomId, unavailableRanges }` per distinct roomId (duplicates removed); a free room
  gets `[]`. Ranges use the same window and merge rules as `GET /api/v1/rooms/{id}` (from `minDate`, not today), so
  both endpoints return the same ranges for the same room.
- Any roomId that does not exist → `404` ("Room not found: {id}").

## Removed

`POST /api/v1/rooms`, `PUT /api/v1/rooms`, `DELETE /api/v1/rooms/{id}` (→ `/api/manager/rooms`),
`DELETE /api/v1/relationships` (amenities now live on the room type; views are replaced by `PUT /api/manager/rooms/{id}`).
