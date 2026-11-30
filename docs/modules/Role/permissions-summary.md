# Permissions Summary

**Total: 56 permissions across 13 modules.**

Source: `seedPermissions()` in [StartupRunner.java](../../../src/main/java/com/Mini_OTA/rebuild/component/StartupRunner.java). Counts come from the code as of 2026-11-05. They were not compared with the database because its `permissions` table had been dropped at that time.

## Count by module

| Module | Permissions |
|---|---:|
| AMENITY | 4 |
| BOOKING | 7 |
| DISCOUNT | 4 |
| HOTEL | 6 |
| PERMISSION | 1 |
| REVIEW | 4 |
| ROLE | 5 |
| ROOM | 6 |
| ROOM_IMAGE | 2 |
| ROOM_TYPE | 4 |
| USER | 6 |
| VIEW | 4 |
| WISHLIST | 3 |
| **Total** | **56** |

## Count by role

| Role | Level | Permissions |
|---|---:|---:|
| `ROLE_ADMIN` | 1 | 56 (all) |
| `ROLE_OWNER` | 2 | 31 |
| `ROLE_STAFF` | 3 | 7 |
| `CUSTOMER` | 4 | 14 |

## Full list

A = Admin, O = Owner, S = Staff, C = Customer.

| Module | Permission | A | O | S | C |
|---|---|:-:|:-:|:-:|:-:|
| AMENITY | `AMENITY_CREATE` | ✓ | ✓ |  |  |
| AMENITY | `AMENITY_READ` | ✓ | ✓ |  |  |
| AMENITY | `AMENITY_UPDATE` | ✓ | ✓ |  |  |
| AMENITY | `AMENITY_DELETE` | ✓ | ✓ |  |  |
| BOOKING | `BOOKING_CANCEL_ALL` | ✓ |  |  |  |
| BOOKING | `BOOKING_CREATE` | ✓ |  | ✓ | ✓ |
| BOOKING | `BOOKING_READ_ALL` | ✓ |  |  |  |
| BOOKING | `BOOKING_READ_OWN` | ✓ |  |  | ✓ |
| BOOKING | `BOOKING_READ_HOTEL` | ✓ | ✓ | ✓ |  |
| BOOKING | `BOOKING_CANCEL_OWN` | ✓ |  |  | ✓ |
| BOOKING | `BOOKING_CANCEL_ROOM` | ✓ | ✓ | ✓ |  |
| DISCOUNT | `DISCOUNT_CREATE` | ✓ | ✓ |  |  |
| DISCOUNT | `DISCOUNT_READ` | ✓ | ✓ |  |  |
| DISCOUNT | `DISCOUNT_UPDATE` | ✓ | ✓ |  |  |
| DISCOUNT | `DISCOUNT_DELETE` | ✓ | ✓ |  |  |
| HOTEL | `HOTEL_CREATE` | ✓ | ✓ |  |  |
| HOTEL | `HOTEL_READ` | ✓ | ✓ | ✓ | ✓ |
| HOTEL | `HOTEL_UPDATE_OWN` | ✓ | ✓ |  |  |
| HOTEL | `HOTEL_UPDATE_ALL` | ✓ |  |  |  |
| HOTEL | `HOTEL_DELETE_OWN` | ✓ | ✓ |  |  |
| HOTEL | `HOTEL_DELETE_ALL` | ✓ |  |  |  |
| PERMISSION | `PERMISSION_READ` | ✓ |  |  |  |
| REVIEW | `REVIEW_CREATE` | ✓ |  |  | ✓ |
| REVIEW | `REVIEW_READ` | ✓ |  |  | ✓ |
| REVIEW | `REVIEW_UPDATE` | ✓ |  |  | ✓ |
| REVIEW | `REVIEW_DELETE` | ✓ |  |  | ✓ |
| ROLE | `ROLE_CREATE` | ✓ |  |  |  |
| ROLE | `ROLE_READ` | ✓ |  |  |  |
| ROLE | `ROLE_UPDATE` | ✓ |  |  |  |
| ROLE | `ROLE_DELETE` | ✓ |  |  |  |
| ROLE | `ROLE_ASSIGN_PERMISSION` | ✓ |  |  |  |
| ROOM | `ROOM_CREATE` | ✓ | ✓ |  |  |
| ROOM | `ROOM_READ` | ✓ | ✓ | ✓ | ✓ |
| ROOM | `ROOM_UPDATE_OWN` | ✓ | ✓ |  |  |
| ROOM | `ROOM_UPDATE_ALL` | ✓ |  |  |  |
| ROOM | `ROOM_DELETE_OWN` | ✓ | ✓ |  |  |
| ROOM | `ROOM_DELETE_ALL` | ✓ |  |  |  |
| ROOM_IMAGE | `ROOM_IMAGE_CREATE` | ✓ | ✓ |  |  |
| ROOM_IMAGE | `ROOM_IMAGE_DELETE` | ✓ | ✓ |  |  |
| ROOM_TYPE | `ROOM_TYPE_CREATE` | ✓ | ✓ |  |  |
| ROOM_TYPE | `ROOM_TYPE_READ` | ✓ | ✓ |  |  |
| ROOM_TYPE | `ROOM_TYPE_UPDATE` | ✓ | ✓ |  |  |
| ROOM_TYPE | `ROOM_TYPE_DELETE` | ✓ | ✓ |  |  |
| USER | `USER_CREATE` | ✓ |  |  |  |
| USER | `USER_READ_ALL` | ✓ | ✓ |  |  |
| USER | `USER_READ_OWN` | ✓ | ✓ | ✓ | ✓ |
| USER | `USER_UPDATE_OWN` | ✓ | ✓ | ✓ | ✓ |
| USER | `USER_UPDATE_ALL` | ✓ |  |  |  |
| USER | `USER_DELETE` | ✓ |  |  |  |
| VIEW | `VIEW_CREATE` | ✓ | ✓ |  |  |
| VIEW | `VIEW_READ` | ✓ | ✓ |  |  |
| VIEW | `VIEW_UPDATE` | ✓ | ✓ |  |  |
| VIEW | `VIEW_DELETE` | ✓ | ✓ |  |  |
| WISHLIST | `WISHLIST_CREATE` | ✓ |  |  | ✓ |
| WISHLIST | `WISHLIST_READ` | ✓ |  |  | ✓ |
| WISHLIST | `WISHLIST_DELETE` | ✓ |  |  | ✓ |

## Mismatches between the seed and the controllers

- **`USER_READ` is checked but never seeded.** `GET /users` in [UserController.java](../../../src/main/java/com/Mini_OTA/rebuild/controller/Users/UserController.java#L76) requires it, so on a database seeded from this code no role can pass that check, including Admin.
- **8 seeded permissions are not checked by any `@PreAuthorize`:** `AMENITY_READ`, `BOOKING_CREATE`, `HOTEL_READ`, `REVIEW_READ`, `ROOM_READ`, `ROOM_TYPE_READ`, `USER_CREATE`, `VIEW_READ`. Assigning or removing them currently has no effect on those checks.
