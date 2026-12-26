# API Reference

Base URL: `http://localhost:8080`

All routes below are prefixed as shown. Unless noted as **Public**, every endpoint requires header `Authorization: Bearer <access_token>` (see [Auth](AuthController.md)) and the caller's effective permissions (via their `Role`s) must include the permission listed. Responses are wrapped as described in the [root README](../../README.md#response-format).

| Controller | Base path | Description | Public endpoints |
|---|---|---|---|
| [AuthController](AuthController.md) | `/api/v1/auth` | Login, refresh, logout, Google login | login, login-google, session |
| [RoleController](RoleController.md) | `/api/v1/roles` | Create/list/update/delete roles, assign permissions | — |
| [PermissionController](PermissionController.md) | `/api/v1/permissions` | Read the permission catalog | — |
| [UserController](UserController.md) | `/api/v1/users` | Register, read, update, delete users, assign roles · admin user search ([FE guide](UserSearchFrontend.md)) | create (register) |
| [HotelController](HotelController.md) | `/api/v1/hotels` | Hotel CRUD & paginated search | `GET /hotels`, `GET /hotels/{id}` |
| [HotelDevController](HotelDevController.md) | `/api/v1/dev` | **Dev profile only.** Hotel search-as-you-type (Elasticsearch), reindex, hotel CRUD without ownership checks | all |
| [RoomController](RoomController.md) | `/api/v1/rooms` | Room CRUD, public room browsing | `GET /rooms/{id}`, `GET /hotel/{id_hotel}/rooms` |
| [RoomImageController](RoomImageController.md) | — | Removed (room types have one thumbnail) | — |
| [RoomTypeController](RoomTypeController.md) | `/api/manager/room-types`, `/api/v1/hotels/{id}/room-types`, `/api/v1/room-types/{id}` | Per-hotel room type CRUD + public listing | — |
| [InventoryController](InventoryController.md) | `/api/manager/inventory` | Rooms left per room type and night (manager) | — |
| [AmenityController](AmenityController.md) | `/api/v1/amenity` | Amenity CRUD | — |
| [ViewController](ViewController.md) | `/api/v1/view` | View (e.g. sea view) CRUD | — |
| [DiscountController](DiscountController.md) | `/api/v1/discounts` | Hotel-scoped discount CRUD; tags on rooms; auto-applied at booking | — |
| [BookingController](BookingController.md) | `/api/v1/bookings` | Create/list/cancel bookings | — |
| [ReviewController](ReviewController.md) | `/api/v1` | Hotel & room reviews | — |
| [WishlistController](WishlistController.md) | `/api/v1/wishlist` | Save/view/remove wishlisted rooms | — |
| [ProvincesController](ProvincesController.md) | `/api/v1/provinces` | List provinces | — |
| [WardController](WardController.md) | `/api/v1/wards` | List wards by province | — |

`login`, `login-google`, and `session` are unauthenticated by design (that's how a token is obtained in the first place). Everything else — including `refresh`, provinces and wards — requires a bearer token, even where no specific `@PreAuthorize` permission is enforced; see each controller's doc for details.

## Conventions used in each doc

- **Auth** — `Public` or the `@PreAuthorize` authority required.
- **Path params / Query params / Body** — what the client sends.
- Example JSON bodies match the DTO validation rules (`@NotBlank`, `@NotNull`, etc.) at the time this doc was written — required fields are marked.
- Example responses show the `data` payload; wrap it in the [standard envelope](../../README.md#response-format) as sent by the server.
