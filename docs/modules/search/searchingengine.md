# Task: Implement Hotel Search with Elasticsearch (Mini-OTA)

## Context
- Spring Boot 3 + Gradle project, base package `com.Mini_OTA.rebuild`.
- MySQL is the source of truth. Elasticsearch 8.x is used for search only.
- Entity `Hotel` has `id` (Long), `name`, `address`, `latitude` / `longitude` (stored as String), and a `ward` relation. `Ward` has `id` (String code), `name`, and `province`. `Province` has `id` (String code) and `name`.
- `HotelsDocuments` (package `search/documents`) and `HotelsSearchRepository` already exist. The document uses the MySQL hotel ID as its Elasticsearch `_id`.
- Hotels are currently synced to Elasticsearch with a Spring Event + `HotelSearchSyncListener` (after commit, async). This must be replaced by a transactional outbox.

Before writing code, read the real `Hotel`, `Ward`, `Province`, `HotelService`, and existing search classes, and follow the project's existing package structure and conventions.

## Feature requirements

Users search hotels by entering a full or partial name. Elasticsearch returns matching hotels, suggests hotels when the name has a typo, and shows nearby hotels when there are no name matches.

### Location filters
| User selection | Search area |
|---|---|
| Province or city only | The entire selected province or city (ignore the map) |
| Province or city and ward | The part of the selected ward inside the visible map |
| No province, city, or ward | The visible map |

Apply the same location filters to every result type (name matches, typo suggestions, nearby, browse).

**Whole-country fallback.** When no province, city or ward is selected, a visible map was sent, and a name was typed:
if the name matches nothing inside the map, search the same name across the whole country.
Order: NAME_MATCH in map → NAME_MATCH anywhere → FUZZY_MATCH in map → FUZZY_MATCH anywhere → NEARBY.
Results found outside the map return `outsideMapArea: true`, so the frontend can move the map to them
and show "Showing results outside this map area". BROWSE and NEARBY never widen, and a selected province or ward never widens.

### Search order
1. **NAME_MATCH** – Match the input against the beginning of any word in the hotel name, ignoring capitalization. Rank: exact full-name match first, then names that start with the input, then names with a matching word later in the name. Break ties by hotel name, then hotel ID.
2. **FUZZY_MATCH** – Only if NAME_MATCH has zero results in the search area. Only for input of at least 3 characters (shorter input skips to NEARBY). Check for typos against **any word** of each eligible hotel's name; a typo match on the first word ranks higher (so `occean` suggests Ocean Pearl Hotel and Ocean View Resort, then Blue Ocean Suites; `oryginal` suggests Fusion Original Saigon Centre).
3. **NEARBY** – Only if both name searches have zero results. Return eligible hotels within a configurable radius of the map center, closest first. If none are within the radius, return an empty list. If there is no map center, skip this step.
4. **BROWSE** – If the name input is blank, return hotels in the search area.

### Pagination and response
- Response fields: `matchType`, `items`, `page`, `size`, `hasNext`, `outsideMapArea` (true only for the whole-country fallback).
- Choose the result type based on whether the **full** search (not the current page) has matches. Requesting a page beyond the last result returns an empty page with the **same** result type.
- The frontend resets to page 0 when the search text or a location filter changes; the backend just honors the requested page.
- Clamp page size to a configurable maximum, and respect Elasticsearch's 10,000-result window.
- For NEARBY items, include the distance from the map center.

### Request inputs
Search text, optional province ID, optional ward ID, optional visible-map bounds (north, south, east, west), optional map center (lat, lon), page, size.

## Design guidance
- **Index mapping**: Spring Data creates the index from the document class and a settings file. Add:
  - a lowercase-normalized keyword sub-field of `name` for exact match, "starts with", and name sorting;
  - a prefix-search sub-field of `name` (edge n-gram at index time, plain lowercase tokens at search time) so that matching "the beginning of any word" keeps word order for multi-word input and has no expansion limit;
  - a lowercase-normalized keyword field holding the name's first word, for typo matching;
  - a numeric `hotelId` field for the tie-break sort (the string `_id` sorts "10" before "2");
  - keep `wardId` / `provinceId` as keywords, names as text, `location` as geo_point.
- **NAME_MATCH ranking**: use constant scores per tier so every hotel in a tier scores the same, then sort by score, name, hotel ID.
- **FUZZY_MATCH**: `bool` with `minimum_should_match: 1` over two constant-score clauses, both given the same normalized input with automatic fuzziness and `prefix_length` 1: `fuzzy` on the stored first word (boost 20) and `match` on `name` with operator AND (boost 10). Scores: first word + another word = 30, first word only = 20, later word only = 10. If this finds nothing, run it once more with fuzziness `AUTO:3,5` (words of 5+ characters may have 2 typos, the Elasticsearch maximum) so the closest names are still suggested, e.g. `hateo` → hotels with "Hotel" in the name. Both passes return FUZZY_MATCH.
- **NEARBY**: geo-distance filter plus geo-distance sort, radius from configuration.
- Build location filters in one shared place and reuse them for all four result types.
- Put configurable values (nearby radius, default and max page size) in `application.yml` under `app.search`.
- Expose the search as `GET /api/hotels/search`.

## Data synchronization (transactional outbox)
- Create an outbox table recording hotel ID, action (UPSERT or DELETE), created time, processed time, attempt count, and last error.
- Every create, update, and delete of a hotel writes an outbox row **in the same transaction** as the hotel change. Find every place that saves or deletes hotels (other services, schedulers, the dev bulk-insert endpoint) and cover them all.
- A scheduled publisher processes pending rows in ID order: UPSERT re-reads the **latest** hotel from MySQL and indexes it (or deletes the document if the hotel no longer exists); DELETE removes the document. Processing must be idempotent. Failed rows keep their error and retry up to a maximum number of attempts. Assume a single publisher instance, but note what is needed for multiple instances.
- Provide an admin-only backfill that pages through all hotels and indexes them **without** deleting the index first, plus an admin endpoint showing outbox lag (pending row count). These must work in production, so they must not be restricted to the dev profile.
- Feature flags: one to enable the outbox publisher, one to switch search between the current MySQL implementation and Elasticsearch.

### Required rollout order
1. Deploy with outbox writing on, publisher off, search still on MySQL.
2. Create the index with the new mapping.
3. Run the backfill.
4. Enable the publisher to replay changes captured during the backfill.
5. Wait until outbox lag is near zero.
6. Switch search to Elasticsearch.

For mapping changes in production, use a new versioned index plus an alias swap instead of deleting the live index.

Do not remove the existing MySQL search or the old event listener until step 6 is done and verified.

## Acceptance tests

Sample data (search radius 3 km):

| ID | Name | Ward | Province | Inside visible map | Distance from map center |
|---|---|---|---|---|---|
| 1 | Ocean Pearl Hotel | 00004 Ba Đình | 01 Hà Nội | yes | 0.8 km |
| 2 | Ocean View Resort | 00070 Hoàn Kiếm | 01 Hà Nội | yes | 3.5 km |
| 3 | Blue Ocean Suites | 00004 Ba Đình | 01 Hà Nội | yes | 1.5 km |
| 4 | Lotus Garden Resort | 00070 Hoàn Kiếm | 01 Hà Nội | no | 5.0 km |
| 5 | Golden Lotus Hotel | 00004 Ba Đình | 01 Hà Nội | yes | 2.2 km |
| 6 | Sunrise Hotel | 00004 Ba Đình | 01 Hà Nội | yes | 0.3 km |
| 7 | Ocean Breeze | Hải Châu | 48 Đà Nẵng | no | far |

| # | Filters | Input | Expected | Type |
|---|---|---|---|---|
| 1 | Map | `Oc` | 1 → 2 → 3 | NAME_MATCH |
| 2 | Map | `OCEAN` | 1 → 2 → 3 | NAME_MATCH |
| 3 | Map | `Ocean View Resort` | 2 first | NAME_MATCH |
| 4 | Map | `Lotus` | 5 | NAME_MATCH |
| 5 | Province 01 | `Lotus` | 4 → 5 | NAME_MATCH |
| 6 | Map | `occean` | 1 → 2 → 3 | FUZZY_MATCH |
| 7 | Map + center | `xyz` | 6 → 1 → 3 → 5 | NEARBY |
| 8 | Province 01, no center | `xyz` | empty | NEARBY |
| 9 | Map + center far from any hotel | `xyz` | empty | NEARBY |
| 10 | Map | blank | 3 → 5 → 1 → 2 → 6 | BROWSE |
| 11 | Province 01 + ward 00004 + map | `Oc` | 1 → 3 | NAME_MATCH |
| 12 | Province 48 | `Lotus` | no Hà Nội hotels returned | per rules |
| 13 | Map, size 2 | `Oc`, page 0 | 1, 2; hasNext true | NAME_MATCH |
| 14 | Map, size 2 | `Oc`, page 1 | 3; hasNext false | NAME_MATCH |
| 15 | Map, size 2 | `Oc`, page 5 | empty; hasNext false | NAME_MATCH |
| 16 | Map | `Breeze` | 7; outsideMapArea true | NAME_MATCH |
| 17 | Map | `Breez` | 7; outsideMapArea true | NAME_MATCH |
| 18 | Map | `Brieze` | 7; outsideMapArea true | FUZZY_MATCH |
| 19 | Province 01 + ward 00004 + map | `Breeze` | empty (no widening) | NEARBY |

Sync tests:
- Create a hotel → an UPSERT outbox row exists, and the hotel appears in Elasticsearch shortly after.
- A rolled-back create → no outbox row, Elasticsearch unchanged.
- Elasticsearch down during a create → the row is processed once Elasticsearch is back.
- Delete a hotel → a DELETE row, and the document is gone from Elasticsearch.
- A hotel updated during backfill → after replay, Elasticsearch holds the latest version.

Use Testcontainers with an Elasticsearch image for integration tests.

## Assumptions (confirm or flag if the code or spec says otherwise)
1. Matching ignores case **and** diacritics: the normalizer and the name analyzers use `lowercase` + `asciifolding`, and the service folds the input the same way (`ho guom` ↔ `Hồ Gươm`, `da lat` ↔ `Đà Lạt`). A mapping change needs `POST /api/v1/dev/hotels/index/rebuild`.
2. Province + ward with no visible map → filter by ward only.
3. No selection and no visible map → no location filter.
4. Multi-word input in FUZZY_MATCH → the whole input is used; for the `name` clause every input word must typo-match some word of the name.
5. FUZZY_MATCH order → score, then name, then hotel ID.
6. No matches and no map center → return matchType NEARBY with an empty list.
7. Map center outside the selected province → still use the map center, so NEARBY may be empty.
8. Default nearby radius → 3 km.

## Deliverables
- Index settings and the updated document class.
- Request/response DTOs, location filter builder, query and sort builders, search service, controller.
- Outbox table migration, entity, repository, publisher, index service, admin endpoints, feature flags.
- Updated `HotelService` (and any other hotel writers) to write outbox rows.
- Tests covering every row in the acceptance tables.
- A short note listing where the real code differed from these assumptions.
and make endpoint is search in dev public first with reqDTO is HotelDocument but no id and coordinates using querry method querymapping new method 