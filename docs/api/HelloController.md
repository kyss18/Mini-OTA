# HelloController

Base path: (root)
Source: [HelloController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/HelloController.java)

A minimal liveness/smoke-test endpoint.

## `GET /hi`

- **Auth:** no specific permission required (no `@PreAuthorize`), but `/hi` isn't in `SecurityConfig`'s public allowlist — a valid bearer token is still required to get past the security filter chain.
- **Response** — `data`: `89` (a fixed integer, useful only to confirm the app is up and the caller is authenticated).

```bash
curl http://localhost:8080/hi -H "Authorization: Bearer <access_token>"
```
