# HotelDevController (dev profile only)

Base path: `/api/v1/dev`
Source: [HotelDevController.java](../../src/main/java/com/Mini_OTA/rebuild/controller/dev/HotelDevController.java)

> These endpoints exist **only when the backend runs with `spring.profiles.active=dev`**.
> In any other profile they return `404`. All of them are **Public** (no `Authorization` header).

| Method | Path | Purpose |
|---|---|---|
| `POST` (or `QUERY`) | `/api/v1/dev/hotels/search` | **Hotel search-as-you-type + map viewport + nearby (Elasticsearch)** |
| `POST` | `/api/v1/dev/hotels/seed` | One click: 100 real hotels + rooms, each with its own owner user |
| `POST` | `/api/v1/dev/room-types/seed` | One click: Standard / Deluxe / Suite room types for every hotel that has none |
| `POST` | `/api/v1/dev/hotels/reindex` | Copy every MySQL hotel into Elasticsearch |
| `POST` | `/api/v1/dev/hotel` | Create one hotel |
| `POST` | `/api/v1/dev/hotels` | Create many hotels |
| `PUT` | `/api/v1/dev/hotel` | Update a hotel (no ownership check) |
| `DELETE` | `/api/v1/dev/hotel/{id}` | Delete a hotel (no ownership check) |

Create, update and delete keep Elasticsearch in sync automatically (shortly after the request returns).

---

## `POST /api/v1/dev/hotels/search`

Search hotels by name while the user types, inside the selected Province / Ward and the
visible map. Falls back to typo suggestions, then to hotels near the map center. Backed by Elasticsearch.

- **Auth:** Public
- **Method:** use **`POST`** from the browser. `QUERY` is also accepted (Postman / curl), but the
  CORS config does not allow `QUERY` yet, so a browser preflight from the frontend would fail.
- **Headers:** `Content-Type: application/json`

### Request body

All fields are optional. Missing / `null` / blank = not sent.

```json
{
  "name": "Sparrow",
  "provinceId": "01",
  "wardId": "00004",
  "north": 21.05,
  "south": 21.01,
  "east": 105.87,
  "west": 105.83,
  "centerLat": 21.0331,
  "centerLon": 105.8543,
  "page": 0,
  "size": 20
}
```

| Field | Type | UI source | Meaning |
|---|---|---|---|
| `name` | string | "Search by hotel name…" input | Text the user typed. Case-insensitive. Blank → browse mode. |
| `provinceId` | string | Province / City dropdown | Province code (e.g. `"01"` Hà Nội, `"79"` Hồ Chí Minh). |
| `wardId` | string | Ward / Commune dropdown | Ward code (e.g. `"00004"`). Omit for "All areas". |
| `north`, `south`, `east`, `west` | number | `map.getBounds()` → `getNorth()`, `getSouth()`, `getEast()`, `getWest()` | Visible map box. Send **all four or none**. |
| `centerLat`, `centerLon` | number | `map.getCenter()` | Map center, used for NEARBY. Send **both or none**. |
| `page` | integer | infinite scroll / "load more" | 0-based, default `0`. |
| `size` | integer | | 1–100, default `20`. |

> **Mapbox / MapLibre:** `center` arrays are `[lon, lat]`. Send `centerLat = center[1]`,
> `centerLon = center[0]` (or use `map.getCenter().lat` / `.lng`). `zoom` is not needed.

Ids are **strings** (administrative codes with leading zeros), exactly as returned by
`GET /api/v1/provinces` and `GET /api/v1/wards/provinces/{id}`.

### Which area is searched

The same area filter applies to every result type.

| Selected in the UI | Area searched |
|---|---|
| Province only | The whole province. **The map is ignored.** |
| Province + Ward | That ward, limited to the visible map (if bounds are sent). |
| Nothing | The visible map (if bounds are sent), otherwise everywhere. |

### Validation (`400`)

`error` lists every problem, e.g. `["south must be less than north"]`.

| Rule | Message |
|---|---|
| Some but not all of `north/south/east/west` | `Send all four map bounds (north, south, east, west) or none` |
| Only one of `centerLat/centerLon` | `Send both centerLat and centerLon or neither` |
| `north`, `south`, `centerLat` outside −90…90 | `<field> must be between -90 and 90` |
| `east`, `west`, `centerLon` outside −180…180 | `<field> must be between -180 and 180` |
| `south >= north` | `south must be less than north` |
| `page < 0` | `page must be >= 0` |
| `size` outside 1…100 | `size must be between 1 and 100` |

### Response

Wrapped in the standard envelope:

```json
{
  "data": {
    "matchType": "NEARBY",
    "items": [
      {
        "hotelId": 1,
        "name": "Hanoi Pearl Hotel",
        "address": "6 Bảo Khánh, Hoàn Kiếm, Hà Nội",
        "wardId": "00004",
        "wardName": "Ba Đình",
        "provinceId": "01",
        "provinceName": "Hà Nội",
        "lat": 21.0331,
        "lon": 105.8543,
        "distanceKm": 0.0
      }
    ],
    "page": 0,
    "size": 20,
    "hasNext": false
  },
  "error": null,
  "message": "Call Api success",
  "statuscode": 200
}
```

| Field | Type | Meaning |
|---|---|---|
| `matchType` | `"NAME_MATCH" \| "FUZZY_MATCH" \| "NEARBY" \| "BROWSE"` | How the results were found (see below). Decided on the whole result set, not the page. |
| `items` | `HotelSearchItem[]` | Hotels in display order. **Do not re-sort.** |
| `page`, `size` | number | Echo of the request (after defaults). |
| `hasNext` | boolean | More results exist after this page. |

`items[]`:

| Field | Type | Notes |
|---|---|---|
| `hotelId` | number | Use for routing to the hotel page. |
| `name`, `address` | string | Display text. |
| `wardId`, `wardName`, `provinceId`, `provinceName` | string | Location labels. |
| `lat`, `lon` | number \| null | Map marker position. `null` if the hotel has no coordinates. |
| `distanceKm` | number \| null | Distance from the map center. **Only set for `NEARBY`**, `null` otherwise. |

### `matchType` and how to show it

Tried in this order; the first one with results wins.

| `matchType` | When | Suggested UI |
|---|---|---|
| `BROWSE` | `name` is blank. | Every hotel in the area, sorted A→Z. |
| `NAME_MATCH` | A word in the hotel name **starts with** the typed text. | Show results normally. |
| `FUZZY_MATCH` | No name match and input is 3+ characters; typo match on any word of the name (first-word matches ranked first). If 1 typo finds nothing, 2 typos are allowed for words of 5+ letters (`hateo` → "Hotel …"). | *"Did you mean…?"* above the list. |
| `NEARBY` | No name or typo match. Hotels within 3 km (configurable) of the map center, closest first. | *"No hotels named '…'. Hotels near you:"* and show `distanceKm`. If `items` is empty: *"No hotels found"*. |

`NEARBY` with an empty list = nothing found at all (or no map center was sent). It is not an error.

### Matching rules

- Ignores **case and accents** (Vietnamese and others): `"ho guom"`, `"Hồ Gươm"`, `"HỒ GƯƠM"` → *Khách sạn Hồ Gươm*; `"da lat"` → *Nhà nghỉ Đà Lạt Xanh*; `"movenpick"` → *Mövenpick …*.
- Matches the **beginning of any word** in the name, ignoring case: `"I"`, `"Ind"` → *Indigo Sparrow Inn*.
- Never the middle of a word: `"digo"` will not find *Indigo*.
- Multi-word input keeps word order: `"Sparrow Pa"` → *Sparrow Passage Boutique*.
- `NAME_MATCH` order: exact full name → name starts with the input → a later word starts with
  the input. Ties by name A→Z, then id, so the order is stable between keystrokes.
- Typos (only when there is no name match) are checked against the **first word** of the name: `"Indgo"` → *Indigo Sparrow Inn*.
- Accents are **not** ignored: `"Ha Noi"` does not match `"Hà Nội"`.

### Frontend integration

- Search on every keystroke with a **~250 ms debounce**, and cancel the previous request
  (`AbortController`) so an old response never overwrites a newer one.
- Also search on map `moveend` (debounced), with the new bounds and center.
- Reset `page` to `0` whenever the text, a dropdown, or the map changes. Increase `page` only for "load more".
- When the Province changes, clear `wardId`.
- Draw a marker for each item with `lat`/`lon`.

```ts
type MatchType = "NAME_MATCH" | "FUZZY_MATCH" | "NEARBY" | "BROWSE";

interface HotelSearchRequest {
  name?: string;
  provinceId?: string;
  wardId?: string;
  north?: number; south?: number; east?: number; west?: number;
  centerLat?: number; centerLon?: number;
  page?: number;
  size?: number;
}

interface HotelSearchItem {
  hotelId: number;
  name: string;
  address: string;
  wardId: string;
  wardName: string;
  provinceId: string;
  provinceName: string;
  lat: number | null;
  lon: number | null;
  distanceKm: number | null;
}

interface HotelSearchResult {
  matchType: MatchType;
  items: HotelSearchItem[];
  page: number;
  size: number;
  hasNext: boolean;
}

interface ApiEnvelope<T> {
  data: T;
  error: string | string[] | null;
  message: string;
  statuscode: number;
}

// Build the map part of the request from a Mapbox / MapLibre map.
export function mapArea(map: { getBounds(): any; getCenter(): { lat: number; lng: number } }) {
  const b = map.getBounds();
  const c = map.getCenter();
  return {
    north: b.getNorth(), south: b.getSouth(), east: b.getEast(), west: b.getWest(),
    centerLat: c.lat, centerLon: c.lng,
  };
}

export async function searchHotels(
  req: HotelSearchRequest,
  signal?: AbortSignal
): Promise<HotelSearchResult> {
  const res = await fetch("http://localhost:8080/api/v1/dev/hotels/search", {
    method: "POST", // not QUERY: CORS does not allow it yet
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(req),
    signal,
  });
  const json: ApiEnvelope<HotelSearchResult> = await res.json();
  if (!res.ok) {
    throw new Error(Array.isArray(json.error) ? json.error.join(", ") : String(json.error ?? json.message));
  }
  return json.data;
}
```

### Errors

| Status | When |
|---|---|
| `400` | Validation failed (see the table above). |
| `404` | Backend not running with the `dev` profile. |
| `500` | Elasticsearch is down, or the `hotels` index has an old mapping (backend must rebuild it). |

### Examples

| Body | Result |
|---|---|
| `{ "name": "Spa" }` | `NAME_MATCH`: Sparrow Passage Boutique first, then other "…Sparrow…" hotels A→Z |
| `{ "name": "Sparrow", "north": 21.05, "south": 21.01, "east": 105.87, "west": 105.83 }` | `NAME_MATCH`, only hotels inside the visible map |
| `{ "name": "Indgo" }` | `FUZZY_MATCH`: Indigo Sparrow Inn |
| `{ "name": "oryginal" }` | `FUZZY_MATCH`: Fusion Original Saigon Centre (typo in a later word) |
| `{ "name": "xyz", "north": 21.05, "south": 21.01, "east": 105.87, "west": 105.83, "centerLat": 21.0331, "centerLon": 105.8543 }` | `NEARBY`, closest first, with `distanceKm` |
| `{ "name": "xyz" }` | `NEARBY`, `items: []` (no center) |
| `{ "name": "Ind", "provinceId": "01" }` | Whole Hà Nội, map ignored |
| `{ "provinceId": "01", "wardId": "00004" }` | `BROWSE`: every hotel in Ba Đình, A→Z |

---

## `POST /api/v1/dev/hotels/seed`

One-click seed, hard-coded data, **no request body**. Creates the 100 real hotels from
`src/main/resources/seed/hotels-rooms.json` (`hotels` array) with all their rooms (1,300 in
total, with room type, amenities, views and price), plus **32 hotels with Vietnamese (accented)
names** from `src/main/resources/seed/hotels-vi.json` (189 rooms, e.g. *Khách sạn Hồ Gươm*,
*Nhà nghỉ Đèn Lồng*), and one fake owner per hotel.

- **Auth:** Public
- **Body:** none
- **Owner of hotel N** (N = the hotel's position in its JSON file):
  - email `seed.owner{N}@miniota.local` (hotels-rooms.json, N = 1..100) or
    `seed.vi.owner{N}@miniota.local` (hotels-vi.json, N = 1..32), password `123456`
  - role `ROLE_OWNER`, linked to that hotel (`User.hotel`), full name `Owner of <hotel name>`
- **Hotel:** `averagePrice` = average of its room prices. Indexed into Elasticsearch after commit.
- **Re-running is safe:** a hotel whose owner email already exists is skipped.
- Needs the reference data (provinces, wards, room types, amenities, views) that the backend seeds on startup.
- **Response:** `201 Created`, `data`:
  ```json
  {
    "createdHotels": 132,
    "createdVietnameseHotels": 32,
    "createdRooms": 1489,
    "skippedExisting": 0,
    "skippedNoWard": 0,
    "ownerEmailPattern": "seed.owner{N}@miniota.local",
    "vietnameseOwnerEmailPattern": "seed.vi.owner{N}@miniota.local",
    "ownerPassword": "123456"
  }
  ```
  `createdHotels` / `createdRooms` / `skipped*` count both files. On a second call:
  `createdHotels: 0`, `skippedExisting: 132`. If the 100 hotels were seeded before this
  change, the call creates only the 32 Vietnamese ones.

---

## `POST /api/v1/dev/room-types/seed`

One-click seed, **no request body**. For every hotel that has **no room type yet**, creates 3
room types. It creates **no physical rooms**. Add those later with `POST /api/manager/rooms`.
Source: [RoomTypeSeedDevService.java](../../src/main/java/com/Mini_OTA/rebuild/service/dev/RoomTypeSeedDevService.java)

- **Auth:** Public
- **Body:** none

| Name | Price (VND) | Capacity | allowSmoking | allowPets | cancellationPolicy | ROOM amenities |
|---|---|---|---|---|---|---|
| `Standard` | 800,000 + bump | 2 | false | false | false | first 3 |
| `Deluxe` | 1,500,000 + bump | 2 | false | false | true | first 5 |
| `Suite` | 3,000,000 + bump | 4 | false | true | true | first 8 |

- **bump** = `(hotelId % 5) × 50,000`. Prices differ a little per hotel, but the same hotel always gets the same price.
- **Description:** a short Vietnamese text for each type.
- **Thumbnail:** `https://picsum.photos/seed/h{hotelId}-{type}/640/420`.
- **2 images:** `https://picsum.photos/seed/h{hotelId}-{type}-{1|2}/640/420`.
- **Amenities:** the existing `ROOM`-scope amenities, ordered by id. If there are none, the list is empty.
- **Hotel:** `averagePrice` is recalculated (AVG of its room-type prices).
- **Re-running is safe:** hotels that already have at least one room type are skipped, so a
  second call creates `0`.
- **Response:** `201 Created`, `data`:
  ```json
  {
    "hotels": 132,
    "createdRoomTypes": 396,
    "skippedHotels": 0
  }
  ```
  - `hotels`: hotels that got the 3 types.
  - `createdRoomTypes`: room types created (`hotels × 3`).
  - `skippedHotels`: hotels that already had room types.

  On a second call the response is `{"hotels": 0, "createdRoomTypes": 0, "skippedHotels": 132}`.

```bash
curl -X POST http://localhost:8080/api/v1/dev/room-types/seed
```

---

## `DELETE /api/v1/dev/hotels/seed/vi`

Deletes **only** the Vietnamese-named seed hotels (the ones whose owner is
`seed.vi.owner{N}@miniota.local`), with their rooms, media and owner users, and removes them
from Elasticsearch after commit. The 100 hotels from `hotels-rooms.json` are kept.

- **Auth:** Public
- **Body:** none
- **Response:** `200 OK`, `data`: `{ "deletedHotels": 32 }`. Calling again → `{ "deletedHotels": 0 }`.
- Run `POST /api/v1/dev/hotels/seed` again to recreate them.

---

## `DELETE /api/v1/dev/hotels/all`

> ⚠️ **Wipes every hotel.** Dev profile only; there is no undo (re-run `POST /api/v1/dev/hotels/seed` to get the seed data back).

Deletes, in one transaction:
- **every hotel** with its rooms, room images, hotel + room media (R2 files removed after commit), panorama scenes and hotspots, reviews, wishlists;
- **all discounts**;
- **all bookings** (every booking is for rooms, so none would be left valid);
- **every user linked to a hotel** (`User.hotel`: owners/staff, including the `seed.owner…` / `seed.vi.owner…` users).

Users without a hotel (admins, customers) are **kept**. Every deleted hotel is removed from Elasticsearch after commit.

- **Auth:** Public
- **Body:** none
- **Response:** `200 OK`, `data` (counts before the delete):
  ```json
  { "deletedHotels": 132, "deletedRooms": 1489, "deletedBookings": 7, "deletedDiscounts": 3, "deletedUsers": 132 }
  ```
  Calling again → all `0`.

---

## `POST /api/v1/dev/hotels/reindex`

Copies every hotel from MySQL into the Elasticsearch `hotels` index (500 at a time).
Does not delete the index; re-running it is safe.

- **Auth:** Public
- **Body:** none
- **Response** — `data`: number of hotels indexed, e.g. `113`.

After a **mapping change** use `POST /api/v1/dev/hotels/index/rebuild` instead: this endpoint keeps the old mapping.

---

## `POST /api/v1/dev/hotels/index/rebuild`

Rebuilds the Elasticsearch `hotels` index from scratch:
1. deletes the `hotels` index,
2. recreates it with the **current** settings and mapping (`hotels-settings.json` + `HotelsDocuments`),
3. copies every MySQL hotel into it (same as `/hotels/reindex`).

MySQL is only read. Call it **once** after a mapping/analyzer change (e.g. adding `asciifolding`), after restarting the backend with the new code. Adding/editing/deleting hotels never needs it. Search returns nothing for the second or two it runs.

- **Auth:** Public
- **Body:** none
- **Response:** `200 OK`, `data`: `{ "indexedHotels": 132 }`

---

## `POST /api/v1/dev/hotel`

- **Auth:** Public
- **Body:** same as [`POST /api/v1/hotels`](HotelController.md#post-apiv1hotels), no validation:
  ```json
  {
    "name": "Indigo Sparrow Inn",
    "address": "57 Cầu Gỗ",
    "image": "https://cdn.example.com/hotels/indigo.jpg",
    "latitude": "21.0326",
    "longitude": "105.8525",
    "wardId": "00004"
  }
  ```
  The ward and province names are appended to `address`. The hotel is created **without an owner**.
- **Response:** `201 Created`, `data`: the created `Hotel`.

## `POST /api/v1/dev/hotels`

- **Auth:** Public
- **Body:** an array of the same objects as `POST /api/v1/dev/hotel`.
- **Response:** `201 Created`, `data`: the created `Hotel[]`.

## `PUT /api/v1/dev/hotel`

- **Auth:** Public (no owner / permission check)
- **Body:** same as [`PUT /api/v1/hotels`](HotelController.md#put-apiv1hotels):
  ```json
  {
    "id": 47,
    "name": "Indigo Sparrow Inn",
    "address": "57 Cầu Gỗ, Ba Đình, Hà Nội",
    "image": "https://cdn.example.com/hotels/indigo.jpg",
    "latitude": "21.0326",
    "longitude": "105.8525",
    "wardId": "00004"
  }
  ```
- **Response** — `data`: the updated `Hotel`. `404` if the hotel or ward does not exist.

## `DELETE /api/v1/dev/hotel/{id}`

- **Auth:** Public (no owner / permission check)
- **Path param:** `id` (Long)
- **Also deletes** the images of the hotel and of all its rooms, like
  [`DELETE /api/v1/hotels/{id}`](HotelController.md#delete-apiv1hotelsid).
- Rooms are deleted first, then the hotel's room types, then the hotel.
- **Response:** `200`, no body. `404` if the hotel does not exist. `409`
  `"Hotel has bookings and cannot be deleted"` if any room of the hotel has a
  booking (booking history is never cascade-deleted).
