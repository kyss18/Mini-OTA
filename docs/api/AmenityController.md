# AmenityController

Base path: `/api/v1`
Source: [AmenityController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/Amenity/AmenityController.java)

Lookup entity attached to [Rooms](RoomController.md) (`amenities_id`), e.g. "Free Wi-Fi", "Air Conditioning".

## `POST /api/v1/amenity`

- **Auth:** `AMENITY_CREATE`
- **Body:**
  ```json
  { "name": "Free Wi-Fi", "icon": "wifi" }
  ```
  Both fields required.
- **Response:** `201 Created`, `data`: the created `Amenities`.

## `GET /api/v1/amenity`

- **Auth:** `AMENITY_READ`
- **Response** — `data`: array of all `Amenities`.

## `PUT /api/v1/amenity`

- **Auth:** `AMENITY_UPDATE`
- **Body:**
  ```json
  { "id": 1, "name": "Free Wi-Fi", "icon": "wifi" }
  ```
- **Response** — `data`: the updated `Amenities`.

## `DELETE /api/v1/amenity/{id}`

- **Auth:** `AMENITY_DELETE`
- **Path param:** `id` (Long)
- **Response** — `data`: the list of `Room`s that referenced this amenity (i.e. rooms affected by the deletion), not the deleted amenity itself.

## `POST /api/v1/amenity_list`

- **Auth:** `AMENITY_CREATE`
- **Purpose:** bulk-create amenities in one call.
- **Body:**
  ```json
  [
    { "name": "Free Wi-Fi", "icon": "wifi" },
    { "name": "Pool", "icon": "pool" }
  ]
  ```
- **Response:** `201 Created`, `data`: array of created `Amenities`.
