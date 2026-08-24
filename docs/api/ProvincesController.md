# ProvincesController

Base path: `/api/v1/provinces`
Source: [ProvincesController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/ProvincesController.java)

Read-only location lookup, seeded at startup (see [StartupRunner](../../src/main/java/com/Mini_OTA/rebuild/component/StartupRunner.java)). Used to pick a `wardId` when creating a [Hotel](HotelController.md#post-apiv1hotels) (via [WardController](WardController.md)).

## `GET|*` `/api/v1/provinces`

- **Auth:** none required at the controller level (no `@PreAuthorize`), but still subject to the default security rule (`anyRequest().authenticated()`) since this path isn't in the public allowlist — a valid bearer token is required.
- **Note:** mapped with a bare `@RequestMapping("")`, which accepts any HTTP method, not just `GET`.
- **Response** — `data`: array of province name strings:
  ```json
  ["Ho Chi Minh City", "Ha Noi", "Da Nang"]
  ```
