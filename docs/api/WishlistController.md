# WishlistController

Base path: `/api/v1`
Source: [WishlistController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/Wishlist/WishlistController.java)

Lets the current authenticated user save/unsave [Room](RoomController.md)s to a personal wishlist.

## `POST /api/v1/wishlist/rooms/{roomId}`

- **Auth:** `WISHLIST_CREATE`
- **Path param:** `roomId` — the room to save.
- **Response** — `data`: the created `Wishlist` entry, linking the current user and the room.
- Returns a `404`-style `NotFound` error if the room doesn't exist.

## `GET /api/v1/wishlist`

- **Auth:** `WISHLIST_READ`
- **Response** — `data`: array of the current user's `Wishlist` entries (each with its `room`).

## `DELETE /api/v1/wishlist/rooms/{roomId}`

- **Auth:** `WISHLIST_DELETE`
- **Path param:** `roomId` — the room to remove from the wishlist.
- **Response:** `200`, no body.
