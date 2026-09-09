# HotelController

Base path: `/api/v1`
Source: [HotelController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/Hotels/HotelController.java)

> Listing a hotel's rooms is **`GET /api/v1/hotel/{id_hotel}/rooms`** — served by
> `RoomController`, documented in [RoomController](RoomController.md#get-apiv1hotelid_hotelrooms).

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
- **Response:** `201 Created`, `data`: the created `Hotel` entity.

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
    "rooms": [ ]
  }
  ```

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

- **Auth:** `HOTEL_DELETE`
- **Path param:** `id` (Long)
- **Response:** `200`, no body. Also removes on-disk uploaded images for the hotel (`app.storage.hotel-root`), if any.

## Not currently active

`GET /api/v1/hotels/{id}/thumbnail` is present in the security allowlist as a public route but is **commented out** in the controller — calling it will 404 until re-enabled.
