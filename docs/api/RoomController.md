# RoomController

Base path: `/api/v1`
Source: [RoomController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/Rooms/RoomController.java)

Related: [RoomImageController](RoomImageController.md) (photos), [RoomTypeController](RoomTypeController.md), [AmenityController](AmenityController.md), [ViewController](ViewController.md), [DiscountController](DiscountController.md#post-apiv1roomiddiscounts) (attaching discounts to a room).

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
    "viewIds": [1],
    "discount_id": [1]
  }
  ```
  Required: `hotelId`, `name`, `price` (> 0), `capacity` (≥ 0), `allowSmoking`, `allowPets`, `thumbnail`, `cancellationPolicy`, `description`, `roomType`, `amenities_id`, `viewIds`. `discount_id` is optional.
- **Response:** `201 Created`, `data`: the created `Room`.
- Throws a `400` with an array of errors (`ExceptionMessageArrayList`) if referenced ids (hotel, room type, amenities, views) don't exist.

## `GET /api/v1/rooms/{id}`

- **Auth:** `ROOM_READ`
- **Path param:** `id` (Long)
- **Response** — `data`: the `Room` entity, including `hotel`, `images`, `roomType`, `amenities`, `views`, `discountDetails`.

## `DELETE /api/v1/rooms/{id}`

- **Auth:** `ROOM_DELETE`
- **Path param:** `id` (Long)
- **Response:** `200`, no body.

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
    "viewIds": [1],
    "discount_id": []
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
