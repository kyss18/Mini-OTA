# Manager bookings (Hotel 1 — N Booking)

## Relationship
- `Booking.hotel` (`bookings.hotel_id`, indexed `idx_booking_hotel`) → `Hotel`; `Hotel.bookings` (mappedBy, **no cascade** — booking history is never deleted with a hotel; `delete_hotel` already returns 409 when bookings exist).
- Set in `BookingService.create` (all rooms of a booking belong to one hotel).
- Old rows are filled at startup by `component/BookingBackfill` (idempotent, only `hotel_id IS NULL`).

## Endpoints
Hotel is always the caller's `User.hotel` (`CurrentUserHotel`); never taken from the request. Caller with no hotel / system hotel (id 0) → 403.

| Method | Path | Permission | Result |
|---|---|---|---|
| GET | `/api/v1/manager/bookings?roomId=&paymentStatus=` | `BOOKING_READ_HOTEL` (owner, staff) | `List<ResManagerBookingDTO>`, newest first |
| PATCH | `/api/v1/manager/bookings/{id}/cancel` | `BOOKING_CANCEL_ROOM` (owner, staff) | 200; other hotel's booking → 404; cancelled/expired/paid/processing → 409 |

Replaces `GET /api/v1/owner/bookings` (removed, along with `ReqREADHOTELDTO`).

### `ResManagerBookingDTO`
```json
{
  "bookingId": 12,
  "checkIn": "2026-12-20",
  "checkOut": "2026-12-22",
  "nights": 2,
  "paymentStatus": "Pending",
  "expirationTime": "2026-12-11T09:15:00",
  "payableAmount": 2700000,
  "paymentProvider": null,
  "customerName": "Alice",
  "customerEmail": "alice@x.com",
  "customerPhone": "0911",
  "rooms": [{
    "bookingRoomId": 77, "roomId": 10, "roomNumber": "101", "roomName": "Deluxe - 101",
    "roomTypeId": 3, "roomTypeName": "Deluxe", "pricePerNight": 1500000
  }],
  "createdBy": "alice@x.com",
  "createdAt": "2026-12-11T09:00:00",
  "updatedBy": "owner@hotel.com",
  "updatedAt": "2026-12-11T10:15:00"
}
```
- `payableAmount` = original price − discount, saved when the booking is created.
- `paymentProvider`: `STRIPE`, `SEPAY`, or `null` before payment starts.
- `bookingRoomId` is the id of the booking's room line (`BookingRoom`), not of the room (`roomId`).
- `pricePerNight` is the price saved at booking time; `roomTypeId` / `roomTypeName` are the room's current type.

Customer fields come from the linked `User` for account bookings, from `Booking.guest*` for guest bookings.

Cancel uses the same flow as `PATCH /bookings/{id}/cancel` (Stripe intent cancelled first under the CANCELLING claim).

## Audit (`created_by`, `created_at`, `updated_by`, `updated_at`)
Set by `Booking` `@PrePersist` / `@PreUpdate` on every JPA save:

| Who changes the booking | created_by / updated_by |
|---|---|
| Logged-in caller (customer, owner, staff, admin) | caller's email (JWT subject) |
| Guest creating a booking without login | `guestEmail` |
| No JWT: expiry cron, Stripe/SePay webhooks, reconcile job | `System` |

`updated_*` stays null until the first change. Bulk/native SQL updates bypass the hooks — don't use them on `bookings`.
Old rows: `BookingBackfill` sets `created_at = booking_date`, `created_by = user email ?? guest email ?? System`.
Only returned by the manager DTO (not the public/customer `ResBookingDTO`, to avoid exposing staff emails).
