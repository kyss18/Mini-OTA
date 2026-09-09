### Unavailable Booking

Follow [FetchIdRoom.md](FetchIdRoom.md).

Extend the existing room response with booking availability information.

## Response Fields

Add the following fields:

- `minDate`: earliest date the user is allowed to book.
- `maxDate`: latest date the user is allowed to book.
- `unavailableRanges`: unavailable date ranges caused by existing bookings.

The booking window must be calculated every time the room is fetched.

Booking window:

- `minDate` = current date/time + 36 hours (1.5 days)
- `maxDate` = current date + 2 months

Use date format:

`yyyy-MM-dd`

Example:

{
"minDate": "2026-09-11",
"maxDate": "2026-11-09",
"unavailableRanges": [
{
"startDate": "2026-09-11",
"endDate": "2026-09-12"
},
{
"startDate": "2026-09-15",
"endDate": "2026-09-18"
},
{
"startDate": "2026-11-05",
"endDate": "2026-11-09"
}
]
}

## Required Logic

When fetching a room, query only bookings for that room that overlap
the current booking window.

Overlap condition:

b.room.id = :roomId
AND b.checkIn < :maxDate
AND b.checkOut > :minDate

Do NOT fetch bookings that are completely outside the booking window.

After retrieving the bookings, map each booking to the intersection
between the booking range and the booking window.

Formula:

startDate = MAX(booking.checkIn, minDate)
endDate   = MIN(booking.checkOut, maxDate)

Example:

Booking window:

09/11 -> 11/09

Bookings returned by database:

Booking B: 09/03 -> 09/12
Booking C: 09/15 -> 09/18
Booking D: 11/05 -> 11/15

After intersecting with the booking window:

Booking B:
09/03 -> 09/12
intersection with
09/11 -> 11/09

Result:
09/11 -> 09/12


Booking C:
09/15 -> 09/18
intersection with
09/11 -> 11/09

Result:
09/15 -> 09/18


Booking D:
11/05 -> 11/15
intersection with
09/11 -> 11/09

Result:
11/05 -> 11/09

Final unavailableRanges:

[
{
"startDate": "2026-09-11",
"endDate": "2026-09-12"
},
{
"startDate": "2026-09-15",
"endDate": "2026-09-18"
},
{
"startDate": "2026-11-05",
"endDate": "2026-11-09"
}
]

## Important

- Availability is derived from bookings. Do not create a new availability table.
- Do not query the database once per date.
- Retrieve overlapping bookings with one query.
- Mapping/clamping the booking ranges to the booking window should happen in memory.
- `unavailableRanges` is generated dynamically each time the room is fetched.
- Bookings completely before `minDate` or completely after `maxDate`
  must not appear in `unavailableRanges`.
- Preserve the existing architecture and conventions from `FetchIdRoom.md`.
-[implement-feature.md](../../skill/implement-feature.md) use this skill