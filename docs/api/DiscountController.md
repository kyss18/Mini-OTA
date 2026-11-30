# DiscountController

Base path: `/api/v1`
<<<<<<< HEAD
Source: [DiscountController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/DiscountController/DiscountController.java)
Spec: `wen-go/docs/DISCOUNT_API.md` (sections 1–3 are implemented; 4–6 — tags on public rooms, price at booking time, payment amount — are not yet).

A discount belongs to a **hotel** (`discounts.hotel_id`): tag name + value + unit + night range + rooms (`discount_rooms`; empty = every room of the hotel, including rooms added later). `createdBy` is only an audit field — owner and staff of the same hotel manage the same discounts.

Scope is decided by the caller's hotel (`User.hotel`):
- hotel id `0` (system admin): every discount; must pick `hotelId` when creating.
- any other hotel (owner/staff): only that hotel's discounts; `hotelId` in the body is ignored (forced to the caller's hotel).

## `Discount` object (every response)
=======
Source: [DiscountController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/DiscountController/DiscountController.java) ·
Service: [DiscountService.java](../../src/main/java/com/Mini_OTA/rebuild/service/DiscountService.java) ·
Pricing: [DiscountPricing.java](../../src/main/java/com/Mini_OTA/rebuild/util/DiscountPricing.java)

A hotel creates a discount, its rooms show a tag, and the price is reduced automatically when a booking is created. Guests never enter a code. Payments (Stripe and SePay) charge the discounted amount.

Full business spec: [docs/modules/Discount/DISCOUNT_API.md](../modules/Discount/DISCOUNT_API.md). Test cases: [DiscountTest.md](../modules/Discount/DiscountTest.md).

## How it works

| Rule | Behavior |
|---|---|
| One discount | A name (the tag text), a value, a unit (`PERCENT` or `FIXED_AMOUNT`), a date range, a hotel, and a list of rooms. |
| Rooms | `roomIds: []` applies the discount to **every room of the hotel**, including rooms created later. A non-empty list applies only to those rooms, and every room must belong to the hotel. |
| Dates | Counted **per night stayed**. Night `D` is discounted when `startDate <= D <= endDate`; both ends are included. The check-out day is not a night. |
| Amount per night | `PERCENT` is `round(price × value / 100)`, rounded half-up to whole đồng. `FIXED_AMOUNT` is `min(value, price)`, so a night never goes below 0. |
| Overlapping discounts | Only **one** discount applies per room per night: the one that saves the most. On a tie, the earlier `startDate` wins, then the smaller `id`. Discounts never stack, and overlapping date ranges are allowed. |
| `active: false` | The discount is paused. It shows no tag and is not applied to new bookings. |
| Snapshot | Prices and discounts are fixed **when the booking is created**. Editing, disabling or deleting a discount later never changes existing bookings. |
| "Today" | Means today in `Asia/Ho_Chi_Minh` time. |

### Who can see and change what

| Caller | Scope |
|---|---|
| System admin (`hotelId = 0`) | Every hotel. Must send `hotelId` when creating. Can filter the list with `?hotelId=`. |
| Hotel owner/staff (`hotelId != 0`) | Only their own hotel. `hotelId` in the body or query is ignored. |
| User with no hotel | `403 You are not allowed to manage discounts` |

Permissions: `DISCOUNT_READ`, `DISCOUNT_CREATE`, `DISCOUNT_UPDATE`, `DISCOUNT_DELETE`.

## Discount object

Every admin endpoint returns this shape inside the usual envelope `{statuscode, error, message, data}`:
>>>>>>> b260791365c09739cc6f3f5b90620c97feedc9ab

```json
{
  "id": 7,
  "hotelId": 3,
  "hotelName": "Trạm Đà Lạt",
  "name": "Ưu đãi mùa thu",
  "discountValue": 20,
  "discountUnit": "PERCENT",
  "startDate": "2026-11-01",
  "endDate": "2026-11-30",
  "active": true,
  "roomIds": [12, 13],
  "createdAt": "2026-10-15T08:30:00Z",
<<<<<<< HEAD
  "updatedAt": null,
=======
  "updatedAt": "2026-10-15T08:30:00Z",
>>>>>>> b260791365c09739cc6f3f5b90620c97feedc9ab
  "createdBy": "owner@hotel.vn"
}
```

<<<<<<< HEAD
`discountUnit`: `PERCENT` | `FIXED_AMOUNT`. `startDate`/`endDate` are the first/last night discounted (both inclusive).

## `GET /api/v1/discounts`

- **Auth:** `DISCOUNT_READ`
- **Query:** `page` (1-indexed), `size`, `filter` (turkraft, e.g. `name~'*thu*'`), `hotelId` (admin only; ignored for owner/staff).
- **Sort:** `startDate` desc, then `id` desc (any `sort` param is ignored).
- **Response** — `data`: `{ "meta": { current, pageSize, totalPages, total }, "result": [Discount] }`.
=======
## `GET /api/v1/discounts`

- **Auth:** `DISCOUNT_READ`
- **Query:**
  - `page`, starting at 1
  - `size`
  - `filter` (turkraft syntax, e.g. `name~'*thu*'`)
  - `hotelId`, used only for an admin
- **Sort:** always `startDate` newest first, then `id`.
- **Response** — `data`:
  ```json
  {
    "meta": { "current": 1, "pageSize": 10, "totalPages": 1, "total": 2 },
    "result": [ { "...Discount": "..." } ]
  }
  ```
>>>>>>> b260791365c09739cc6f3f5b90620c97feedc9ab

## `GET /api/v1/discounts/{id}`

- **Auth:** `DISCOUNT_READ`
<<<<<<< HEAD
- **Response** — `data`: `Discount`. A discount of another hotel → **404** (does not reveal that it exists).
=======
- **Response** — `data`: the Discount.
- `404 This discount is not exist` if the id doesn't exist, or if it belongs to another hotel. The 404 hides that it exists.
>>>>>>> b260791365c09739cc6f3f5b90620c97feedc9ab

## `POST /api/v1/discounts`

- **Auth:** `DISCOUNT_CREATE`
- **Body:**
  ```json
  {
    "hotelId": 3,
    "name": "Ưu đãi mùa thu",
    "discountValue": 20,
    "discountUnit": "PERCENT",
    "startDate": "2026-11-01",
    "endDate": "2026-11-30",
    "roomIds": [12, 13],
    "active": true
  }
  ```
<<<<<<< HEAD
- **Response:** `201`, `data`: the created `Discount`.
=======
  - `hotelId` is required for an admin and ignored for owner/staff.
  - `roomIds` is required; send `[]` for the whole hotel.
  - `active` defaults to `true`.
- **Response:** `201 Created`, `data`: the created Discount.
>>>>>>> b260791365c09739cc6f3f5b90620c97feedc9ab

## `PUT /api/v1/discounts/{id}`

- **Auth:** `DISCOUNT_UPDATE`
<<<<<<< HEAD
- **Body:** same as POST (send every field; `hotelId` cannot change and is ignored). Toggling `active` uses this endpoint too.
- **Response:** `200`, `data`: the updated `Discount`. Discount of another hotel → **403**.
=======
- **Body:**
  - Same as POST, and you must send **every field**, including `active`.
  - `hotelId` is ignored; a discount never moves to another hotel.
  - To turn a discount on or off from the dashboard, send the full body with `active` flipped.
- **Response:** `200`, `data`: the updated Discount.
- **Errors:**
  - `404` if the id doesn't exist
  - `403 You are not allowed to update this discount` if it belongs to another hotel
>>>>>>> b260791365c09739cc6f3f5b90620c97feedc9ab

## `DELETE /api/v1/discounts/{id}`

- **Auth:** `DISCOUNT_DELETE`
<<<<<<< HEAD
- **Response:** `200`, `data: null`. Discount of another hotel → **403**.

## Validation (`400`, `error` = message or array of messages)

| Condition | Message |
|---|---|
| `name` blank / longer than 50 | `Discount name is required` / `Discount name must be at most 50 characters` |
| `PERCENT` not in (0, 100) | `Discount value must be between 0 and 100` |
| `FIXED_AMOUNT` ≤ 0 | `Discount value must be greater than 0` |
| `startDate` after `endDate` | `Start date must be before or equal to end date` |
| create with `endDate` before today | `End date must not be in the past` |
| a room not in the discount's hotel | `Room 99 does not belong to this hotel` |
| admin creates without `hotelId` / with `0` / unknown hotel | `Hotel is required` / `This hotel is not exist` |

## Removed

`POST /room/{id}/discounts`, `DELETE /discounts` (detach from rooms) and the `discount_details` model are gone — rooms are now part of the discount (`roomIds`). Deleting a room removes it from every discount (`DiscountRepository.unlinkRoom`); deleting a hotel deletes its discounts.

Leftovers in an existing DB (not dropped automatically by `ddl-auto=update`, harmless, empty at the time of the change): table `discount_details`, column `booking_rooms.discount_detail_id`, column `discounts.user_id`.
=======
- **Response:** `200`, `data: null`. Bookings that already used this discount keep their saved prices and discount details.
- **Errors:**
  - `404` if the id doesn't exist
  - `403 You are not allowed to delete this discount` if it belongs to another hotel

## Validation errors (POST / PUT)

All of these return `400`. `error` is an **array of strings**, so several problems can come back at once. The front end can show them as-is.

| Problem | Message |
|---|---|
| Name empty or only spaces | `Discount name is required` |
| Name longer than 50 characters | `Discount name must be at most 50 characters` |
| Unit missing (also when the old field name `unit` is sent) | `Discount unit is required` |
| Value missing | `Discount value is required` |
| `PERCENT` value not strictly between 0 and 100 | `Discount value must be between 0 and 100` |
| `FIXED_AMOUNT` value ≤ 0 | `Discount value must be greater than 0` |
| Start or end date missing | `Start date is required` / `End date is required` |
| `startDate > endDate` | `Start date must be before or equal to end date` |
| Create with `endDate` before today | `End date must not be in the past` |
| `roomIds` missing | `Room ids are required` |
| A room from another hotel, or a room that doesn't exist | `Room 99 does not belong to this hotel` |
| PUT without `active` | `Active is required` |
| Admin create with `hotelId` missing or `0` | `Hotel is required` |
| Admin create with a hotel that doesn't exist | `This hotel is not exist` |

Malformed JSON, an unknown enum value, a wrong type or a bad date format also return `400`. For these, `error` is a single string.

## Where guests see discounts

Every room returned to guests has a `discounts` array. It is `[]` when no discount applies.

```json
"discounts": [
  { "id": 7, "name": "Ưu đãi mùa thu", "discountValue": 20, "discountUnit": "PERCENT",
    "startDate": "2026-11-01", "endDate": "2026-11-30" }
]
```

- It appears on:
  - `GET /api/v1/rooms/{id}`
  - `GET /api/v1/hotel/{id}/rooms`
  - `GET /api/v1/hotels/{id}` (`rooms[]`)
  - the hotel list and nearby endpoints
  - `GET /api/v1/wishlist`
- It includes only discounts that are `active` and have `endDate >= today`. Discounts starting in the future are shown.
- The room's `price` is always the original price. The front end can work out a preview price from the tags, but the **real** amount is the one the booking returns.

## Booking and payment

The booking request does **not** change. The backend applies discounts by itself.

`POST /api/v1/bookings` and `GET /api/v1/bookings/lookup` return these extra fields:

```json
{
  "nights": 3,
  "subtotalAmount": 3000000,
  "discountAmount": 400000,
  "payableAmount": 2600000,
  "totalAmount": 2600000,
  "rooms": [
    {
      "roomId": 12, "roomName": "Deluxe Twin", "pricePerNight": 1000000,
      "subtotal": 3000000, "discountAmount": 400000, "total": 2600000,
      "discounts": [
        { "discountId": 7, "name": "Ưu đãi mùa thu", "discountValue": 20,
          "discountUnit": "PERCENT", "nights": 2, "amount": 400000 }
      ],
      "nightly": [
        { "date": "2026-11-30", "price": 1000000, "discount": 0,      "final": 1000000, "discountId": null },
        { "date": "2026-12-01", "price": 1000000, "discount": 200000, "final": 800000,  "discountId": 7 },
        { "date": "2026-12-02", "price": 1000000, "discount": 200000, "final": 800000,  "discountId": 7 }
      ]
    }
  ]
}
```

| Field | Meaning |
|---|---|
| `subtotalAmount` | Original price for the whole stay: the sum over rooms of price per night × nights |
| `discountAmount` | Total discount for the whole stay |
| `payableAmount` | What the guest pays: `subtotalAmount - discountAmount` |
| `totalAmount` | The amount the guest actually pays, after the discount. Equals `payableAmount`. |
| `rooms[].discounts[]` | Each discount applied to that room: how many nights and how much was saved. Use this for invoices. |
| `rooms[].nightly[]` | The price of **each night** for that room, in date order: `date`, `price` (original), `discount` (amount saved that night), `final` (`price - discount`), `discountId` (`null` when that night has no discount). The sum of `discount` equals the room's `discountAmount`, and the sum of `final` equals its `total`. Saved when the booking is created, so `lookup` and `GET /bookings/{id}` return the same values. Bookings created before this field existed return `[]`. |

`GET /api/v1/bookings/me` also returns `subtotalAmount`, `discountAmount` and `payableAmount` for each booking.

Payments always charge `payableAmount`:
- **Stripe:** `PaymentIntent.amount = payableAmount`. VND has no decimals in Stripe, so the amount is sent **as-is, never multiplied by 100**.
- **SePay:** the `amount` in the `create-payment-intent` response and the amount in the QR code are both `payableAmount`.
- **SePay webhook:** marks the booking paid only when the transferred amount **exactly** equals `payableAmount`. Any other amount, higher or lower, leaves it Pending.
- **Free booking:** a booking whose `payableAmount` is 0 (fully discounted) is created as `Completed`, and no payment session is needed.

## Quick test in Postman

The ready-made collection is in [postman/Discount/](../../postman/Discount/). Import `Discount.postman_collection.json` and `Discount.postman_environment.json`, start the app on `:8080`, and run it. To test by hand instead:

1. **Log in:** `POST /api/v1/auth/login` with `{"email":"admin@gmail.com","password":"123456"}`. Copy `data.access_token` and send it as `Authorization: Bearer <token>` on the admin endpoints.
2. **Create a discount:** `POST /api/v1/discounts` with `hotelId`, a 20% `PERCENT` value and `roomIds: []`. Expect `201`, and save `data.id`.
3. **See the tag:** `GET /api/v1/rooms/{roomId}` for a room of that hotel. `discounts[]` contains your discount.
4. **Book:** `POST /api/v1/bookings` covering the discounted nights. Check `subtotalAmount`, `discountAmount`, `payableAmount`, `rooms[].discounts[]` and `rooms[].nightly[]`.
5. **Pay:** `POST /api/v1/payment/create-payment-intent` with `{"bookingId": <id>, "provider": "SEPAY"}`. The `amount` equals `payableAmount`.
6. **Turn it off:** `PUT /api/v1/discounts/{id}` with the full body and `active: false`. The tag disappears, but `GET /api/v1/bookings/lookup` still shows the old price.
7. **Delete:** `DELETE /api/v1/discounts/{id}` returns `200`. A `GET` on the same id now returns `404`, and the booking still keeps its discount details.

## Removed endpoints

These old endpoints no longer exist. Rooms are now chosen with `roomIds` when you create or update a discount.

- `POST /api/v1/room/{id}/discounts` (attach a discount to a room)
- `DELETE /api/v1/discounts` with a body (remove a discount from a room)
- `PUT /api/v1/discounts` without an id (replaced by `PUT /api/v1/discounts/{id}`)
>>>>>>> b260791365c09739cc6f3f5b90620c97feedc9ab
