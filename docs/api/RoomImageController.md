# RoomImageController

Base path: `/api/v1`
Source: [RoomImageController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/Rooms/RoomImageController.java)

Manages extra photos attached to a [Room](RoomController.md). Images are referenced by URL/path string, not uploaded as multipart in this endpoint.

## `POST /api/v1/room_img`

- **Auth:** `ROOM_IMAGE_CREATE`
- **Body:**
  ```json
  {
    "roomId": 3,
    "image": "https://cdn.example.com/rooms/3/bathroom.jpg"
  }
  ```
  Both fields required.
- **Response:** `201 Created`, `data`: the created `RoomImage`.

## `DELETE /api/v1/room_img/{id}`

- **Auth:** `ROOM_IMAGE_DELETE`
- **Path param:** `id` — the `RoomImage` id (not the room id).
- **Response:** `200`, no body.

## Not currently active

The following are in the controller but commented out, so they currently 404:

- `GET /api/v1/rooms/{room_id}/image/{image_id}`
- `GET /api/v1/room_img/{id}`
