# Customer Permissions Summary

**The `CUSTOMER` role (level 4) has 14 of the 56 permissions.**

Source: `customerPermissions()` in [StartupRunner.java](../../../src/main/java/com/Mini_OTA/rebuild/component/StartupRunner.java#L224).

## Permissions by module

| Module | Count | Permissions |
|---|---:|---|
| Booking | 3 | `BOOKING_CREATE`, `BOOKING_READ_OWN`, `BOOKING_CANCEL_OWN` |
| Review | 4 | `REVIEW_CREATE`, `REVIEW_READ`, `REVIEW_UPDATE`, `REVIEW_DELETE` |
| Wishlist | 3 | `WISHLIST_CREATE`, `WISHLIST_READ`, `WISHLIST_DELETE` |
| User | 2 | `USER_READ_OWN`, `USER_UPDATE_OWN` |
| Hotel | 1 | `HOTEL_READ` |
| Room | 1 | `ROOM_READ` |

## Active permissions (10)

Endpoints check these permissions:

| Permission | What the customer can do |
|---|---|
| `BOOKING_READ_OWN` | See their own bookings |
| `BOOKING_CANCEL_OWN` | Cancel their own booking |
| `REVIEW_CREATE` | Write a review |
| `REVIEW_UPDATE` | Edit their own review |
| `REVIEW_DELETE` | Delete their own review |
| `WISHLIST_CREATE` | Save a room |
| `WISHLIST_READ` | See their wishlist |
| `WISHLIST_DELETE` | Remove a saved room |
| `USER_READ_OWN` | See their profile |
| `USER_UPDATE_OWN` | Update their profile and password |

## Permissions with no effect yet (4)

No `@PreAuthorize` check uses these permissions:

- `BOOKING_CREATE`
- `REVIEW_READ`
- `HOTEL_READ`
- `ROOM_READ`

## Known issues

- **OTP sign-up assigns role ID 1:** `createUser_Guest()` in [GuestOtpService.java](../../../src/main/java/com/Mini_OTA/rebuild/service/GuestOtpService.java#L136) calls `fetch_role(1L)`. `ROLE_ADMIN` is the first role seeded, so on a fresh database these users become admins instead of customers.
- **Editing a review can return Forbidden for its author:** `update()` in [ReviewService.java](../../../src/main/java/com/Mini_OTA/rebuild/service/ReviewService.java#L100) compares two `Long` IDs with `!=`, which compares objects rather than values. This usually fails for user IDs above 127.
