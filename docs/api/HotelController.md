# HotelController

Base path: `/api/v1`
Source: [HotelController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/HotelController.java)

> Listing a hotel's rooms is **`GET /api/v1/hotel/{id_hotel}/rooms`** — served by
> `RoomController`, documented in [RoomController](RoomController.md#get-apiv1hotelid_hotelrooms).
> A hotel's room types (price, amenities, availability) are
> **`GET /api/v1/hotels/{id}/room-types`** — see [RoomTypeController](RoomTypeController.md).
> Hotel amenities are set with **`PUT /api/manager/hotel/amenities`** — see [AmenityController](AmenityController.md).

## `POST /api/v1/hotels`

- **Auth:** `HOTEL_CREATE`
- **Body:**
  ```json
  {
    "name": "Grand Saigon Hotel",
    "address": "123 Le Loi, District 1",
    "image": "https://cdn.example.com/hotels/grand-saigon.jpg",
    "latitude": "10.7769",
    "longitude": "106.7009",
    "wardId": 2
  }
  ```
  All fields required. `image` is a URL/path string (not a multipart upload). `wardId` references a [Ward](WardController.md).
- **Response:** `201 Created`, `data`: the created `Hotel` entity (`rooms`, `roomTypes` and `amenities` are not serialized).

## `PUT /api/v1/hotels`

- **Auth:** `HOTEL_UPDATE`
- **Body:**
  ```json
  {
    "id": 1,
    "name": "Grand Saigon Hotel",
    "address": "123 Le Loi, District 1",
    "latitude": "10.7769",
    "longitude": "106.7009",
    "image": "https://cdn.example.com/hotels/grand-saigon.jpg",
    "wardId": 2
  }
  ```
  All fields required.
- **Response** — `data`: the updated `Hotel`.

## `GET /api/v1/hotels/{id}`

- **Auth:** `HOTEL_READ`
- **Path param:** `id` (Long)
- **Response** — `data`: [`ResHotelDTo`](../../src/main/java/com/Mini_OTA/rebuild/domain/response/Hotel/ResHotelDTo.java):
  ```json
  {
    "id": 1,
    "name": "Grand Saigon Hotel",
    "address": "123 Le Loi, District 1",
    "image": "https://cdn.example.com/hotels/grand-saigon.jpg",
    "latitude": "10.7769",
    "longitude": "106.7009",
    "ward": { "id": 2, "name": "Ben Thanh" },
    "rooms": [
      { "id": 55, "roomNumber": "101", "floor": 1, "status": "AVAILABLE",
        "roomType": { "id": 12, "name": "Deluxe" }, "views": [{ "id": 1, "name": "View biển", "icon": "view-bien" }],
        "discounts": [{ "id": 7, "name": "Ưu đãi mùa thu", "discountValue": 20, "discountUnit": "PERCENT",
                        "startDate": "2026-11-01", "endDate": "2026-11-30" }] }
    ],
    "averagePrice": 1350000.00,
    "amenities": [{ "id": 13, "name": "Hồ bơi", "icon": "ho-boi", "scope": "HOTEL" }]
  }
  ```
  - `rooms`: physical rooms as `ResRoomDTO` plus `discounts` (active, not-ended discount tags of that room, `[]` when none — DISCOUNT_API.md section 4). The price is in `roomType.price` (full room type: `GET /api/v1/room-types/{id}` or `GET /api/v1/hotels/{id}/room-types`). The same `rooms[]` shape is used by `GET /api/v1/hotels` and `GET /api/v1/hotels/nearby`.
  - `averagePrice`: AVG of the hotel's room type prices; `null` when the hotel has no room type.
  - `amenities`: HOTEL-scope amenities (list endpoints return `[]` here).

## `GET /api/v1/hotels`

- **Auth:** `HOTEL_READ`
- **Query params:** `filter` (turkraft spring-filter syntax against `Hotel` fields, e.g. `?filter=name~'Saigon'`) + standard `Pageable` params (`page` **1-indexed**, `size`, `sort`).
- **Response** — `data`: [`ResHotelPaginate`](../../src/main/java/com/Mini_OTA/rebuild/domain/response/Hotel/ResHotelPaginate.java):
  ```json
  {
    "meta": { "page": 1, "pageSize": 10, "pages": 1, "total": 1 },
    "result": [ { "id": 1, "name": "Grand Saigon Hotel", "...": "..." } ]
  }
  ```

## `DELETE /api/v1/hotels/{id}`

- **Auth:** `HOTEL_DELETE_OWN` (own hotel only) or `HOTEL_DELETE_ALL`
- **Path param:** `id` (Long)
- **Also deletes** the hotel's rooms and room types, all images of the hotel, its rooms and room types (`media_assets`: thumbnails + 360° panoramas — the R2 objects are removed once the transaction commits) plus the hotel's whole 360° tour.
- **`409`** when any room of the hotel has bookings (booking history is never cascade-deleted). One transaction: if the delete fails, nothing is removed. No `409`: hotspots only link panoramas of the same hotel, so nothing outside is left pointing in.
- **Response:** `200`, no body.

## Not currently active

`GET /api/v1/hotels/{id}/thumbnail` is present in the security allowlist as a public route but is **commented out** in the controller — calling it will 404 until re-enabled.
