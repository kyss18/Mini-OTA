# BookingController

Base path: `/api/v1`
Source: [BookingController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/BookingController.java)

## `POST /api/v1/bookings`

- **Auth:** `BOOKING_CREATE`
- **Body:**
  ```json
  {
    "roomId": 3,
    "checkIn": "2026-09-10",
    "checkOut": "2026-09-12"
  }
  ```
  `roomId`, `checkIn`, `checkOut` required (dates as `yyyy-MM-dd`). No discount code is sent: the backend applies the best active discount per room per night and returns `subtotalAmount`, `discountAmount`, `payableAmount` (= `totalAmount`) and `rooms[].discounts[]` — see [DiscountController](DiscountController.md#booking-and-payment).
- **Response:** `201 Created`, `data`: the created `Booking` (booked by the currently authenticated user).
- Returns a `400` with an array of errors if the room is unavailable for the given dates.
- Returns `409` (error array) if any room has `status = MAINTENANCE` ("Room {id} is under maintenance and cannot be booked"). The price per night is the room's room type `price`; `rooms[].roomName` is `"<room type name> - <room number>"`.

## `GET /api/v1/bookings`

- **Auth:** `BOOKING_VIEW_ALL`
- **Purpose:** admin/staff view of every booking in the system.
- **Response** — `data`: array of all `Booking`s.

## `GET /api/v1/bookings/me`

- **Auth:** `BOOKING_VIEW_OWN`
- **Response** — `data`: array of the current authenticated user's own `Booking`s.

## `PATCH /api/v1/bookings/{id}/cancel`

- **Auth:** `BOOKING_CANCEL`
- **Path param:** `id` — booking id.
- **Response:** `200`, no body. Sets the booking's `paymentStatus`/state to cancelled (service-controlled).

## `GET /api/v1/bookings/{id}`

- **Auth:** `BOOKING_VIEW_ALL` **or** `BOOKING_VIEW_OWN`
- **Path param:** `id` — booking id.
- **Response** — `data`: the matching `Booking`, including `user`, `room`, `discount`, `checkIn`/`checkOut`, `amount`, `paymentStatus`, `bookingDate`, `expirationTime`.
