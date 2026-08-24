# RoomTypeController

Base path: `/api/v1`
Source: [RoomTypeController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/Rooms/RoomTypeController.java)

Simple lookup entity used by [Rooms](RoomController.md) (`roomType` field), e.g. "Single", "Double", "Suite".

## `GET /api/v1/roomtype/{id}`

- **Auth:** `ROOM_TYPE_READ`
- **Path param:** `id` (Long)
- **Response** — `data`: the `RoomType` entity (`id`, `roomTypeName`).

## `POST /api/v1/roomtype`

- **Auth:** `ROOM_TYPE_CREATE`
- **Body:**
  ```json
  { "roomTypeName": "Suite" }
  ```
- **Response** — `data`: the created `RoomType`.

## `PUT /api/v1/roomtype`

- **Auth:** `ROOM_TYPE_UPDATE`
- **Body:**
  ```json
  { "roomTypeId": 2, "roomTypeName": "Suite" }
  ```
- **Response** — `data`: the updated `RoomType`.

## `DELETE /api/v1/roomtype/{id}`

- **Auth:** `ROOM_TYPE_DELETE`
- **Path param:** `id` (Long)
- **Response:** `200`, no body.
