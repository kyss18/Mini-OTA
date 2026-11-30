# BookingController

Base path: `/api/v1`
Source: [BookingController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/Booking/BookingController.java)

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

## `GET /api/v1/bookings`

- **Auth:** `BOOKING_VIEW_ALL`
- **Purpose:** admin/staff view of every booking in the system.
- **Response** — `data`: array of all `Booking`s.

## `GET /api/v1/bookings/me`

- **Auth:** `BOOKING_VIEW_OWN`
- **Response** — `data`: array of the current authenticated user's own `Booking`s.

## `GET /api/v1/owner/bookings`

- **Auth:** `BOOKING_READ_HOTEL` (owner and staff)
- **Query:** `roomId` (optional) — only bookings containing that room.
- **Purpose:** every booking of the caller's hotel (`User.hotel`) — used by the `/partner` portal. Not paginated.
- **Response** — `data`: array of `ResBookingDTO`, newest `bookingDate` first: `bookingId`, `checkIn`, `checkOut`, `paymentStatus`, `paymentProvider`, `expirationTime`, `bookingDate`, `totalAmount` (price of **one** night for the whole booking), `rooms[{ roomId, roomName, pricePerNight }]`, `hotelName`, `hotelAddress`, `guestFullName`, `guestEmail`, `guestPhone`.
- Changed: used to read `roomId` from a JSON body on a GET (browsers cannot send that) and returned raw `Booking` entities.

## `PATCH /api/v1/bookings/{id}/cancel`

- **Auth:** `BOOKING_CANCEL`
- **Path param:** `id` — booking id.
- **Response:** `200`, no body. Sets the booking's `paymentStatus`/state to cancelled (service-controlled).

## `GET /api/v1/bookings/{id}`

- **Auth:** `BOOKING_VIEW_ALL` **or** `BOOKING_VIEW_OWN`
- **Path param:** `id` — booking id.
- **Response** — `data`: the matching `Booking`, including `user`, `room`, `discount`, `checkIn`/`checkOut`, `amount`, `paymentStatus`, `bookingDate`, `expirationTime`.
