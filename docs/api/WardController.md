# WardController

Base path: `/api/v1/wards`
Source: [WardController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/WardController.java)

Read-only location lookup, seeded at startup (see [StartupRunner](../../src/main/java/com/Mini_OTA/rebuild/component/StartupRunner.java)). Used to pick a `wardId` when creating a [Hotel](HotelController.md#post-apiv1hotels).

## `GET /api/v1/wards/provinces/{id}`

- **Auth:** no specific permission required (no `@PreAuthorize`), but the path isn't in `SecurityConfig`'s public allowlist — a valid bearer token is still required.
- **Path param:** `id` — a [province](ProvincesController.md) id.
- **Response** — `data`: array of ward name strings for that province, e.g. for Ho Chi Minh City:
  ```json
  ["Thanh My Tay", "Ben Thanh", "Tan Dinh"]
  ```
