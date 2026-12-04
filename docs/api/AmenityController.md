# AmenityController

Base paths: `/api/v1` and `/api/manager`
Source: [AmenityController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/AmenityController.java)

Amenities have a `scope`: `HOTEL` (hotel-wide, e.g. pool, parking; assigned to a hotel through `hotel_amenities`)
or `ROOM` (in-room, e.g. minibar; assigned to a [room type](RoomTypeController.md) through `room_type_amenities`).
Names are trimmed and unique **per scope**, ignoring case (`" Wifi "` = `"wifi"`), `UNIQUE(name, scope)`.
Only ADMIN can create/update/delete amenities (the owner role no longer gets `AMENITY_CREATE/UPDATE/DELETE`);
managers only assign them.

Entity shape: `{ "id": 1, "name": "Minibar", "icon": "minibar", "scope": "ROOM" }`

## `POST /api/v1/amenity`

- **Auth:** `AMENITY_CREATE`
- **Body:** `{ "name": "Hồ bơi", "icon": "pool", "scope": "HOTEL" }` — `name`, `icon` required; `scope` defaults to `ROOM`.
- **Response:** `201`, `data`: the created amenity. Duplicate name in the same scope → `409`.

## `GET /api/v1/amenity?scope=HOTEL|ROOM`

- **Auth:** Public. `scope` optional (all when omitted).
- **Response:** `data`: array of amenities.

## `PUT /api/v1/amenity`

- **Auth:** `AMENITY_UPDATE`
- **Body:** `{ "id": 1, "name": "Minibar", "icon": "minibar", "scope": "ROOM" }` — `scope` optional (kept when omitted).
- **Errors:** `404` not found; `409` duplicate name in the scope; `409` changing the scope of an amenity that is
  assigned to room types or hotels.

## `DELETE /api/v1/amenity/{id}`

- **Auth:** `AMENITY_DELETE`
- Detaches the amenity from every room type / hotel, then deletes it.
- **Response:** `data`: `{ "roomTypeIds": [..], "hotelIds": [..] }` (what it was detached from). `404` if not found.

## `POST /api/v1/amenity_list`

- **Auth:** `AMENITY_CREATE`
- **Body:** `[ { "name": "Wifi miễn phí", "icon": "wifi", "scope": "ROOM" }, { "name": "Spa", "icon": "spa", "scope": "HOTEL" } ]`
- Items whose name already exists in their scope (or repeat in the list) are skipped.
- **Response:** `201`, `data`: the created amenities.

## `PUT /api/manager/hotel/amenities`

- **Auth:** JWT + `HOTEL_UPDATE_OWN` or `HOTEL_UPDATE_ALL`; the hotel is the caller's own (`403` if none).
- **Body:** `{ "amenityIds": [1, 2, 7] }` — replaces the hotel's whole set; `[]`/`null` clears it; duplicates removed.
- Each id must exist with scope `HOTEL`, else `400` naming the ids.
- **Response:** `200`, `data`: array of the hotel's amenities (`id`, `name`, `icon`, `scope`).
