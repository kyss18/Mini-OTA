# RoomTypeController

Base paths: `/api/manager` (manager) and `/api/v1` (public)
Source: [RoomTypeController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/RoomTypeController.java)
Spec: [RemakeRelationshipApi.md](../modules/Room/RemakeRelationshipApi.md) §1

A room type belongs to **one hotel** (`room_types.hotel_id NOT NULL`, `UNIQUE(hotel_id, name)`).
It holds the price, capacity, policies, description, thumbnail, images and ROOM-scope amenities.
Physical rooms ([RoomController](RoomController.md)) point at a room type.

Manager rules:
- The hotel always comes from the logged-in user (`User.hotel`). `hotelId`, `id`, audit fields and
  `averagePrice` in the body are ignored.
- A caller with no hotel (or the system admin, hotel id 0) → `403`.
- A room type of another hotel → `404`.
- `Hotel.averagePrice` = AVG(room type price), recalculated on create, on a price change and on delete.

## Response — `ResRoomTypeDTO`

```json
{
  "id": 12,
  "name": "Deluxe Sea View",
  "price": 1500000,
  "capacity": 2,
  "allowSmoking": false,
  "allowPets": false,
  "cancellationPolicy": true,
  "description": "Phòng 35m², giường king, ban công",
  "thumbnail": "https://cdn.example.com/deluxe.jpg",
  "images": ["https://cdn.example.com/1.jpg", "https://cdn.example.com/2.jpg"],
  "amenities": [{ "id": 3, "name": "Minibar", "icon": "minibar", "scope": "ROOM" }],
  "views": [{ "id": 1, "name": "View biển", "icon": "view-bien" }],
  "totalRooms": 5,
  "availableRooms": 3,
  "discounts": []
}
```
- `views`: DISTINCT views of the type's rooms.
- `totalRooms`: number of physical rooms of this type.
- `availableRooms`: only when `checkIn` + `checkOut` are sent to a public endpoint; otherwise `null`.
  Counts rooms with status `AVAILABLE` and no non-cancelled booking (status not `Cancelled` /
  `REFUND_PENDING` / `REFUNDED`) overlapping `[checkIn, checkOut)`.
- `discounts`: always an array. Union of the active discount tags of the type's rooms (discounts are still
  attached to rooms).
- No `hotel` / `rooms` back-references.

## `POST /api/manager/room-types`

- **Auth:** JWT + `ROOM_TYPE_CREATE`
- **Body** (`ReqRoomTypeDTO`):
  ```json
  {
    "name": "Deluxe Sea View",
    "price": 1500000,
    "capacity": 2,
    "allowSmoking": false,
    "allowPets": false,
    "cancellationPolicy": true,
    "description": "Phòng 35m², giường king, ban công",
    "thumbnail": "https://cdn.example.com/deluxe.jpg",
    "images": ["https://cdn.example.com/1.jpg", "https://cdn.example.com/2.jpg"],
    "amenityIds": [3, 4, 5]
  }
  ```

  | Field | Required | Rules |
  |---|---|---|
  | name | yes | trimmed, 1–100 chars, unique per hotel ignoring case → `409` |
  | price | yes | > 0, at most 2 decimals |
  | capacity | yes | 1–20 |
  | allowSmoking / allowPets / cancellationPolicy | no | default `false` |
  | description | no | ≤ 2000 chars |
  | thumbnail | no | ≤ 500 chars |
  | images | no | ≤ 20 items, each ≤ 500 chars (blank items dropped, duplicates removed) |
  | amenityIds | no | duplicates removed; each must exist with scope `ROOM`, else `400` naming the ids |
- **Response:** `201`, `data`: `ResRoomTypeDTO`.
- **Errors:** `400` validation (per-field messages), `400` bad amenity ids, `403` no hotel / no permission, `409` duplicate name.

## `PUT /api/manager/room-types/{id}`

- **Auth:** JWT + `ROOM_TYPE_UPDATE`
- **Body:** same as create (full replace; `images` and `amenityIds` replace the existing sets).
- **Response:** `200`, `data`: `ResRoomTypeDTO`.
- **Errors:** as create, plus `404` when the type is not in the caller's hotel.

## `DELETE /api/manager/room-types/{id}`

- **Auth:** JWT + `ROOM_TYPE_DELETE`
- **Response:** `200`, no body. Also deletes the type's images and its `ROOM_TYPE` thumbnail media.
- **Errors:** `404` not in the caller's hotel; `409` when the type still has rooms and/or bookings
  (`error` lists both reasons). Nothing is cascaded.

## `GET /api/manager/room-types`

- **Auth:** JWT only (caller must belong to a hotel, else `403`).
- **Response:** `data`: array of `ResRoomTypeDTO` of the caller's hotel (`availableRooms` = `null`).

## `GET /api/manager/room-types/{id}`

- **Auth:** JWT only. `404` if not in the caller's hotel.
- **Response:** `data`: `ResRoomTypeDTO`.

## `GET /api/v1/hotels/{id}/room-types?checkIn=yyyy-MM-dd&checkOut=yyyy-MM-dd`

- **Auth:** Public (`SecurityConfig.PUBLIC_GET_ENDPOINTS`).
- **Query:** `checkIn`, `checkOut` optional but must be sent together; `checkOut <= checkIn` → `400`.
- **Response:** `data`: array of `ResRoomTypeDTO` (with `availableRooms` when the dates are sent).
- **Errors:** `404` hotel not found, `400` bad dates.

## `GET /api/v1/room-types/{id}?checkIn=&checkOut=`

- **Auth:** Public.
- **Response:** `data`: `ResRoomTypeDTO`. `404` if not found.

## Removed

`GET/POST/PUT /api/v1/roomtype`, `DELETE /api/v1/roomtype/{id}` (global room types no longer exist).
