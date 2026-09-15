/api/v1/rooms/unavailable-ranges
# Feature Implementation Guide

## 1. Context

This feature is used to get unavailable ranges for a list of rooms.



## 2. Feature Requirements
### Functional Requirements
Create controller with endpoint i provided 
and service 
Check request if any room id is missing in database throw 404 a room not found
### Performance Requirements

The implementation must avoid N+1 queries.

Expected database access:

1. One query to validate all requested room IDs.
2. One query to retrieve all relevant bookings for those rooms.

Do not execute separate room or booking queries inside a loop.

## 3.Logic 
"roomIds": [1, 2, 3]" this is the request body
maybe save in a set(non duplicate id rooms)
use only one querry to check room 1,2,3 if any of them is not found throw 404
querry booking table for each room id (with status != cancelled) and get check in/out dates
return the unavailable ranges for each room but response should be overlapping the day.now
example :
Room 1:

Aug 01 - Aug 05    ❌ skip because now is 9/14

Sep 10 - Sep 16    take [now, 9/16]

Oct 01 - Oct 05    take full range

Nov 20 - Nov 25     take full range
---



### Endpoint

`Post /api/v1/rooms/unavailable-ranges`

### Request

```json

{
  "roomIds": [1, 2, 3]
}
### Response
```json
[
  {
    "roomId": 1,
    "unavailableRanges": [
      {
        "startDate": "2026-09-15",
        "endDate": "2026-09-18"
      },
      {
        "startDate": "2026-09-25",
        "endDate": "2026-09-27"
      }
    ]
  },
  {
    "roomId": 2,
    "unavailableRanges": [
      {
        "startDate": "2026-09-20",
        "endDate": "2026-09-22"
      }
    ]
  },
  {
    "roomId": 3,
    "unavailableRanges": []
  }
]
[implement-feature.md](../../skill/implement-feature.md)