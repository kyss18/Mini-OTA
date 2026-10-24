# DiscountOwnership — DONE

Status: **fixed 2026-10-24** together with the `/partner` portal (discount CRUD from `wen-go/docs/DISCOUNT_API.md` sections 1–3).

## What was wrong

- `Discounts` belonged to the user who created it (`discounts.user_id`): owner and staff of the same hotel could not manage each other's discounts.
- `GET /discounts` returned every discount of every hotel.
- `update` / `delete` compared ids with `Long != Long` (reference comparison, wrong above 127).

## What changed

- `discounts.hotel_id` (required) + `name`, `start_date`, `end_date`, `active`, audit fields; rooms through `discount_rooms`. `DiscountDetail` / `discount_details` removed.
- Every endpoint is scoped by the caller's hotel (hotel `0` = system admin sees all). Details: `docs/api/DiscountController.md`.

## Still open (not part of this fix)

`DISCOUNT_API.md` sections 4–6: discount tags on public room responses, applying the discount when a booking is created (snapshot), and Stripe/SePay charging `payableAmount`.
