# InventoryController

Base path: `/api/manager`
Source: [InventoryController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/InventoryController.java)

## `GET /api/manager/inventory?from=yyyy-MM-dd&to=yyyy-MM-dd`

- **Auth:** JWT + `BOOKING_READ_HOTEL` (owner, staff). The hotel is always the caller's `User.hotel`.
- **Query:** `from` and `to` are required. `to` is included. At most 62 days.
- **Response:** `200`, `data`: every room type of the hotel, ordered by id, with one entry per night.

```json
[
  {
    "roomTypeId": 12,
    "name": "Deluxe",
    "days": [
      { "date": "2026-12-20", "total": 10, "held": 6, "maintenance": 1, "available": 3 }
    ]
  }
]
```

| Field | Meaning |
|---|---|
| `total` | Rooms of this type now (`held + maintenance + available`) |
| `held` | Rooms held that night in `room_calendar`: paid, being paid, or `Pending` and not expired |
| `maintenance` | `MAINTENANCE` rooms that nobody holds that night |
| `available` | Rooms left that night |

- A `MAINTENANCE` room that is held that night counts as `held`.
- The checkout day is not a held night.
- `total` and `maintenance` use the current rooms and status, also for past and future nights.
- A room type without rooms is listed with zeros.
- **Errors:** `400` missing or invalid date, `to` before `from`, more than 62 days; `401` no token;
  `403` missing permission or the caller has no hotel.
