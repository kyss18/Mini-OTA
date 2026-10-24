# DiscountController

Base path: `/api/v1`
Source: [DiscountController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/DiscountController/DiscountController.java)
Spec: `wen-go/docs/DISCOUNT_API.md` (sections 1–3 are implemented; 4–6 — tags on public rooms, price at booking time, payment amount — are not yet).

A discount belongs to a **hotel** (`discounts.hotel_id`): tag name + value + unit + night range + rooms (`discount_rooms`; empty = every room of the hotel, including rooms added later). `createdBy` is only an audit field — owner and staff of the same hotel manage the same discounts.

Scope is decided by the caller's hotel (`User.hotel`):
- hotel id `0` (system admin): every discount; must pick `hotelId` when creating.
- any other hotel (owner/staff): only that hotel's discounts; `hotelId` in the body is ignored (forced to the caller's hotel).

## `Discount` object (every response)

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
  "updatedAt": null,
  "createdBy": "owner@hotel.vn"
}
```

`discountUnit`: `PERCENT` | `FIXED_AMOUNT`. `startDate`/`endDate` are the first/last night discounted (both inclusive).

## `GET /api/v1/discounts`

- **Auth:** `DISCOUNT_READ`
- **Query:** `page` (1-indexed), `size`, `filter` (turkraft, e.g. `name~'*thu*'`), `hotelId` (admin only; ignored for owner/staff).
- **Sort:** `startDate` desc, then `id` desc (any `sort` param is ignored).
- **Response** — `data`: `{ "meta": { current, pageSize, totalPages, total }, "result": [Discount] }`.

## `GET /api/v1/discounts/{id}`

- **Auth:** `DISCOUNT_READ`
- **Response** — `data`: `Discount`. A discount of another hotel → **404** (does not reveal that it exists).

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
- **Response:** `201`, `data`: the created `Discount`.

## `PUT /api/v1/discounts/{id}`

- **Auth:** `DISCOUNT_UPDATE`
- **Body:** same as POST (send every field; `hotelId` cannot change and is ignored). Toggling `active` uses this endpoint too.
- **Response:** `200`, `data`: the updated `Discount`. Discount of another hotel → **403**.

## `DELETE /api/v1/discounts/{id}`

- **Auth:** `DISCOUNT_DELETE`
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
