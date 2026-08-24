# ViewController

Base path: `/api/v1`
Source: [ViewController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/Views/ViewController.java)

Lookup entity attached to [Rooms](RoomController.md) (`viewIds`), e.g. "Sea View", "City View".

## `POST /api/v1/view`

- **Auth:** `VIEW_CREATE`
- **Body:**
  ```json
  { "name": "Sea View", "icon": "sea" }
  ```
  Both fields required.
- **Response** — `data`: the created `View`.

## `DELETE /api/v1/view/{id}`

- **Auth:** `VIEW_DELETE`
- **Path param:** `id` (Long)
- **Response** — `data`: the list of `Room`s that referenced this view (rooms affected by the deletion), not the deleted view itself.

## `PUT /api/v1/view`

- **Auth:** `VIEW_UPDATE`
- **Body:**
  ```json
  { "id": 1, "name": "Sea View", "icon": "sea" }
  ```
- **Response** — `data`: the updated `View`.

## `GET /api/v1/view`

- **Auth:** `VIEW_READ`
- **Response** — `data`: array of all `View`s.

## `POST /api/v1/viewlist`

- **Auth:** `VIEW_CREATE`
- **Purpose:** bulk-create views in one call.
- **Body:**
  ```json
  [
    { "name": "Sea View", "icon": "sea" },
    { "name": "City View", "icon": "city" }
  ]
  ```
- **Response:** `201 Created`, `data`: array of created `View`s.
