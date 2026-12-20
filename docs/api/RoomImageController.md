# RoomImageController (removed)

The controller, `RoomImage` entity and `/api/v1/room_img` endpoints were removed by the
Hotel / RoomType / Room refactor ([RemakeRelationship.md](../modules/Room/RemakeRelationship.md)).

Images now belong to a **room type** (`RoomTypeImage`, table `room_type_images`) and are managed through the
`images: string[]` field of `POST /api/manager/room-types` and `PUT /api/manager/room-types/{id}` (the PUT
replaces the whole list). See [RoomTypeController](RoomTypeController.md).

| Removed | Replacement |
|---|---|
| `POST /api/v1/room_img` | `images[]` in `POST/PUT /api/manager/room-types` |
| `DELETE /api/v1/room_img/{id}` | send `PUT /api/manager/room-types/{id}` without that image |

The room type thumbnail can also be uploaded through the media API with `ownerType: "ROOM_TYPE"`
(`kind: "THUMBNAIL"` only); the confirmed URL is written back to `RoomType.thumbnail`.
