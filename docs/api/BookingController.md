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
  `roomId`, `checkIn`, `checkOut` required (dates as `yyyy-MM-dd`). `viewId` (number) is optional and accepted but not used yet. No discount code is sent: the backend applies the best active discount per room per night and returns `subtotalAmount`, `discountAmount`, `payableAmount` (= `totalAmount`) and `rooms[].discounts[]` — see [DiscountController](DiscountController.md#booking-and-payment).
- **Response:** `201 Created`, `data`: the created `Booking` (booked by the currently authenticated user).
- Returns `409` (error array, one line per room) "Room {id} is not available for the selected dates" if any night
  in `[checkIn, checkOut)` of a requested room is held in `room_calendar` (`PROCESSING`, `Completed`, or `Pending`
  not yet expired). The checkout day is not a held night, so a booking may start on another booking's checkout day.
  The whole booking is rejected (no partial booking).
- Expired `Pending` holds without a Stripe PaymentIntent are reclaimed (their overlapping nights are released) before
  the check, so an expired `Pending` booking never blocks dates. Holds of bookings that already have a PaymentIntent are
  left to the expiration cron.
- Room calendar lifecycle: on create every room × night gets a row (temporary until `expirationTime` while `Pending`,
  firm if the booking is `Completed` right away). `PROCESSING` / paid → firm hold; payment failed (back to `Pending`) →
  temporary again; cancelled → released. A payment that arrives after some nights were reclaimed by another booking
  marks the booking `REFUND_PENDING` and releases the rest (SePay webhook returns `REFUND_PENDING`). A late payment whose
  nights are all still held completes normally.
- An unexpected database conflict while saving the booking (other than a reused Idempotency-Key) returns `409`
  "Room is not available for the selected dates", not `500`.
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
