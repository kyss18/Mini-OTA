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

## `GET /api/v1/hotels/me`

- **Auth:** `HOTEL_READ` (logged in)
- **Purpose:** the hotel the calling owner/staff manages (`User.hotel`) — used by the `/partner` portal.
- **Response** — `data`: `ResHotelDTo` (same shape as below, with `rooms`). Each room now includes `views` (`[{ id, name, icon }]`).
- System admin (hotel id `0`) or an account without a hotel → **404** `You are not managing any hotel`.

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

- **Auth:** `HOTEL_DELETE_OWN` (own hotel only) or `HOTEL_DELETE_ALL`
- **Path param:** `id` (Long)
- **Also deletes** all images of the hotel and of every one of its rooms (`media_assets`: thumbnails + 360° panoramas — the R2 objects are removed once the transaction commits) plus the hotel's whole 360° tour. One transaction: if the delete fails, nothing is removed. No `409`: hotspots only link panoramas of the same hotel, so nothing outside is left pointing in.
- **Response:** `200`, no body.

## Not currently active

`GET /api/v1/hotels/{id}/thumbnail` is present in the security allowlist as a public route but is **commented out** in the controller — calling it will 404 until re-enabled.
