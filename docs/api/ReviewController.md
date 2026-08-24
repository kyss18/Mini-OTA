# ReviewController

Base path: `/api/v1`
Source: [ReviewController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/Review/ReviewController.java)

Reviews can be left on either a [Hotel](HotelController.md) or a [Room](RoomController.md); a given `Review` record has one or the other set.

## `POST /api/v1/hotels/{hotel_id}/reviews`

- **Auth:** `REVIEW_CREATE`
- **Path param:** `hotel_id` — the hotel being reviewed.
- **Body:**
  ```json
  { "rating": 5, "comment": "Great location and friendly staff." }
  ```
  `rating` required, integer 1–5. `comment` optional, up to 2000 characters.
- **Response** — `data`: the created `Review` (authored by the current user).

## `POST /api/v1/rooms/{room_id}/reviews`

- **Auth:** `REVIEW_CREATE`
- **Path param:** `room_id` — the room being reviewed.
- **Body:** same as above.
- **Response** — `data`: the created `Review`.

## `DELETE /api/v1/reviews/{id}`

- **Auth:** `REVIEW_DELETE`
- **Path param:** `id` — review id.
- **Response:** `200`, no body.

## `PATCH /api/v1/reviews/{id}`

- **Auth:** `REVIEW_UPDATE`
- **Path param:** `id` — review id.
- **Body:**
  ```json
  { "rating": 4, "comment": "Updated: still great, a bit noisy at night." }
  ```
  Both fields optional; `rating`, if present, must be 1–5.
- **Response** — `data`: the updated `Review`.

## `GET /api/v1/hotels/{hotelId}/reviews`

- **Auth:** `REVIEW_READ`
- **Path param:** `hotelId`
- **Response** — `data`: array of `Review`s for that hotel.

## `GET /api/v1/rooms/{roomId}/reviews`

- **Auth:** `REVIEW_READ`
- **Path param:** `roomId`
- **Response** — `data`: array of `Review`s for that room.

## `GET /api/v1/reviews/{id}`

- **Auth:** `REVIEW_READ`
- **Path param:** `id` — review id.
- **Response** — `data`: the matching `Review`.
