# Spec: Request bodies for RoomType and Room APIs

Implement the request DTOs, validation and endpoints below exactly as specified.
Use Java records (or classes, following project style) named `Req*DTO`, with
jakarta.validation annotations. Validation errors → 400 with a per-field error list
in the project's existing error format.

## General rules
- NEVER accept `hotelId` in any request body. The hotel is always resolved from the
  logged-in MANAGER (`currentUserHotelId()`). If a client sends `hotelId`, ignore it.
- NEVER accept `id`, `createdAt`, `createdBy`, `updatedAt`, `updatedBy`, `averagePrice`
  in request bodies.
- Strings: trim before validating/saving. Blank after trim = missing.
- Id lists: duplicates are removed; empty list or null = "none".
- Unknown/invalid ids in id lists → 400 with message naming the invalid ids.

---

## 1. RoomType

### Create — `POST /api/manager/room-types`
```json
{
  "name": "Deluxe Sea View",
  "price": 1500000,
  "capacity": 2,
  "allowSmoking": false,
  "allowPets": false,
  "cancellationPolicy": true,
  "description": "Phòng 35m², giường king, ban công",
  "thumbnail": "https://.../deluxe.jpg",
  "images": ["https://.../1.jpg", "https://.../2.jpg"],
  "amenityIds": [3, 4, 5]
}
```

| Field | Type | Required | Rules |
|---|---|---|---|
| name | string | yes | 1–100 chars; unique per hotel (case-insensitive) → 409 if duplicate |
| price | decimal | yes | > 0, max 2 decimal places |
| capacity | integer | yes | 1–20 |
| allowSmoking | boolean | no | default false |
| allowPets | boolean | no | default false |
| cancellationPolicy | boolean | no | default false |
| description | string | no | max 2000 chars |
| thumbnail | string | no | URL / uploaded file path, max 500 chars |
| images | string[] | no | max 20 items, each max 500 chars |
| amenityIds | long[] | no | each must exist AND have scope = ROOM, else 400 |

### Update — `PUT /api/manager/room-types/{id}`
- Same body and rules as Create (full replace).
- `amenityIds` and `images` replace the existing sets entirely.
- RoomType must belong to the manager's hotel, else 404.
- If `price` changed → call `recalculateAveragePrice(hotelId)`.

### Delete — `DELETE /api/manager/room-types/{id}`
- No body. 409 if the RoomType still has rooms or bookings.

### Response — `ResRoomTypeDTO`
```json
{
  "id": 12,
  "name": "Deluxe Sea View",
  "price": 1500000,
  "capacity": 2,
  "allowSmoking": false,
  "allowPets": false,
  "cancellationPolicy": true,
  "description": "...",
  "thumbnail": "...",
  "images": ["..."],
  "amenities": [{ "id": 3, "name": "Minibar", "scope": "ROOM" }],
  "views": [{ "id": 1, "name": "Biển" }],
  "totalRooms": 5,
  "availableRooms": 3,
  "discounts": []
}
```
- `views` = DISTINCT views aggregated from the type's rooms.
- `availableRooms` only when checkIn/checkOut are given (public API), otherwise null.
- `discounts` is never null (empty array).
- No `hotel` or `rooms` back-references.

---

## 2. Room

### Create — `POST /api/manager/rooms`
```json
{
  "roomNumber": "101",
  "floor": 1,
  "roomTypeId": 12,
  "viewIds": [1, 2],
  "status": "AVAILABLE"
}
```

| Field | Type | Required | Rules |
|---|---|---|---|
| roomNumber | string | yes | 1–20 chars, pattern `^[A-Za-z0-9-]+$`; unique per hotel → 409 |
| floor | integer | no | -5 to 200 |
| roomTypeId | long | yes | must belong to the manager's hotel, else 404 |
| viewIds | long[] | no | each must exist, else 400 |
| status | enum | no | AVAILABLE \| MAINTENANCE; default AVAILABLE |

Service sets `room.roomType = roomType` AND `room.hotel = roomType.hotel`.

### Bulk create — `POST /api/manager/rooms/bulk`
```json
{
  "roomTypeId": 12,
  "floor": 2,
  "roomNumbers": ["201", "202", "203"],
  "viewIds": [2]
}
```
- `roomNumbers`: required, 1–100 items, each follows the roomNumber rules,
  no duplicates within the list.
- All-or-nothing: if ANY number already exists in the hotel → 409 listing the
  conflicting numbers, nothing saved.

### Update — `PUT /api/manager/rooms/{id}`
- Same body as Create (full replace; `viewIds` replaces the set).
- Room must belong to the manager's hotel, else 404.
- New `roomTypeId` must belong to the SAME hotel, else 404; `room.hotel` never changes.
- Changing `roomNumber` re-checks uniqueness (excluding itself).

### Update status only — `PATCH /api/manager/rooms/{id}/status`
```json
{ "status": "MAINTENANCE" }
```

### Delete — `DELETE /api/manager/rooms/{id}`
- No body. 409 if the room has upcoming (non-cancelled, checkOut >= today) bookings.

### Response — `ResRoomDTO`
```json
{
  "id": 55,
  "roomNumber": "101",
  "floor": 1,
  "status": "AVAILABLE",
  "roomType": { "id": 12, "name": "Deluxe Sea View" },
  "views": [{ "id": 1, "name": "Biển" }, { "id": 2, "name": "Thành phố" }]
}
```
- No `hotel` object, no price/amenities (those belong to roomType).

---

## 3. Hotel amenities (related)
`PUT /api/manager/hotel/amenities`
```json
{ "amenityIds": [1, 2, 7] }
```
- Each id must exist AND have scope = HOTEL, else 400. Replaces the whole set.

---

## Deliverables
- Request/response DTOs, validation, controllers and service changes for the above.
- Update the Room and RoomType test cases to cover every rule in the tables
  (required fields, ranges, uniqueness 409, wrong hotel 404, wrong scope 400,
  hotelId in body is ignored, bulk all-or-nothing).
- Report the final list of endpoints with request/response examples for the frontend.
