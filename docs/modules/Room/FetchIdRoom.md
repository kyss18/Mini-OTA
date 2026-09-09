# Feature Implementation Guide — Fetch Room by Id

## 1. Context

- **Feature:** Add a `wishlisted` flag to the "get room by id" response.
- **Module:** Room.
- **Goal:** When the caller looks at a single room, tell them whether that room
  is already in their wishlist, so the client can render a filled / empty heart.
- **Expected behavior:**
  - `GET /api/v1/rooms/{id}` stays **public** (no login required — it is in
    `SecurityConfig.PUBLIC_GET_ENDPOINTS`).
  - No bearer token → `"wishlisted": false`.
  - Valid bearer token → `"wishlisted": true` only if this user has this exact
    room saved in `wishlists`, otherwise `false`.
  - The membership check must be a single query.

## 2. Logic

1. Load the room by id (`RoomRepository.findById`). Not found → `ExceptMessage`
   ("This room is not exist").
2. `wishlisted = false`.
3. If `JwtUtils.getCurrentUserLogin().isPresent()` (request carries a valid
   token): read `JwtUtils.getIdUserLogin()` and run
   `WishlistRepository.existsByRoomAndUser(roomId, userId)` — one JPQL
   `count > 0` query. Assign the result to `wishlisted`.
4. Map the `Room` entity to `ResRoomDTo` field-by-field, set `wishlisted`,
   return.

## 3. API

### Endpoint

`GET /api/v1/rooms/{id}`

### Auth

Public. `@PreAuthorize` intentionally absent (see
`SecurityConfig.PUBLIC_GET_ENDPOINTS`). The wishlist lookup only runs when a
token happens to be present.

### Response (`data`)

```json
{
  "id": 1,
  "name": "Deluxe Góc yên tĩnh",
  "price": 1650000.00,
  "thumbnail": "https://picsum.photos/seed/wengo-room-1-0/640/420",
  "capacity": 2,
  "allowSmoking": false,
  "allowPets": false,
  "cancellationPolicy": true,
  "description": "Phòng Deluxe Góc yên tĩnh rộng 37 m², phù hợp cho tối đa 2 khách...",
  "createdAt": "2026-09-04 21:46:02",
  "updatedAt": null,
  "createdBy": "",
  "updatedBy": null,
  "roomType": { "id": 3, "roomTypeName": "Deluxe" },
  "amenities": [
    { "id": 1, "name": "Wifi miễn phí", "icon": "wifi-mien-phi" },
    { "id": 11, "name": "Dịch vụ phòng 24/7", "icon": "dich-vu-phong-24-7" },
    { "id": 12, "name": "Không hút thuốc", "icon": "khong-hut-thuoc" }
  ],
  "images": [],
  "discountDetails": [],
  "wishlisted": false
}
```

New field: **`wishlisted`** (boolean).
Removed vs. the old raw-entity response: `hotel`, `views`, `bookings`,
`reviews`, `wishlist` were never serialized (all `@JsonIgnore`); the DTO now
makes that explicit.

## 4. Implementation

| Layer | File | Change |
|---|---|---|
| Response DTO | `domain/response/Rooms/ResRoomDTo.java` | **new** — allowlist of Room fields + `wishlisted` |
| Repository | `repository/WishlistRepository.java` | **new** `existsByRoomAndUser(roomId, userId)` JPQL `count > 0` |
| Service | `service/RoomService.java` | inject `WishlistRepository`; `fetch_id` now returns `ResRoomDTo` with the wishlist check |
| Controller | `controller/Rooms/RoomController.java` | `fetch_room` returns `ResponseEntity<ResRoomDTo>` |

## 5. Tests / Verification

- Anonymous: `GET /api/v1/rooms/1` → `wishlisted: false`, old fields intact.
- Logged in, room not saved → `false`.
- `POST /api/v1/wishlist/rooms/1`, then `GET /api/v1/rooms/1` → `true`;
  `DELETE /api/v1/wishlist/rooms/1` → back to `false`.
