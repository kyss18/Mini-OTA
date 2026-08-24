# DiscountController

Base path: `/api/v1`
Source: [DiscountController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/DiscountController/DiscountController.java)

A `Discount` defines a value + unit (percentage or fixed amount). It's applied to specific rooms with a validity window via `DiscountDetail` records (`ReqDiscountDetailDTO`), created through the `/room/{id}/discounts` endpoint below.

## `POST /api/v1/discounts`

- **Auth:** `DISCOUNT_CREATE`
- **Body:**
  ```json
  { "discountValue": 15, "discountUnit": "PERCENT" }
  ```
  `discountUnit` is one of `DiscountUnit`: `PERCENT`, `FIXED_AMOUNT`. Both fields required.
- **Response:** `201 Created`, `data`: the created `Discounts`.

## `DELETE /api/v1/discounts/{id}`

- **Auth:** `DISCOUNT_DELETE`
- **Path param:** `id` (Long)
- **Response:** `200`, no body.

## `PUT /api/v1/discounts`

- **Auth:** `DISCOUNT_UPDATE`
- **Body:**
  ```json
  { "id": 1, "discountValue": 20, "discountUnit": "PERCENT" }
  ```
  Only `id` is strictly required by validation; `discountValue`/`discountUnit` can be omitted to leave unchanged (service-dependent).
- **Response** — `data`: the updated `Discounts`.

## `GET /api/v1/discounts`

- **Auth:** `DISCOUNT_READ`
- **Response** — `data`: array of all `Discounts`.

## `GET /api/v1/discounts/{id}`

- **Auth:** `DISCOUNT_READ`
- **Path param:** `id` (Long)
- **Response** — `data`: the matching `Discounts`.

## `DELETE /api/v1/discounts`

- **Auth:** `DISCOUNT_DELETE`
- **Purpose:** remove one or more discounts from a specific room (its `discountDetails`), rather than deleting the `Discounts` record itself.
- **Body:**
  ```json
  { "roomId": 3, "discountId": [1, 2] }
  ```
  Both fields required.
- **Response:** `200`, no body.

## `POST /api/v1/room/{id}/discounts`

- **Auth:** `DISCOUNT_CREATE`
- **Purpose:** attach one or more discounts to a room with a validity window.
- **Path param:** `id` — the room id.
- **Body:**
  ```json
  [
    { "discountId": 1, "startDate": "2026-09-01", "endDate": "2026-09-30" }
  ]
  ```
  `discountId`, `startDate`, `endDate` all required per item (dates as `yyyy-MM-dd`).
- **Response** — `data`: the updated `Room` with its `discountDetails`.
- Returns `409 Conflict` if the room already has an overlapping/duplicate discount assignment.
